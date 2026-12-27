package com.example.mininghelper;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Max-level enchants (gold in the tooltip) cycle smoothly between blue and red. */
public final class EnchantChroma {
    private record Seg(Style style, String text) { }

    private static final int GOLD = 0xFFAA00;

    public static void apply(List<Component> lines) {
        long t = System.currentTimeMillis();
        for (int i = 0; i < lines.size(); i++) {
            Component line = lines.get(i);
            List<Seg> segs = new ArrayList<>();
            line.<Object>visit((style, text) -> {
                segs.add(new Seg(style, text));
                return Optional.<Object>empty();
            }, Style.EMPTY);

            boolean any = false;
            for (Seg s : segs) if (isMax(s)) { any = true; break; }
            if (!any) continue;

            MutableComponent out = Component.empty();
            int idx = 0;
            for (Seg s : segs) {
                if (isMax(s)) {
                    for (char ch : s.text().toCharArray()) {
                        out.append(Component.literal(String.valueOf(ch))
                                .withStyle(s.style().withColor(TextColor.fromRgb(color(idx++, t)))));
                    }
                } else {
                    out.append(Component.literal(s.text()).withStyle(s.style()));
                }
            }
            lines.set(i, out);
        }
    }

    private static boolean isMax(Seg s) {
        TextColor c = s.style().getColor();
        if (c == null || c.getValue() != GOLD) return false;
        String t = s.text().replaceAll("[,\\s]+$", "");
        return t.matches("^[A-Za-z' \\-]+ ([IVXLCDM]+|\\d+)$");
    }

    /** blue (5555FF) <-> red (FF5555), moving along the text. */
    private static int color(int idx, long t) {
        double k = 0.5 + 0.5 * Math.sin(t / 600.0 - idx * 0.3);
        int r = (int) (85 + 170 * k);
        int b = (int) (255 - 170 * k);
        return (r << 16) | (85 << 8) | b;
    }

    private EnchantChroma() { }
}
