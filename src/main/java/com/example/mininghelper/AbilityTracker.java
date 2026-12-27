package com.example.mininghelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/** Mining ability (15s, or 20s with the omelette) and the Armadillo's Rolling Miner. Display only. */
public final class AbilityTracker {
    private static long activeUntil, cooldownUntil, rollingUntil;

    public static void onChat(String raw) {
        Config c = Config.get();
        long now = System.currentTimeMillis();
        String lower = raw.toLowerCase(Locale.ROOT);
        String name = c.abilityName.toLowerCase(Locale.ROOT);

        if (lower.contains("you used your " + name)) {
            activeUntil = now + (c.omelette ? 20_000L : 15_000L);
            cooldownUntil = now + c.abilityCooldownSeconds * 1000L;
        } else if (lower.contains(name + " is now available")) {
            cooldownUntil = 0;
        }

        try {
            if (Pattern.compile(c.rollingMinerPattern).matcher(raw).find()) {
                rollingUntil = now + c.rollingMinerSeconds * 1000L;
            }
        } catch (PatternSyntaxException ignored) { }
    }

    public static List<String> lines(long now) {
        Config c = Config.get();
        List<String> out = new ArrayList<>();
        if (c.showAbility) {
            if (now < activeUntil) {
                out.add("\u00a76" + c.abilityName + ": \u00a7bActive \u00a7c" + secs(activeUntil - now));
            } else if (now < cooldownUntil) {
                out.add("\u00a76" + c.abilityName + ": \u00a7c" + secs(cooldownUntil - now));
            } else {
                out.add("\u00a76" + c.abilityName + ": \u00a7a\u2714 Ready");
            }
        }
        if (c.showRollingMiner) {
            if (now < rollingUntil) {
                out.add("\u00a76Rolling Miner: \u00a7c" + secs(rollingUntil - now));
            } else {
                out.add("\u00a76Rolling Miner: \u00a7a\u2714 Ready");
            }
        }
        return out;
    }

    private static String secs(long ms) {
        return ((ms + 999) / 1000) + "s";
    }

    private AbilityTracker() { }
}
