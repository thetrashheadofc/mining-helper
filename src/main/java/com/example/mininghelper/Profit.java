package com.example.mininghelper;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Counts items you gain (inventory + sack messages) and values them at Bazaar prices.
 * Session, all-time total and an optional timed window.
 */
public final class Profit {
    public static final String GLOSSY = "GLOSSY_GEMSTONE";

    private static final Map<String, Long> session = new HashMap<>();
    private static final Map<String, Long> window = new HashMap<>();
    private static Map<String, Long> total = new HashMap<>();
    private static long sessionStart = System.currentTimeMillis();
    private static boolean windowActive;
    private static long windowStart;
    private static boolean dirty;

    private static Map<String, Long> lastInv;

    // debug counters (/mh debug)
    private static int sackMessages, sackGains, invGains;
    private static final List<String> unresolved = new ArrayList<>();

    public static void noteSackMessage() { sackMessages++; }
    public static void noteSackGain() { sackGains++; }
    public static void noteUnresolved(String name) {
        if (unresolved.size() >= 6) unresolved.remove(0);
        unresolved.add(name);
    }

    public static String debug() {
        return "profit: sack msgs=" + sackMessages + " sack gains=" + sackGains + " inventory gains=" + invGains
                + " session items=" + session.size() + " unresolved sack names=" + unresolved;
    }

    // ---------- gains ----------
    public static void gain(String id, long qty) {
        if (qty <= 0 || id == null) return;
        session.merge(id, qty, Long::sum);
        total.merge(id, qty, Long::sum);
        if (windowActive) window.merge(id, qty, Long::sum);
        dirty = true;
        if (GLOSSY.equals(id) && Config.get().glossyAlert) {
            Announcer.corner("\u00a7d\u2726 Glossy Gemstone \u00a7f+" + qty, Config.get().glossyDing);
        }
    }

    /** Inventory scan: counts increases only, and not while a container screen is open. */
    public static void scanInventory(Minecraft mc) {
        if (mc.player == null) { lastInv = null; return; }
        Map<String, Long> now = new HashMap<>();
        var inv = mc.player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            String id = skyblockId(s);
            if (id != null) now.merge(id, (long) s.getCount(), Long::sum);
        }
        if (lastInv != null && mc.player.containerMenu == mc.player.inventoryMenu) {
            for (Map.Entry<String, Long> e : now.entrySet()) {
                long before = lastInv.getOrDefault(e.getKey(), 0L);
                if (e.getValue() > before && Prices.isBazaarItem(e.getKey())) {
                    invGains++;
                    gain(e.getKey(), e.getValue() - before);
                }
            }
        }
        lastInv = now;
    }

    public static void resetBaseline() { lastInv = null; }

    public static String skyblockId(ItemStack s) {
        if (s == null || s.isEmpty()) return null;
        CustomData cd = s.get(DataComponents.CUSTOM_DATA);
        if (cd == null) return null;
        CompoundTag tag = cd.copyTag();
        String id = tag.getStringOr("id", "");
        return id.isEmpty() ? null : id;
    }

    // ---------- values ----------
    private static double value(Map<String, Long> m) {
        boolean insta = Config.get().profitInstasell;
        double sum = 0;
        for (Map.Entry<String, Long> e : m.entrySet()) sum += e.getValue() * Prices.price(e.getKey(), insta);
        return sum;
    }

    /** Rows for the profit panel: {left, right}. */
    public static List<String[]> rows(long now) {
        Config c = Config.get();
        boolean insta = c.profitInstasell;
        Map<String, Long> m = c.profitTotal ? total : session;
        List<Map.Entry<String, Long>> items = new ArrayList<>(m.entrySet());
        items.sort((a, b) -> Double.compare(
                b.getValue() * Prices.price(b.getKey(), insta),
                a.getValue() * Prices.price(a.getKey(), insta)));

        List<String[]> out = new ArrayList<>();
        out.add(new String[]{"\u00a7e\u00a7lMining Profit", ""});
        int shown = 0, more = 0;
        for (Map.Entry<String, Long> e : items) {
            double v = e.getValue() * Prices.price(e.getKey(), insta);
            if (v <= 0) continue;
            if (shown >= c.profitRows) { more++; continue; }
            out.add(new String[]{Prices.tierColor(e.getKey()) + Prices.displayName(e.getKey())
                    + " \u00a77x" + Fmt.full(e.getValue()), "\u00a76" + Fmt.lower(v)});
            shown++;
        }
        if (more > 0) out.add(new String[]{"\u00a77" + more + " more...", ""});
        out.add(new String[]{"", ""});

        double totalValue = value(m);
        double hours = Math.max((now - sessionStart) / 3_600_000.0, 1.0 / 60);
        out.add(new String[]{"\u00a77Total Profit", (totalValue >= 0 ? "\u00a7a+" : "\u00a7c") + Fmt.lower(totalValue)});
        out.add(new String[]{"\u00a77Profit/h", "\u00a7a+" + Fmt.lower(value(session) / hours)});
        out.add(new String[]{"\u00a77Uptime", "\u00a7f" + Fmt.duration(now - sessionStart)});
        if (windowActive) {
            double wh = Math.max((now - windowStart) / 3_600_000.0, 1.0 / 3600);
            double wv = value(window);
            out.add(new String[]{"\u00a77Timed \u00a78(" + Timers.fmt(now - windowStart) + ")",
                    "\u00a7a+" + Fmt.lower(wv) + " \u00a77(" + Fmt.lower(wv / wh) + "/h)"});
        }
        if (!Prices.ready()) out.add(new String[]{"\u00a77loading prices...", ""});
        return out;
    }

    // ---------- commands ----------
    public static void startWindow() {
        window.clear();
        windowActive = true;
        windowStart = System.currentTimeMillis();
    }

    /** Returns a one-line summary of the finished window. */
    public static String stopWindow() {
        if (!windowActive) return "No timed profit running. Use /mh profit start.";
        long ms = System.currentTimeMillis() - windowStart;
        double v = value(window);
        double hours = Math.max(ms / 3_600_000.0, 1.0 / 3600);
        windowActive = false;
        return "Timed profit over " + Timers.fmt(ms) + ": " + Fmt.compact(v) + " coins = "
                + Fmt.compact(v / hours) + " coins/hour";
    }

    public static void resetSession() {
        session.clear();
        window.clear();
        windowActive = false;
        sessionStart = System.currentTimeMillis();
    }

    // ---------- persistence ----------
    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("mininghelper-profit.json");
    }

    public static void load() {
        try {
            Path p = file();
            if (Files.exists(p)) {
                Map<String, Long> m = new Gson().fromJson(Files.readString(p),
                        new TypeToken<Map<String, Long>>() { }.getType());
                if (m != null) total = m;
            }
        } catch (Exception ignored) { }
    }

    public static void saveIfDirty() {
        if (!dirty) return;
        dirty = false;
        try {
            Files.writeString(file(), new Gson().toJson(total));
        } catch (Exception ignored) { }
    }

    private Profit() { }
}
