package com.example.mininghelper;

import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Countdown timers, stopwatch and alarms. */
public final class Timers {
    private record Timer(int id, long end) { }
    private record Alarm(String label, long at) { }

    private static final List<Timer> TIMERS = new CopyOnWriteArrayList<>();
    private static final List<Alarm> ALARMS = new CopyOnWriteArrayList<>();
    private static int nextId = 1;

    private static boolean swRunning;
    private static long swStart, swAccum;

    // ---- timers ----
    public static int addTimer(long ms) {
        int id = nextId++;
        TIMERS.add(new Timer(id, System.currentTimeMillis() + ms));
        return id;
    }

    public static void clearTimers() { TIMERS.clear(); }

    // ---- alarms ----
    public static void addAlarm(String label, long at) { ALARMS.add(new Alarm(label, at)); }
    public static void clearAlarms() { ALARMS.clear(); }

    // ---- stopwatch ----
    public static void swStart() {
        if (!swRunning) { swRunning = true; swStart = System.currentTimeMillis(); }
    }

    public static void swStop() {
        if (swRunning) { swAccum += System.currentTimeMillis() - swStart; swRunning = false; }
    }

    public static void swReset() { swRunning = false; swAccum = 0; }

    private static long swElapsed(long now) {
        return swAccum + (swRunning ? now - swStart : 0);
    }

    // ---- ticking ----
    public static void tick(long now) {
        for (Timer t : TIMERS) {
            if (now >= t.end()) {
                TIMERS.remove(t);
                Announcer.show("\u00a7cTimer " + t.id() + " finished!");
            }
        }
        for (Alarm a : ALARMS) {
            if (now >= a.at()) {
                ALARMS.remove(a);
                Announcer.show("\u00a7cAlarm " + a.label() + " finished!");
            }
        }
    }

    public static List<String> lines(long now) {
        List<String> out = new ArrayList<>();
        for (Timer t : TIMERS) {
            out.add("\u00a7e\u00a7lTimer \u00a77#" + t.id() + " \u00a78\u00bb " + timeColor(t.end() - now) + fmt(t.end() - now));
        }
        if (swRunning || swAccum > 0) {
            out.add("\u00a7b\u00a7lStopwatch \u00a78\u00bb \u00a7f" + fmt(swElapsed(now)) + (swRunning ? "" : " \u00a77(paused)"));
        }
        for (Alarm a : ALARMS) {
            out.add("\u00a7d\u00a7lAlarm \u00a77" + a.label() + " \u00a78\u00bb \u00a7f" + fmt(a.at() - now));
        }
        return out;
    }

    /** green when plenty left, yellow when low, red when almost done. */
    public static String timeColor(long remainingMs) {
        if (remainingMs > 60_000) return "\u00a7a";
        if (remainingMs > 15_000) return "\u00a7e";
        return "\u00a7c";
    }

    public static boolean isEmpty() {
        return TIMERS.isEmpty() && ALARMS.isEmpty() && !swRunning && swAccum == 0;
    }

    // ---- parsing / formatting ----
    /** "5m", "1h30m", "90s", "1h 30m"; a bare number means minutes. Returns -1 if invalid. */
    public static long parseDuration(String s) {
        s = s.trim().toLowerCase(Locale.ROOT);
        if (s.matches("\\d+")) return Long.parseLong(s) * 60_000L;
        Matcher m = Pattern.compile("(\\d+)\\s*([hms])").matcher(s);
        long total = 0;
        boolean any = false;
        while (m.find()) {
            any = true;
            long n = Long.parseLong(m.group(1));
            switch (m.group(2)) {
                case "h" -> total += n * 3_600_000L;
                case "m" -> total += n * 60_000L;
                default -> total += n * 1000L;
            }
        }
        return any ? total : -1;
    }

    /** "14:30" (24h, local time) -> epoch millis of the next occurrence, or -1. */
    public static long parseAlarm(String s) {
        Matcher m = Pattern.compile("^(\\d{1,2}):(\\d{2})$").matcher(s.trim());
        if (!m.matches()) return -1;
        int h = Integer.parseInt(m.group(1)), mi = Integer.parseInt(m.group(2));
        if (h > 23 || mi > 59) return -1;
        ZonedDateTime now = ZonedDateTime.now();
        ZonedDateTime t = now.withHour(h).withMinute(mi).withSecond(0).withNano(0);
        if (!t.isAfter(now)) t = t.plusDays(1);
        return t.toInstant().toEpochMilli();
    }

    public static String fmt(long ms) {
        if (ms < 0) ms = 0;
        long totalSec = ms / 1000;
        long h = totalSec / 3600, m = (totalSec % 3600) / 60, s = totalSec % 60;
        return h > 0 ? String.format("%d:%02d:%02d", h, m, s) : String.format("%02d:%02d", m, s);
    }

    private Timers() { }
}
