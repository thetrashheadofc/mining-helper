package com.example.mininghelper;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.function.Supplier;

/** Every feature has a toggle here. Two pages. */
public class SettingsScreen extends Screen {
    private static final int[] INTERVALS = {20, 25, 30, 35, 40, 45, 50, 55, 60};
    private static final int PER_PAGE = 12;
    private static int page = 0;

    private record Opt(Supplier<String> label, Runnable action) { }

    private final Screen parent;

    public SettingsScreen(Screen parent) {
        super(Component.literal("Mining Helper"));
        this.parent = parent;
    }

    private static String onOff(boolean v) { return v ? "\u00a7aON" : "\u00a7cOFF"; }

    private static Opt sizeOpt(String name, Layout.El el) {
        return new Opt(() -> name + ": " + String.format(java.util.Locale.US, "%.2fx", Layout.scale(el)),
                () -> Layout.cycleScale(el));
    }

    private List<Opt> options() {
        Config c = Config.get();
        return List.of(
                new Opt(() -> "Goblin Omelette (20s): " + onOff(c.omelette), () -> c.omelette = !c.omelette),
                new Opt(() -> "Ding sound: " + onOff(c.ding), () -> c.ding = !c.ding),
                new Opt(() -> "Ability line: " + onOff(c.showAbility), () -> c.showAbility = !c.showAbility),
                new Opt(() -> "Rolling Miner line: " + onOff(c.showRollingMiner), () -> c.showRollingMiner = !c.showRollingMiner),
                new Opt(() -> "Rolling Miner: " + c.rollingMinerSeconds + "s", () -> {
                    int next = INTERVALS[0];
                    for (int i = 0; i < INTERVALS.length; i++) {
                        if (INTERVALS[i] == c.rollingMinerSeconds) { next = INTERVALS[(i + 1) % INTERVALS.length]; break; }
                    }
                    c.rollingMinerSeconds = next;
                }),
                new Opt(() -> "HOTM popup: " + onOff(c.hotmPopup), () -> c.hotmPopup = !c.hotmPopup),
                new Opt(() -> "Timers HUD: " + onOff(c.showTimers), () -> c.showTimers = !c.showTimers),
                new Opt(() -> "Profit HUD: " + onOff(c.showProfit), () -> c.showProfit = !c.showProfit),
                new Opt(() -> "Profit mode: " + (c.profitInstasell ? "Instasell" : "Sell Offer"), () -> c.profitInstasell = !c.profitInstasell),
                new Opt(() -> "Profit scope: " + (c.profitTotal ? "Total" : "Session"), () -> c.profitTotal = !c.profitTotal),
                new Opt(() -> "Glossy alert: " + onOff(c.glossyAlert), () -> c.glossyAlert = !c.glossyAlert),
                new Opt(() -> "Glossy ding: " + onOff(c.glossyDing), () -> c.glossyDing = !c.glossyDing),

                new Opt(() -> "Powder panel: " + onOff(c.showPowder), () -> c.showPowder = !c.showPowder),
                new Opt(() -> "  Mithril row: " + onOff(c.powderMithril), () -> c.powderMithril = !c.powderMithril),
                new Opt(() -> "  Gemstone row: " + onOff(c.powderGemstone), () -> c.powderGemstone = !c.powderGemstone),
                new Opt(() -> "  Glacite row: " + onOff(c.powderGlacite), () -> c.powderGlacite = !c.powderGlacite),
                new Opt(() -> "Fuel text (top): " + onOff(c.showFuelText), () -> c.showFuelText = !c.showFuelText),
                new Opt(() -> "Fuel bar (GUI): " + onOff(c.showFuelBar), () -> c.showFuelBar = !c.showFuelBar),
                new Opt(() -> "Mineshaft popup: " + onOff(c.shaftPopup), () -> c.shaftPopup = !c.shaftPopup),
                new Opt(() -> "Loadout warning: " + onOff(c.loadoutWarning), () -> c.loadoutWarning = !c.loadoutWarning),
                new Opt(() -> "Deployable timer: " + onOff(c.deployableTimer), () -> c.deployableTimer = !c.deployableTimer),
                new Opt(() -> "Enchant chroma: " + onOff(c.enchantChroma), () -> c.enchantChroma = !c.enchantChroma),
                new Opt(() -> "Wisp reminder (10s): " + onOff(c.wispReminder), () -> c.wispReminder = !c.wispReminder),
                new Opt(() -> "SkyMall -20% cooldown: " + onOff(c.skymall), () -> c.skymall = !c.skymall),
                new Opt(() -> "Gemstone break sound: " + onOff(c.gemSound), () -> c.gemSound = !c.gemSound),
                new Opt(() -> "Ore break sound: " + onOff(c.oreSound), () -> c.oreSound = !c.oreSound),

                sizeOpt("Ability size", Layout.ABILITY),
                sizeOpt("Timers size", Layout.TIMERS),
                sizeOpt("Profit size", Layout.PROFIT),
                sizeOpt("Powder size", Layout.POWDER),
                sizeOpt("Fuel size", Layout.FUEL)
        );
    }

    private int pages() {
        return (options().size() + PER_PAGE - 1) / PER_PAGE;
    }

    @Override
    protected void init() {
        List<Opt> all = options();
        int pages = pages();
        if (page >= pages) page = 0;
        int from = page * PER_PAGE;
        int to = Math.min(all.size(), from + PER_PAGE);
        for (int i = from; i < to; i++) {
            Opt o = all.get(i);
            int idx = i - from;
            int col = idx / 6, row = idx % 6;
            int x = width / 2 + (col == 0 ? -155 : 5);
            int y = 34 + row * 24;
            addRenderableWidget(Button.builder(Component.literal(o.label().get()), b -> {
                o.action().run();
                Config.save();
                b.setMessage(Component.literal(o.label().get()));
            }).bounds(x, y, 150, 20).build());
        }

        int by = height - 28;
        addRenderableWidget(Button.builder(Component.literal("< Prev"), b -> {
            page = (page - 1 + pages) % pages;
            rebuildWidgets();
        }).bounds(width / 2 - 155, by, 70, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Next >"), b -> {
            page = (page + 1) % pages;
            rebuildWidgets();
        }).bounds(width / 2 - 80, by, 70, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Edit HUD"),
                b -> this.minecraft.setScreenAndShow(new HudEditScreen(this)))
                .bounds(width / 2 - 5, by, 85, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(width / 2 + 85, by, 70, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        String t = "Mining Helper  -  page " + (page + 1) + "/" + pages();
        g.text(this.font, t, width / 2 - this.font.width(t) / 2, 14, 0xFFFFFFFF, true);
    }

    @Override
    public void onClose() {
        Config.save();
        this.minecraft.setScreenAndShow(parent);
    }
}
