package com.example.mininghelper;

import java.util.Locale;

public final class Fmt {
    public static String compact(double v) {
        double a = Math.abs(v);
        if (a >= 1e9) return String.format(Locale.US, "%.2fB", v / 1e9);
        if (a >= 1e6) return String.format(Locale.US, "%.2fM", v / 1e6);
        if (a >= 1e3) return String.format(Locale.US, "%.1fk", v / 1e3);
        return String.format(Locale.US, "%.0f", v);
    }

    public static String full(long v) {
        return String.format(Locale.US, "%,d", v);
    }

    private Fmt() { }
}
