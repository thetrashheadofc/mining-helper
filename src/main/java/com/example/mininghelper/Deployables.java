package com.example.mininghelper;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 5-minute timer for placed deployables (Will-o'-wisp by default).
 * Starts when the orb's name hologram is seen, or manually with /mh deploy.
 */
public final class Deployables {
    private static final class D {
        String label;
        long end;
    }

    private static final Map<String, D> ACTIVE = new HashMap<>();
    private static final Map<String, Long> COOLDOWN = new HashMap<>();
    private static final Pattern MS = Pattern.compile("(\\d+)m\\s*(\\d+)s");
    private static final Pattern COLON = Pattern.compile("(\\d+):(\\d{2})");
    private static final Pattern S = Pattern.compile("(\\d+)s");

    private static String norm(String s) {
        return s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    /** Looks at nearby armor-stand name holograms. */
    public static void scan(Minecraft mc, long now) {
        if (mc.level == null || !Config.get().deployableTimer) return;
        List<String> labels = Config.get().deployables;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof ArmorStand) || e.getCustomName() == null) continue;
            String raw = e.getCustomName().getString();
            String n = norm(raw);
            for (String label : labels) {
                if (!n.contains(norm(label))) continue;
                String key = norm(label);
                long remaining = parseRemaining(raw);
                D d = ACTIVE.get(key);
                if (d == null) {
                    if (now < COOLDOWN.getOrDefault(key, 0L)) continue;
                    d = new D();
                    d.label = label;
                    d.end = now + (remaining > 0 ? remaining : Config.get().deployableSeconds * 1000L);
                    ACTIVE.put(key, d);
                } else if (remaining > 0 && Math.abs((now + remaining) - d.end) > 5000) {
                    d.end = now + remaining;
                }
            }
        }
    }

    private static long parseRemaining(String s) {
        Matcher m = MS.matcher(s);
        if (m.find()) return (Long.parseLong(m.group(1)) * 60 + Long.parseLong(m.group(2))) * 1000L;
        m = COLON.matcher(s);
        if (m.find()) return (Long.parseLong(m.group(1)) * 60 + Long.parseLong(m.group(2))) * 1000L;
        m = S.matcher(s);
        if (m.find()) return Long.parseLong(m.group(1)) * 1000L;
        return -1;
    }

    /** Manual start: /mh deploy <name>. Returns the label used, or null if unknown. */
    public static String startManual(String name) {
        String want = norm(name);
        for (String label : Config.get().deployables) {
            if (norm(label).contains(want) || want.contains(norm(label))) {
                D d = new D();
                d.label = label;
                d.end = System.currentTimeMillis() + Config.get().deployableSeconds * 1000L;
                ACTIVE.put(norm(label), d);
                return label;
            }
        }
        return null;
    }

    /** New server/instance: all deployables are gone. */
    public static void reset() {
        ACTIVE.clear();
        COOLDOWN.clear();
    }

    public static boolean hasActive() {
        return !ACTIVE.isEmpty();
    }

    public static void tick(long now) {
        if (ACTIVE.isEmpty()) return;
        for (Map.Entry<String, D> e : new ArrayList<>(ACTIVE.entrySet())) {
            if (now >= e.getValue().end) {
                ACTIVE.remove(e.getKey());
                COOLDOWN.put(e.getKey(), now + 30_000L);
                if (Config.get().deployableTimer) Announcer.show("\u00a7c" + e.getValue().label + " finished!");
            }
        }
    }

    public static List<String> lines(long now) {
        List<String> out = new ArrayList<>();
        if (!Config.get().deployableTimer) return out;
        for (D d : ACTIVE.values()) {
            out.add("\u00a7b\u00a7l" + d.label + " \u00a78\u00bb " + Timers.timeColor(d.end - now) + Timers.fmt(d.end - now));
        }
        return out;
    }

    private Deployables() { }
}
