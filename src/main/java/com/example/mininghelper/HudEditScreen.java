package com.example.mininghelper;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Drag every movable HUD element where you want it. */
public class HudEditScreen extends Screen {
    private final Screen parent;
    private Layout.El dragging;
    private int offX, offY;

    public HudEditScreen(Screen parent) {
        super(Component.literal("Edit HUD"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(width / 2 - 105, height - 30, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Reset"), b -> {
            Config.get().positions.clear();
            Config.save();
        }).bounds(width / 2 + 5, height - 30, 100, 20).build());
    }

    private static int bw(Layout.El e) { return Math.max(e.w, 80); }
    private static int bh(Layout.El e) { return Math.max(e.h, 14); }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.text(this.font, "Drag the boxes, then press Done", width / 2 - 85, 12, 0xFFFFFFFF, true);
        for (Layout.El e : Layout.ALL) {
            int x = Layout.x(e), y = Layout.y(e);
            g.fill(x - 2, y - 2, x + bw(e) + 2, y + bh(e) + 2, 0x66FFFFFF);
            g.text(this.font, e.label, x, y, 0xFFFFFF55, true);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            for (Layout.El e : Layout.ALL) {
                int x = Layout.x(e), y = Layout.y(e);
                if (event.x() >= x - 2 && event.x() <= x + bw(e) + 2
                        && event.y() >= y - 2 && event.y() <= y + bh(e) + 2) {
                    dragging = e;
                    offX = (int) event.x() - x;
                    offY = (int) event.y() - y;
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (dragging != null) {
            int nx = Math.max(0, Math.min(width - 20, (int) event.x() - offX));
            int ny = Math.max(0, Math.min(height - 20, (int) event.y() - offY));
            Layout.set(dragging, nx, ny);
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dragging != null) {
            dragging = null;
            Config.save();
        }
        return super.mouseReleased(event);
    }

    @Override
    public void onClose() {
        Config.save();
        this.minecraft.setScreenAndShow(parent);
    }
}
