package com.example.mininghelper;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Saved to .minecraft/config/mininghelper.json. Text fields can be edited there if Hypixel changes wording. */
public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Config inst;

    // ---- toggles (all of these are in the settings menu) ----
    public boolean omelette = false;          // Blue Cheese Goblin Omelette: 20s instead of 15s
    public boolean ding = true;
    public boolean hotmPopup = true;
    public boolean showAbility = true;
    public boolean showRollingMiner = true;
    public boolean showTimers = true;
    public boolean showProfit = true;
    public boolean profitInstasell = true;    // false = Sell Offer
    public boolean profitTotal = false;       // false = Session
    public boolean glossyAlert = true;
    public boolean glossyDing = false;
    public boolean showPowder = true;
    public boolean powderMithril = true;
    public boolean powderGemstone = true;
    public boolean powderGlacite = true;
    public boolean showFuel = true;
    public boolean shaftPopup = true;
    public boolean loadoutWarning = true;
    public boolean deployableTimer = true;
    public boolean enchantChroma = true;

    public int rollingMinerSeconds = 30;      // Legendary Armadillo lvl 100

    // ---- editable in the json file ----
    public String abilityName = "Mining Speed Boost";
    public int abilityCooldownSeconds = 120;
    public String rollingMinerPattern = "(?i)rolling miner granted you double drops";
    public String powderPattern = "\\+([\\d,]+) (Mithril|Gemstone|Glacite) Powder";
    public String loadoutPattern = "(?i)you equipped loadout (\\d+)";
    public int tunnelsLoadout = 2;            // spawning
    public int shaftLoadout = 1;              // mining in mineshafts
    public List<String> hotmAreas = new ArrayList<>(List.of("glacite tunnels", "mineshaft"));
    public List<String> deployables = new ArrayList<>(List.of("Glacite Lantern", "Will-o'-wisp"));
    public int deployableSeconds = 300;

    public Map<String, int[]> positions = new HashMap<>();

    public static Config get() {
        if (inst == null) load();
        return inst;
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("mininghelper.json");
    }

    public static void load() {
        try {
            Path p = path();
            if (Files.exists(p)) inst = GSON.fromJson(Files.readString(p), Config.class);
        } catch (Exception ignored) { }
        if (inst == null) inst = new Config();
        if (inst.positions == null) inst.positions = new HashMap<>();
        if (inst.hotmAreas == null) inst.hotmAreas = new ArrayList<>(List.of("glacite tunnels", "mineshaft"));
        if (inst.deployables == null) inst.deployables = new ArrayList<>(List.of("Glacite Lantern", "Will-o'-wisp"));
        if (inst.abilityName == null) inst.abilityName = "Mining Speed Boost";
        if (inst.rollingMinerPattern == null) inst.rollingMinerPattern = "(?i)rolling miner granted you double drops";
        if (inst.powderPattern == null) inst.powderPattern = "\\+([\\d,]+) (Mithril|Gemstone|Glacite) Powder";
        if (inst.loadoutPattern == null) inst.loadoutPattern = "(?i)you equipped loadout (\\d+)";
        if (inst.deployableSeconds <= 0) inst.deployableSeconds = 300;
    }

    public static void save() {
        try {
            Files.writeString(path(), GSON.toJson(get()));
        } catch (IOException ignored) { }
    }
}
