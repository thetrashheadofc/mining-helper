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
        if (lastInv != null && mc.gui.screen() == null) {
            for (Map.Entry<String, Long> e : now.entrySet()) {
                long before = lastInv.getOrDefault(e.getKey(), 0L);
                if (e.getValue() > before && Prices.isBazaarItem(e.getKey())) {
                    gain(e.getKey(), e.getValue() - before);
                }
            }
        }
        lastInv = now;
    }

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

    public static List<String> lines(long now) {
        Config c = Config.get();
        List<String> out = new ArrayList<>();
        String mode = c.profitInstasell ? "Instasell" : "Sell Offer";
        double v = value(c.profitTotal ? total : session);
        out.add("\u00a76Profit \u00a77(" + (c.profitTotal ? "Total" : "Session") + ", " + mode + "): \u00a7a" + Fmt.compact(v));
        double hours = Math.max((now - sessionStart) / 3_600_000.0, 1.0 / 60);
        out.add("\u00a76Per hour: \u00a7a" + Fmt.compact(value(session) / hours));
        if (windowActive) {
            double wh = Math.max((now - windowStart) / 3_600_000.0, 1.0 / 3600);
            double wv = value(window);
            out.add("\u00a76Timed \u00a77(" + Timers.fmt(now - windowStart) + "): \u00a7a" + Fmt.compact(wv)
                    + " \u00a77(" + Fmt.compact(wv / wh) + "/h)");
        }
        long glossy = session.getOrDefault(GLOSSY, 0L);
        if (glossy > 0) out.add("\u00a76Glossy Gemstone: \u00a7d" + glossy);
        if (!Prices.ready()) out.add("\u00a77loading prices...");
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
