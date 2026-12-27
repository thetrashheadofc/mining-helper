package com.example.mininghelper;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/** Session powder totals, read from the "+X Mithril/Gemstone/Glacite Powder" chat messages. */
public final class Powder {
    public static final long[] TOTAL = new long[3]; // mithril, gemstone, glacite
    private static long start = System.currentTimeMillis();

    public static void onChat(String raw) {
        try {
            Matcher m = Pattern.compile(Config.get().powderPattern).matcher(raw);
            while (m.find()) {
                long amount = Long.parseLong(m.group(1).replace(",", ""));
                switch (m.group(2).toLowerCase()) {
                    case "mithril" -> TOTAL[0] += amount;
                    case "gemstone" -> TOTAL[1] += amount;
                    case "glacite" -> TOTAL[2] += amount;
                    default -> { }
                }
            }
        } catch (PatternSyntaxException | NumberFormatException ignored) { }
    }

    public static double perHour(int idx, long now) {
        double hours = Math.max((now - start) / 3_600_000.0, 1.0 / 60);
        return TOTAL[idx] / hours;
    }

    public static void reset() {
        TOTAL[0] = TOTAL[1] = TOTAL[2] = 0;
        start = System.currentTimeMillis();
    }

    private Powder() { }
}
