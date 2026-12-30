package com.example.mininghelper;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

public final class HudRenderer {
    public static void render(GuiGraphicsExtractor g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        long now = System.currentTimeMillis();
        Config c = Config.get();

        draw(g, mc, Layout.ABILITY, AbilityTracker.lines(now));

        List<String> timers = new ArrayList<>();
        if (c.showTimers) timers.addAll(Timers.lines(now));
        timers.addAll(Deployables.lines(now));
        draw(g, mc, Layout.TIMERS, timers);

        if (c.showProfit) drawProfit(g, mc, now);
        drawPowder(g, mc, now);
        drawFuel(g, mc);
        Announcer.render(g, mc, now);
    }

    private static void begin(GuiGraphicsExtractor g, Layout.El el) {
        float s = Layout.scale(el);
        g.pose().pushMatrix();
        g.pose().translate((float) Layout.x(el), (float) Layout.y(el));
        g.pose().scale(s, s);
    }

    private static void end(GuiGraphicsExtractor g) {
        g.pose().popMatrix();
    }

    /** Plain coloured text lines, no background (SkyHanni style). */
    private static void draw(GuiGraphicsExtractor g, Minecraft mc, Layout.El el, List<String> lines) {
        if (lines.isEmpty()) return;
        int line = mc.font.lineHeight + 2;
        int maxW = 0;
        begin(g, el);
        for (int i = 0; i < lines.size(); i++) {
            String s = lines.get(i);
            g.text(mc.font, s, 0, i * line, 0xFFFFFFFF, true);
            maxW = Math.max(maxW, mc.font.width(s));
        }
        end(g);
        float sc = Layout.scale(el);
        el.w = (int) (maxW * sc);
        el.h = (int) (lines.size() * line * sc);
    }

    /** Profit panel: name x count on the left, coins on the right, totals at the bottom. */
    private static void drawProfit(GuiGraphicsExtractor g, Minecraft mc, long now) {
        List<String[]> rows = Profit.rows(now);
        int line = mc.font.lineHeight + 2;
        int leftMax = 0, rightMax = 0, headerW = 0;
        for (int i = 0; i < rows.size(); i++) {
            String[] r = rows.get(i);
            int lw = mc.font.width(r[0]), rw = mc.font.width(r[1]);
            if (i == 0) headerW = lw;
            leftMax = Math.max(leftMax, lw);
            rightMax = Math.max(rightMax, rw);
        }
        int width = Math.max(headerW, leftMax + (rightMax > 0 ? 14 : 0) + rightMax);

        begin(g, Layout.PROFIT);
        for (int i = 0; i < rows.size(); i++) {
            String[] r = rows.get(i);
            int y = i * line;
            if (!r[0].isEmpty()) g.text(mc.font, r[0], 0, y, 0xFFFFFFFF, true);
            if (!r[1].isEmpty()) g.text(mc.font, r[1], width - mc.font.width(r[1]), y, 0xFFFFFFFF, true);
        }
        end(g);
        float sc = Layout.scale(Layout.PROFIT);
        Layout.PROFIT.w = (int) (width * sc);
        Layout.PROFIT.h = (int) (rows.size() * line * sc);
    }

    private static void box(GuiGraphicsExtractor g, int x, int y, int w, int h, int border) {
        int bg = 0xC8101018;
        g.fill(x + 1, y, x + w - 1, y + h, bg);
        g.fill(x, y + 1, x + w, y + h - 1, bg);
        g.fill(x + 1, y, x + w - 1, y + 1, border);
        g.fill(x + 1, y + h - 1, x + w - 1, y + h, border);
        g.fill(x, y + 1, x + 1, y + h - 1, border);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, border);
    }

    private static void drawPowder(GuiGraphicsExtractor g, Minecraft mc, long now) {
        Config c = Config.get();
        if (!c.showPowder) return;
        boolean[] on = {c.powderMithril, c.powderGemstone, c.powderGlacite};
        String[] names = {"Mithril", "Gemstone", "Glacite"};
        String[] cols = {"\u00a72", "\u00a7d", "\u00a7b"};
        int rows = 0;
        for (boolean b : on) if (b) rows++;
        if (rows == 0) return;

        int pad = 6, rowH = mc.font.lineHeight + 3;
        String title = "\u00a76\u00a7lPowder";
        int w = mc.font.width(title) + pad * 2;
        String[] right = new String[3];
        for (int i = 0; i < 3; i++) {
            if (!on[i]) continue;
            right[i] = "\u00a7f" + Fmt.compact(Powder.TOTAL[i]) + " \u00a78(" + Fmt.compact(Powder.perHour(i, now)) + "/h)";
            w = Math.max(w, pad * 2 + mc.font.width(names[i]) + 16 + mc.font.width(right[i]));
        }
        int h = pad * 2 + mc.font.lineHeight + 5 + rows * rowH - 3;

        begin(g, Layout.POWDER);
        box(g, 0, 0, w, h, 0xFFB070FF);
        g.text(mc.font, title, pad, pad, 0xFFFFFFFF, true);
        int dy = pad + mc.font.lineHeight + 2;
        g.fill(pad, dy, w - pad, dy + 1, 0x55FFFFFF);
        int ry = dy + 4;
        for (int i = 0; i < 3; i++) {
            if (!on[i]) continue;
            g.text(mc.font, cols[i] + names[i], pad, ry, 0xFFFFFFFF, true);
            g.text(mc.font, right[i], w - pad - mc.font.width(right[i]), ry, 0xFFFFFFFF, true);
            ry += rowH;
        }
        end(g);
        float sc = Layout.scale(Layout.POWDER);
        Layout.POWDER.w = (int) (w * sc);
        Layout.POWDER.h = (int) (h * sc);
    }

    // ---------------- drill fuel ----------------
    private static int lerp(int a, int b, double t) {
        return (int) Math.round(a + (b - a) * t);
    }

    /** red -> yellow -> green, softened. */
    private static int fuelColor(double ratio) {
        int r, gr, b;
        if (ratio < 0.5) {
            double t = ratio / 0.5;
            r = lerp(225, 240, t); gr = lerp(60, 205, t); b = lerp(60, 70, t);
        } else {
            double t = (ratio - 0.5) / 0.5;
            r = lerp(240, 70, t); gr = lerp(205, 215, t); b = lerp(70, 95, t);
        }
        return 0xFF000000 | (r << 16) | (gr << 8) | b;
    }

    private static void drawFuel(GuiGraphicsExtractor g, Minecraft mc) {
        Config c = Config.get();
        if (!c.showFuelText && !c.showFuelBar) return;
        double[] f = DrillFuel.read(mc.player.getMainHandItem());
        if (f == null) return;
        double ratio = Math.max(0, Math.min(1, f[0] / f[1]));
        int bw = 130, bh = 12;
        int y = 0;
        int w = bw;

        begin(g, Layout.FUEL);
        if (c.showFuelText) {
            String label = "\u00a76\u00a7lFuel \u00a78\u00bb \u00a7f" + Fmt.full((long) f[0]) + " \u00a77/ \u00a7f" + Fmt.full((long) f[1]);
            g.text(mc.font, label, 0, 0, 0xFFFFFFFF, true);
            y = mc.font.lineHeight + 3;
            w = Math.max(w, mc.font.width(label));
        }
        if (c.showFuelBar) {
            // frame + track
            g.fill(0, y, bw, y + bh, 0xFF0B0B0F);
            g.fill(1, y + 1, bw - 1, y + bh - 1, 0xFF23232B);
            // fill
            int fw = (int) Math.round((bw - 2) * ratio);
            if (fw > 0) {
                int col = fuelColor(ratio);
                int dark = 0xFF000000 | (((col >> 16 & 0xFF) * 3 / 4) << 16) | (((col >> 8 & 0xFF) * 3 / 4) << 8) | ((col & 0xFF) * 3 / 4);
                g.fill(1, y + 1, 1 + fw, y + bh - 1, col);
                g.fill(1, y + bh - 3, 1 + fw, y + bh - 1, dark);     // bottom shade
                g.fill(1, y + 1, 1 + fw, y + 2, 0x55FFFFFF);          // top shine
            }
            // quarter ticks
            for (int q = 1; q < 4; q++) {
                int tx = (bw * q) / 4;
                g.fill(tx, y + 1, tx + 1, y + bh - 1, 0x66000000);
            }
            // percentage in the middle
            String pct = (int) Math.round(ratio * 100) + "%";
            g.text(mc.font, pct, (bw - mc.font.width(pct)) / 2, y + (bh - mc.font.lineHeight) / 2 + 1, 0xFFFFFFFF, true);
        }
        end(g);

        float sc = Layout.scale(Layout.FUEL);
        int h = y + (c.showFuelBar ? bh : mc.font.lineHeight);
        Layout.FUEL.w = (int) (w * sc);
        Layout.FUEL.h = (int) (h * sc);
    }

    private HudRenderer() { }
}
