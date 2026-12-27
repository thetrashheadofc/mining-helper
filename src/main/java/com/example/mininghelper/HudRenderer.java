package com.example.mininghelper;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

public final class HudRenderer {
    public static void render(GuiGraphicsExtractor g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        long now = System.currentTimeMillis();
        Config c = Config.get();

        draw(g, mc, Layout.ABILITY, AbilityTracker.lines(now));

        List<String> timers = new ArrayList<>();
        if (c.showTimers) timers.addAll(Timers.lines(now));
        timers.addAll(Deployables.lines(now));
        draw(g, mc, Layout.TIMERS, timers);

        if (c.showProfit) draw(g, mc, Layout.PROFIT, Profit.lines(now));
        drawPowder(g, mc, now);
        drawFuel(g, mc);
        Announcer.render(g, mc, now);
    }

    /** Plain coloured text lines, no background (SkyHanni style). */
    private static void draw(GuiGraphicsExtractor g, Minecraft mc, Layout.El el, List<String> lines) {
        if (lines.isEmpty()) return;
        int x = Layout.x(el), y = Layout.y(el);
        int line = mc.font.lineHeight + 2;
        int maxW = 0;
        for (int i = 0; i < lines.size(); i++) {
            String s = lines.get(i);
            g.text(mc.font, s, x, y + i * line, 0xFFFFFFFF, true);
            maxW = Math.max(maxW, mc.font.width(s));
        }
        el.w = maxW;
        el.h = lines.size() * line;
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
        int x = Layout.x(Layout.POWDER), y = Layout.y(Layout.POWDER);

        box(g, x, y, w, h, 0xFFB070FF);
        g.text(mc.font, title, x + pad, y + pad, 0xFFFFFFFF, true);
        int dy = y + pad + mc.font.lineHeight + 2;
        g.fill(x + pad, dy, x + w - pad, dy + 1, 0x55FFFFFF);
        int ry = dy + 4;
        for (int i = 0; i < 3; i++) {
            if (!on[i]) continue;
            g.text(mc.font, cols[i] + names[i], x + pad, ry, 0xFFFFFFFF, true);
            g.text(mc.font, right[i], x + w - pad - mc.font.width(right[i]), ry, 0xFFFFFFFF, true);
            ry += rowH;
        }
        Layout.POWDER.w = w;
        Layout.POWDER.h = h;
    }

    private static void drawFuel(GuiGraphicsExtractor g, Minecraft mc) {
        Config c = Config.get();
        if (!c.showFuel) return;
        double[] f = DrillFuel.read(mc.player.getMainHandItem());
        if (f == null) return;
        int x = Layout.x(Layout.FUEL), y = Layout.y(Layout.FUEL);
        double ratio = Math.max(0, Math.min(1, f[0] / f[1]));
        int bw = 110, bh = 9;
        String label = "\u00a76Fuel: \u00a7f" + Fmt.full((long) f[0]) + " \u00a77/ \u00a7f" + Fmt.full((long) f[1]);
        g.text(mc.font, label, x, y, 0xFFFFFFFF, true);
        int by = y + mc.font.lineHeight + 3;
        g.fill(x - 1, by - 1, x + bw + 1, by + bh + 1, 0xFF000000);
        g.fill(x, by, x + bw, by + bh, 0xFF2A2A2A);
        int col = ratio > 0.5 ? 0xFF55FF55 : ratio > 0.25 ? 0xFFFFFF55 : 0xFFFF5555;
        g.fill(x, by, x + (int) (bw * ratio), by + bh, col);
        Layout.FUEL.w = Math.max(bw, mc.font.width(label));
        Layout.FUEL.h = mc.font.lineHeight + 3 + bh;
    }

    private HudRenderer() { }
}
