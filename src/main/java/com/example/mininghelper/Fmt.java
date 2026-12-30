package com.example.mininghelper;

import java.util.Locale;

public final class Fmt {
    /** 1.23M / 12.3k style (capital suffix). */
    public static String compact(double v) {
        double a = Math.abs(v);
        if (a >= 1e9) return String.format(Locale.US, "%.2fB", v / 1e9);
        if (a >= 1e6) return String.format(Locale.US, "%.2fM", v / 1e6);
        if (a >= 1e3) return String.format(Locale.US, "%.1fk", v / 1e3);
        return String.format(Locale.US, "%.0f", v);
    }

    /** 2.5m / 192.9k / 3.2b style, like the profit tracker screenshot. */
    public static String lower(double v) {
        double a = Math.abs(v);
        if (a >= 1e9) return String.format(Locale.US, "%.1fb", v / 1e9);
        if (a >= 1e6) return String.format(Locale.US, "%.1fm", v / 1e6);
        if (a >= 1e3) return String.format(Locale.US, "%.1fk", v / 1e3);
        return String.format(Locale.US, "%.0f", v);
    }

    public static String full(long v) {
        return String.format(Locale.US, "%,d", v);
    }

    /** 15m 11s / 1h 02m 03s */
    public static String duration(long ms) {
        long s = Math.max(0, ms / 1000);
        long h = s / 3600, m = (s % 3600) / 60, sec = s % 60;
        if (h > 0) return String.format(Locale.US, "%dh %02dm %02ds", h, m, sec);
        return String.format(Locale.US, "%dm %02ds", m, sec);
    }

    private Fmt() { }
}
