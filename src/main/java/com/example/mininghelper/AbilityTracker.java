package com.example.mininghelper;

import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Tracks whichever pickaxe ability you have (read from the held pickaxe/drill and from the
 * "You used your X Pickaxe Ability!" message), plus the Armadillo's Rolling Miner. Display only.
 *
 * Cooldown = base cooldown x (1 - reductions). The base is measured in game (used -> "is now available")
 * and divided by the reductions that were active at the time, so the SkyMall (-20%) and
 * Mineshaft Mayhem (-25%) perks can come and go without confusing it.
 */
public final class AbilityTracker {
    private static final class St {
        long activeUntil, cooldownUntil, usedAt;
        double multAtUse = 1.0;
    }

    private static final Map<String, St> STATES = new HashMap<>();
    private static final Map<String, Integer> LORE_COOLDOWN = new HashMap<>();
    private static String current;
    private static long rollingUntil;
    private static double mayhemReduction = 0; // 0.25 while the Mineshaft Mayhem cooldown buff is active

    private static final Pattern USED = Pattern.compile("You used your (.+?) Pickaxe Ability", Pattern.CASE_INSENSITIVE);
    private static final Pattern READY = Pattern.compile("^(.+?) is now available", Pattern.CASE_INSENSITIVE);
    private static final Pattern LORE_ABILITY = Pattern.compile("Pickaxe Ability:\\s*(.+?)\\s+RIGHT CLICK", Pattern.CASE_INSENSITIVE);
    private static final Pattern LORE_CD = Pattern.compile("Cooldown:\\s*(\\d+)\\s*s", Pattern.CASE_INSENSITIVE);

    /** 1.0 = no reduction. SkyMall -20% and Mineshaft Mayhem -25% add up. */
    public static double reductionMult() {
        double r = (Config.get().skymall ? 0.20 : 0.0) + mayhemReduction;
        return Math.max(0.1, 1.0 - r);
    }

    public static void setMayhemCooldown(double reduction) {
        mayhemReduction = reduction;
    }

    /** Hypixel sets the pickaxe ability cooldown to zero when you enter a Glacite Mineshaft. */
    public static void onEnterShaft() {
        for (St st : STATES.values()) {
            st.cooldownUntil = 0;
            st.usedAt = 0; // that cooldown was cut short, so don't learn from it
        }
    }

    public static void onLeaveShaft() {
        mayhemReduction = 0;
    }

    public static void onChat(String raw) {
        Config c = Config.get();
        long now = System.currentTimeMillis();

        Matcher used = USED.matcher(raw);
        if (used.find()) {
            String name = used.group(1).trim();
            St st = STATES.computeIfAbsent(name, k -> new St());
            st.usedAt = now;
            st.multAtUse = reductionMult();
            st.cooldownUntil = now + cooldownMillis(name);
            st.activeUntil = name.equalsIgnoreCase("Mining Speed Boost")
                    ? now + (c.omelette ? 20_000L : 15_000L) : 0;
            current = name;
        } else {
            Matcher ready = READY.matcher(raw.trim());
            if (ready.find()) {
                String said = ready.group(1).trim();
                for (Map.Entry<String, St> e : STATES.entrySet()) {
                    if (!e.getKey().equalsIgnoreCase(said)) continue;
                    St st = e.getValue();
                    if (st.usedAt > 0) {
                        long secs = Math.round((now - st.usedAt) / 1000.0);
                        Integer lore = LORE_COOLDOWN.get(e.getKey());
                        boolean plausible = secs >= 20 && (lore == null || secs >= lore * 0.3);
                        if (plausible) {
                            c.learnedCooldowns.put(e.getKey(), (int) Math.round(secs / st.multAtUse));
                            Config.save();
                        }
                        st.usedAt = 0;
                    }
                    st.cooldownUntil = 0;
                }
            }
        }

        try {
            if (Pattern.compile(c.rollingMinerPattern).matcher(raw).find()) {
                rollingUntil = now + c.rollingMinerSeconds * 1000L;
            }
        } catch (PatternSyntaxException ignored) { }
    }

    private static long cooldownMillis(String name) {
        Config c = Config.get();
        Integer learned = c.learnedCooldowns.get(name);
        Integer lore = LORE_COOLDOWN.get(name);
        double base = learned != null ? learned : lore != null ? lore : c.abilityCooldownSeconds;
        return Math.round(base * reductionMult() * 1000.0);
    }

    /** Looks at the held item: if it has a Pickaxe Ability, that is the ability to show. */
    public static void updateHeld(Minecraft mc) {
        if (mc.player == null) return;
        ItemStack stack = mc.player.getMainHandItem();
        if (stack == null || stack.isEmpty()) return;
        ItemLore lore = stack.get(DataComponents.LORE);
        if (lore == null) return;
        String name = null;
        Integer cd = null;
        for (Component line : lore.lines()) {
            String s = line.getString();
            Matcher m = LORE_ABILITY.matcher(s);
            if (m.find()) { name = m.group(1).trim(); continue; }
            if (name != null && cd == null) {
                Matcher k = LORE_CD.matcher(s);
                if (k.find()) cd = Integer.parseInt(k.group(1));
            }
        }
        if (name != null) {
            current = name;
            if (cd != null) LORE_COOLDOWN.put(name, cd);
        }
    }

    public static List<String> lines(long now) {
        Config c = Config.get();
        List<String> out = new ArrayList<>();
        if (c.showAbility) {
            String name = current != null ? current : c.abilityName;
            St st = STATES.get(name);
            if (st != null && now < st.activeUntil) {
                out.add("\u00a76" + name + ": \u00a7a" + secs(st.activeUntil - now));
            } else if (st != null && now < st.cooldownUntil) {
                out.add("\u00a76" + name + ": \u00a7c" + secs(st.cooldownUntil - now));
            } else {
                out.add("\u00a76" + name + ": \u00a7a\u2714 Ready");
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

    public static String debug() {
        return "ability=" + (current == null ? "none yet" : current)
                + " base cooldowns=" + Config.get().learnedCooldowns + " lore=" + LORE_COOLDOWN
                + " reduction mult=" + String.format(java.util.Locale.US, "%.2f", reductionMult());
    }

    private static String secs(long ms) {
        return ((ms + 999) / 1000) + "s";
    }

    private AbilityTracker() { }
}
