package com.example.mininghelper;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Big centre-screen messages (with ding) and small top-right alerts. */
public final class Announcer {
    private record Msg(String text, long expires) { }

    private static final List<Msg> CENTER = new CopyOnWriteArrayList<>();
    private static final List<Msg> CORNER = new CopyOnWriteArrayList<>();

    public static void show(String text) {
        show(text, true);
    }

    public static void show(String text, boolean withDing) {
        CENTER.add(new Msg(text, System.currentTimeMillis() + 3500));
        if (withDing && Config.get().ding) ding();
    }

    /** Small top-right alert. Silent unless withDing is true. */
    public static void corner(String text, boolean withDing) {
        CORNER.add(new Msg(text, System.currentTimeMillis() + 5000));
        if (withDing) ding();
    }

    public static void ding() {
        Minecraft mc = Minecraft.getInstance();
        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0F));
    }

    public static void render(GuiGraphicsExtractor g, Minecraft mc, long now) {
        CENTER.removeIf(m -> m.expires() < now);
        CORNER.removeIf(m -> m.expires() < now);
        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();

        int y = sh / 2 - 50;
        for (Msg m : CENTER) {
            int w = mc.font.width(m.text());
            g.pose().pushMatrix();
            g.pose().translate(sw / 2f, y);
            g.pose().scale(2f, 2f);
            g.text(mc.font, m.text(), -w / 2, 0, 0xFFFFFFFF, true);
            g.pose().popMatrix();
            y += 22;
        }

        int cy = 6;
        for (Msg m : CORNER) {
            int w = mc.font.width(m.text());
            int x = sw - w - 10;
            g.fill(x - 4, cy - 3, sw - 4, cy + mc.font.lineHeight + 3, 0xB0101018);
            g.fill(x - 4, cy - 3, x - 3, cy + mc.font.lineHeight + 3, 0xFFB070FF);
            g.text(mc.font, m.text(), x, cy, 0xFFFFFFFF, true);
            cy += mc.font.lineHeight + 8;
        }
    }

    private Announcer() { }
}
