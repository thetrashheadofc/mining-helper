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
    static final String DEFAULT_LOADOUT = "(?i)loadout\\s*#?(\\d+)";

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
    public boolean showFuelText = true;
    public boolean showFuelBar = true;
    public boolean wispReminder = true;
    public boolean skymall = false;           // SkyMall perk: -20% pickaxe ability cooldown today
    public boolean gemSound = true;
    public boolean oreSound = true;
    public boolean shaftPopup = true;
    public boolean loadoutWarning = true;
    public boolean deployableTimer = true;
    public boolean enchantChroma = true;

    public int rollingMinerSeconds = 30;      // Legendary Armadillo lvl 100
    public int configVersion = 0;
    public int profitRows = 10;               // item rows in the profit panel

    // ---- editable in the json file ----
    public String abilityName = "Mining Speed Boost";
    public int abilityCooldownSeconds = 120;
    public String rollingMinerPattern = "(?i)rolling miner granted you double drops";
    public String powderPattern = "\\+([\\d,]+) (Mithril|Gemstone|Glacite) Powder";
    public String loadoutPattern = DEFAULT_LOADOUT;
    public int tunnelsLoadout = 2;            // spawning
    public int shaftLoadout = 1;              // mining in mineshafts
    public List<String> hotmAreas = new ArrayList<>(List.of("glacite tunnels", "mineshaft"));
    public List<String> deployables = new ArrayList<>(List.of("Will-o'-wisp"));
    public int deployableSeconds = 300;

    public Map<String, int[]> positions = new HashMap<>();
    public Map<String, Float> scales = new HashMap<>();             // HUD element sizes
    public Map<String, Integer> learnedCooldowns = new HashMap<>(); // ability cooldowns measured in game (includes shard reductions)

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
        if (inst.deployables == null) inst.deployables = new ArrayList<>(List.of("Will-o'-wisp"));
        if (inst.scales == null) inst.scales = new HashMap<>();
        if (inst.learnedCooldowns == null) inst.learnedCooldowns = new HashMap<>();
        if (inst.configVersion < 3) {
            inst.learnedCooldowns.clear(); // old values could be wrong; they are re-measured now
        }
        if (inst.configVersion < 2) {
            inst.loadoutPattern = DEFAULT_LOADOUT;
            inst.deployables.removeIf(d -> d.equalsIgnoreCase("Glacite Lantern"));
            inst.configVersion = 2;
        }
        inst.configVersion = 3;
        if (inst.profitRows <= 0) inst.profitRows = 10;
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
