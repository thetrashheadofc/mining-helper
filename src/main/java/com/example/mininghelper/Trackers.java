package com.example.mininghelper;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Glue: chat, ticking, area detection, loadout warning, shaft announce, wisp reminder, sack parsing. */
public final class Trackers {
    private static String area = "";
    private static int loadout = -1;
    private static long ticks;
    private static long shaftDue = -1;
    private static long wispDue = -1;
    private static Supplier<Screen> pendingScreen;
    private static Object lastLevel;
    private static long mayhemUntil = -1;       // ticks: listen for the Mineshaft Mayhem buff message
    private static String mayhemText = "";
    private static boolean inShaft;
    private static final Deque<String> RECENT = new ArrayDeque<>();
    private static final Pattern PLAYER_CHAT = Pattern.compile("^(\\[[^\\]]+\\]\\s*)*[A-Za-z0-9_]{3,16}:\\s");

    // ---------------- chat ----------------
    public static void onChat(Component message) {
        String raw = message.getString();
        boolean playerChat = PLAYER_CHAT.matcher(raw).find() || raw.contains(" > ")
                || raw.startsWith("From ") || raw.startsWith("To ");
        if (!playerChat) {
            RECENT.addLast(raw);
            if (RECENT.size() > 40) RECENT.removeFirst();
        }
        AbilityTracker.onChat(raw);
        Powder.onChat(raw);

        // Mineshaft Mayhem: a random buff is announced when you enter a shaft
        if (!playerChat && mayhemUntil > 0 && ticks <= mayhemUntil) {
            String low = raw.toLowerCase(Locale.ROOT);
            if (low.contains("mayhem") || low.contains("buff")) {
                mayhemText = clean(raw);
                Announcer.corner("\u00a7dMineshaft Mayhem: \u00a7f" + mayhemText, false);
                if (low.contains("cooldown")) {
                    Matcher pm = Pattern.compile("(\\d+)\\s*%").matcher(raw);
                    AbilityTracker.setMayhemCooldown(pm.find() ? Integer.parseInt(pm.group(1)) / 100.0 : 0.25);
                }
            }
        }

        // Skip real player chat so nobody can fake a loadout switch.
        if (!playerChat) {
            try {
                Matcher m = Pattern.compile(Config.get().loadoutPattern).matcher(raw);
                if (m.find()) {
                    loadout = Integer.parseInt(m.group(1));
                    checkLoadout();
                }
            } catch (Exception ignored) { }
        }

        if (raw.startsWith("[Sacks]")) parseSacks(message);
    }

    /** "[Sacks] +128 items" has the item list in its hover text. */
    private static void parseSacks(Component message) {
        Profit.noteSackMessage();
        List<Component> hovers = new ArrayList<>();
        collectHover(message, hovers);
        Pattern plus = Pattern.compile("^\\+\\s*([\\d,]+)\\s+(.+)$");
        Pattern colon = Pattern.compile("^(.+?):\\s*\\+([\\d,]+)$");
        for (Component h : hovers) {
            for (String l : h.getString().split("\n")) {
                l = l.trim();
                String name = null;
                long qty = 0;
                try {
                    Matcher m = plus.matcher(l);
                    if (m.find()) {
                        qty = Long.parseLong(m.group(1).replace(",", ""));
                        name = m.group(2);
                    } else {
                        Matcher m2 = colon.matcher(l);
                        if (m2.find()) {
                            name = m2.group(1);
                            qty = Long.parseLong(m2.group(2).replace(",", ""));
                        }
                    }
                } catch (NumberFormatException ex) { continue; }
                if (name == null) continue;
                name = name.replaceAll("\\s*\\(.*\\)\\s*$", "").trim();
                String id = Prices.idForName(name);
                if (id != null) {
                    Profit.noteSackGain();
                    Profit.gain(id, qty);
                } else {
                    Profit.noteUnresolved(name);
                }
            }
        }
    }

    private static void collectHover(Component c, List<Component> out) {
        HoverEvent h = c.getStyle().getHoverEvent();
        if (h instanceof HoverEvent.ShowText st) out.add(st.value());
        for (Component s : c.getSiblings()) collectHover(s, out);
    }

    // ---------------- tick ----------------
    /** Commands run while the chat screen is open, so open our screen on the next tick. */
    public static void openNextTick(Supplier<Screen> s) {
        pendingScreen = s;
    }

    public static void setLoadout(int n) {
        loadout = n;
        checkLoadout();
    }

    public static void tick(Minecraft mc) {
        ticks++;
        if (pendingScreen != null) {
            Supplier<Screen> s = pendingScreen;
            pendingScreen = null;
            mc.setScreenAndShow(s.get());
        }
        long now = System.currentTimeMillis();
        Timers.tick(now);
        Deployables.tick(now);
        OreSounds.tick(mc);
        if (mc.player == null) return;

        // joined a new server / instance: everything placed is gone
        if (mc.level != lastLevel) {
            lastLevel = mc.level;
            newInstance();
        }

        if (ticks % 20 == 0) {
            checkArea(mc);
            Profit.scanInventory(mc);
            Prices.maybeRefresh();
        }
        if (ticks % 10 == 0) {
            Deployables.scan(mc, now);
            AbilityTracker.updateHeld(mc);
        }
        if (ticks % 1200 == 0) Profit.saveIfDirty();
        if (shaftDue > 0 && ticks >= shaftDue) {
            shaftDue = -1;
            announceShaft(mc);
        }
        if (wispDue > 0 && ticks >= wispDue) {
            wispDue = -1;
            if (Config.get().wispReminder && !Deployables.inRange(System.currentTimeMillis())) {
                Announcer.show("\u00a7bPlace your Will-o'-wisp!");
            }
        }
    }

    private static void newInstance() {
        if (inShaft) { inShaft = false; AbilityTracker.onLeaveShaft(); }
        mayhemUntil = -1;
        mayhemText = "";
        area = "";
        shaftDue = -1;
        wispDue = -1;
        Deployables.reset();
        Profit.resetBaseline();
    }

    // ---------------- area ----------------
    /**
     * Finds the current area. Uses "Area:" in the tab list first, then falls back to any tab or
     * scoreboard text that mentions the Glacite Tunnels / a Mineshaft.
     */
    private static String detectArea(Minecraft mc) {
        ClientPacketListener conn = mc.getConnection();
        String tabArea = null;
        boolean tunnels = false, shaft = false;
        if (conn != null) {
            for (PlayerInfo info : conn.getOnlinePlayers()) {
                Component name = info.getTabListDisplayName();
                if (name == null) continue;
                String s = clean(name.getString());
                String low = s.toLowerCase(Locale.ROOT);
                if (tabArea == null && low.startsWith("area:")) tabArea = s.substring(5).trim();
                if (low.contains("glacite tunnels")) tunnels = true;
                if (low.contains("mineshaft")) shaft = true;
            }
        }
        for (String line : sidebar(mc)) {
            String low = clean(line).toLowerCase(Locale.ROOT);
            if (low.contains("glacite tunnels")) tunnels = true;
            if (low.contains("mineshaft")) shaft = true;
        }
        if (tabArea != null) return tabArea;
        if (shaft) return "Glacite Mineshaft";
        if (tunnels) return "Glacite Tunnels";
        return null;
    }

    private static void checkArea(Minecraft mc) {
        String found = detectArea(mc);
        if (found == null || found.equals(area)) return;
        area = found;
        Config c = Config.get();
        String lower = found.toLowerCase(Locale.ROOT);

        if (c.hotmPopup) {
            for (String t : c.hotmAreas) {
                if (lower.contains(t.toLowerCase(Locale.ROOT))) {
                    Announcer.show("\u00a76HOTM");
                    break;
                }
            }
        }
        checkLoadout();
        boolean nowShaft = lower.contains("mineshaft");
        if (nowShaft) {
            if (!inShaft) {
                inShaft = true;
                AbilityTracker.onEnterShaft();
                mayhemUntil = ticks + 400;               // listen ~20s for the Mayhem buff
                mayhemText = "";
            }
            if (c.shaftPopup) shaftDue = ticks + 60;     // ~3s so entities have loaded
            if (c.wispReminder) wispDue = ticks + 200;   // 10s into the shaft
        } else if (inShaft) {
            inShaft = false;
            AbilityTracker.onLeaveShaft();
        }
    }

    // ---------------- loadout ----------------
    private static void checkLoadout() {
        Config c = Config.get();
        if (!c.loadoutWarning) return;
        String l = area.toLowerCase(Locale.ROOT);
        int need = -1;
        if (l.contains("glacite tunnels")) need = c.tunnelsLoadout;
        else if (l.contains("mineshaft")) need = c.shaftLoadout;
        if (need < 0) return;
        if (loadout == -1) Announcer.show("\u00a7eCheck loadout: use Loadout " + need);
        else if (loadout != need) Announcer.show("\u00a7cWrong loadout! Use Loadout " + need);
    }

    // ---------------- mineshaft ----------------
    private static void announceShaft(Minecraft mc) {
        if (mc.level == null || mc.player == null) return;
        int lapis = 0, tungsten = 0, umber = 0, vanguard = 0;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof ArmorStand as)) continue;
            ItemStack head = as.getItemBySlot(EquipmentSlot.HEAD);
            if (head.isEmpty()) continue;
            String n = head.getHoverName().getString().toLowerCase(Locale.ROOT);
            if (n.contains("lapis")) lapis++;
            else if (n.contains("mineral") || n.contains("tungsten")) tungsten++;
            else if (n.contains("yog") || n.contains("umber")) umber++;
            else if (n.contains("vanguard")) vanguard++;
        }
        Announcer.show((lapis == 0 ? "\u00a7cNo " : "\u00a79") + "Lapis corpses: \u00a7f" + lapis);
        Announcer.show("\u00a77Tungsten " + tungsten + " | Umber " + umber + " | Vanguard " + vanguard, false);

        if (mayhemText.isEmpty()) {
            ClientPacketListener conn = mc.getConnection();
            List<String> lines = new ArrayList<>(sidebar(mc));
            if (conn != null) {
                for (PlayerInfo info : conn.getOnlinePlayers()) {
                    Component n = info.getTabListDisplayName();
                    if (n != null) lines.add(n.getString());
                }
            }
            for (String l : lines) {
                String cl = clean(l);
                if (cl.toLowerCase(Locale.ROOT).contains("mayhem")) {
                    mayhemText = cl;
                    Announcer.corner("\u00a7dMineshaft Mayhem: \u00a7f" + cl, false);
                    break;
                }
            }
        }
    }

    private static String clean(String s) {
        return s.replaceAll("[^\\x20-\\x7E]", "").trim();
    }

    private static List<String> sidebar(Minecraft mc) {
        List<String> out = new ArrayList<>();
        if (mc.level == null) return out;
        Scoreboard sb = mc.level.getScoreboard();
        Objective obj = sb.getDisplayObjective(DisplaySlot.SIDEBAR);
        if (obj == null) return out;
        for (PlayerScoreEntry e : sb.listPlayerScores(obj)) {
            String owner = e.owner();
            if (owner.startsWith("#")) continue;
            PlayerTeam team = sb.getPlayersTeam(owner);
            out.add(PlayerTeam.formatNameForTeam(team, Component.literal(owner)).getString());
        }
        return out;
    }

    /** For /mh debug: what the mod currently sees. */
    public static List<String> debug(Minecraft mc) {
        List<String> out = new ArrayList<>();
        out.add("area=" + (area.isEmpty() ? "(none detected)" : area) + "  loadout=" + (loadout == -1 ? "unknown" : loadout));
        out.add(AbilityTracker.debug());
        out.add("prices loaded=" + Prices.ready() + "  deployables tracked=" + Deployables.hasActive()
                + "  wisp in range=" + Deployables.inRange(System.currentTimeMillis()));
        out.add(Prices.debug());
        out.add(Profit.debug());
        out.add("mayhem=" + (mayhemText.isEmpty() ? "(nothing captured)" : mayhemText));
        for (String r : RECENT) {
            String low = r.toLowerCase(Locale.ROOT);
            if (low.contains("loadout") || low.contains("mayhem") || low.contains("buff") || low.contains("hotm")
                    || low.contains("heart of the mountain")) out.add("chat: " + clean(r));
        }
        String det = mc.player == null ? "n/a" : String.valueOf(detectArea(mc));
        out.add("detectArea()=" + det);
        for (String s : sidebar(mc)) out.add("sidebar: " + clean(s));
        return out;
    }

    private Trackers() { }
}
