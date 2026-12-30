package com.example.mininghelper;

import java.util.List;

/** Movable HUD elements and their saved positions. */
public final class Layout {
    public static final class El {
        public final String id, label;
        public final int defX, defY;
        public int w = 120, h = 22; // updated every time it is drawn
        El(String id, String label, int defX, int defY) {
            this.id = id; this.label = label; this.defX = defX; this.defY = defY;
        }
    }

    public static final El ABILITY = new El("ability", "Ability + Rolling Miner", 6, 6);
    public static final El TIMERS = new El("timers", "Timers / Stopwatch / Alarm / Deployables", 6, 42);
    public static final El PROFIT = new El("profit", "Profit tracker", 6, 90);
    public static final El POWDER = new El("powder", "Powder panel", 6, 140);
    public static final El FUEL = new El("fuel", "Drill fuel bar", 6, 215);
    public static final List<El> ALL = List.of(ABILITY, TIMERS, PROFIT, POWDER, FUEL);

    public static int x(El e) {
        int[] p = Config.get().positions.get(e.id);
        return p == null ? e.defX : p[0];
    }

    public static int y(El e) {
        int[] p = Config.get().positions.get(e.id);
        return p == null ? e.defY : p[1];
    }

    public static void set(El e, int x, int y) {
        Config.get().positions.put(e.id, new int[]{x, y});
    }

    private static final float[] SCALES = {0.6f, 0.8f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f, 2.5f};

    public static float scale(El e) {
        Float f = Config.get().scales.get(e.id);
        return f == null ? 1.0f : f;
    }

    public static void cycleScale(El e) {
        float cur = scale(e);
        float next = SCALES[0];
        for (int i = 0; i < SCALES.length; i++) {
            if (Math.abs(SCALES[i] - cur) < 0.01f) { next = SCALES[(i + 1) % SCALES.length]; break; }
        }
        Config.get().scales.put(e.id, next);
    }

    private Layout() { }
}
