package com.example.mininghelper;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads "Fuel: current/max" from the held drill's tooltip. Max already includes any Fuel Tank. */
public final class DrillFuel {
    private static final Pattern P = Pattern.compile("(?i)fuel:\\s*([\\d,.]+\\s*[km]?)\\s*/\\s*([\\d,.]+\\s*[km]?)");

    /** Returns {current, max} or null if the item is not a drill. */
    public static double[] read(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        ItemLore lore = stack.get(DataComponents.LORE);
        if (lore == null) return null;
        for (Component line : lore.lines()) {
            Matcher m = P.matcher(line.getString());
            if (m.find()) {
                double cur = parse(m.group(1)), max = parse(m.group(2));
                if (max > 0) return new double[]{cur, max};
            }
        }
        return null;
    }

    private static double parse(String s) {
        s = s.trim().toLowerCase().replace(",", "").replace(" ", "");
        double mult = 1;
        if (s.endsWith("k")) { mult = 1e3; s = s.substring(0, s.length() - 1); }
        else if (s.endsWith("m")) { mult = 1e6; s = s.substring(0, s.length() - 1); }
        try { return Double.parseDouble(s) * mult; } catch (NumberFormatException e) { return 0; }
    }

    private DrillFuel() { }
}
