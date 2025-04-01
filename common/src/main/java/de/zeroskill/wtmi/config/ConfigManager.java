package de.zeroskill.wtmi.config;


import com.moandjiezana.toml.Toml;
import com.moandjiezana.toml.TomlWriter;
import dev.architectury.platform.Platform;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public class ConfigManager {
    private static final String MOD_CONFIG_DIRECTORY_NAME = "wtmi";
    private static ConfigManager instance;
    private ConfigData configData;

    public ConfigManager() {
        Path configDirectoryPath = Platform.getConfigFolder().resolve(MOD_CONFIG_DIRECTORY_NAME);
        File configDirectory = configDirectoryPath.toFile();

        if (!configDirectory.exists() && !configDirectory.mkdirs()) {
            throw new RuntimeException("Failed to create configuration directory: " + configDirectory);
        }

        File configFile = configDirectoryPath.resolve("config.toml").toFile();
        loadConfig(configFile);
    }

    public static ConfigManager getInstance() {
        if (instance == null) {
            instance = new ConfigManager();
        }
        return instance;
    }

    public ConfigData getConfigData() {
        return configData;
    }
    private void loadConfig(File file) {
        if (file.exists()) {
            configData = new Toml().read(file).to(ConfigData.class);
        } else {
            configData = createDefaultConfig();
            saveConfigWithGeneralDescriptions(file);
        }
    }

    private ConfigData createDefaultConfig() {
        ConfigData defaultConfig = new ConfigData();

        //Default values for Sandwich Effects
        defaultConfig.sandwichEffectDurationLevel1 = 36000;    // Level 1: 600 ticks (30 seconds).
        defaultConfig.sandwichEffectDurationLevel2 = 36000;   // Level 2: 1200 ticks (1 minute).
        defaultConfig.sandwichEffectDurationLevel3 = 36000;  //  Level 3: 1800 ticks (1 minute 30 seconds).
        defaultConfig.maxConcurrentSandwichEffects = 3;      // Maximum number of concurrent sandwich effects.
        defaultConfig.preventEatingWithMaxEffects = true;   // Prevent eating another sandwich when max effects are active.
        defaultConfig.enableDynamicPokemonSizes = true;   // Enable dynamic Pokemon sizes ( Note : If you disable this Teensy Power Humongous Power and the default size variations dont apply.

        // Default values for Pokemon sizes
        defaultConfig.pokemonSizesMIN_SCALE = 0.8f;  // Minimum scale modifier for Pokemon sizes (0.8 = 80% of normal size).
        defaultConfig.pokemonSizesMAX_SCALE = 1.2f;  // Maximum scale modifier for Pokemon sizes (1.2 = 120% of normal size).

        // Default values for Default Scale
        defaultConfig.defaultScale = new ConfigData.DefaultScaleSettings();
        defaultConfig.defaultScale.XXXS = 0.006f; // Percent chance for XXXS size on the default scale.
        defaultConfig.defaultScale.XXS = 1.962f;  // Percent chance for XXS size on the default scale.
        defaultConfig.defaultScale.XS = 9.115f;   // Percent chance for XS size on the default scale.
        defaultConfig.defaultScale.S = 19.501f;    // Percent chance for S size on the default scale.
        defaultConfig.defaultScale.M = 38.832f;     // Percent chance for M size on the default scale.
        defaultConfig.defaultScale.L = 19.501f;    // Percent chance for L size on the default scale.
        defaultConfig.defaultScale.XL = 9.115f;   // Percent chance for XL size on the default scale.
        defaultConfig.defaultScale.XXL = 1.926f;   // Percent chance for XXL size on the default scale.
        defaultConfig.defaultScale.XXXL = 0.006f;  // Percent chance for XXXL size on the default scale.

        // Default values for Teensy Scale
        defaultConfig.teensyScale = new ConfigData.TeensyScaleSettings();
        // Teensy Power increases the chance of small size Pokémon appearing.
        defaultConfig.teensyScale.amplifier0 = new ConfigData.TeensyScaleAmplifierSettings();
        defaultConfig.teensyScale.amplifier0.XXXS = 0.781f; // Level 1 (Scale 0-127): Percent chance for XXXS.
        defaultConfig.teensyScale.amplifier0.XXS = 18.75f;  // Level 1 (Scale 0-127): Percent chance for XXS.
        defaultConfig.teensyScale.amplifier0.XS = 27.344f;   // Level 1 (Scale 0-127): Percent chance for XS.
        defaultConfig.teensyScale.amplifier0.S = 31.25f;    // Level 1 (Scale 0-127): Percent chance for S.
        defaultConfig.teensyScale.amplifier1 = new ConfigData.TeensyScaleAmplifierSettings();
        defaultConfig.teensyScale.amplifier1.XXXS = 1.042f; // Level 2 (Scale 0-95): Percent chance for XXXS.
        defaultConfig.teensyScale.amplifier1.XXS = 25f;  // Level 2 (Scale 0-95): Percent chance for XXS.
        defaultConfig.teensyScale.amplifier1.XS = 36.458f;   // Level 2 (Scale 0-95): Percent chance for XS.
        defaultConfig.teensyScale.amplifier1.S = 37.5f;    // Level 2 (Scale 0-95): Percent chance for S.
        defaultConfig.teensyScale.amplifier2 = new ConfigData.TeensyScaleAmplifierSettings();
        defaultConfig.teensyScale.amplifier2.XXXS = 1.563f; // Level 3 (Scale 0-63): Percent chance for XXXS.
        defaultConfig.teensyScale.amplifier2.XXS = 37.5f;  // Level 3 (Scale 0-63): Percent chance for XXS.
        defaultConfig.teensyScale.amplifier2.XS = 54.688f;   // Level 3 (Scale 0-63): Percent chance for XS.
        defaultConfig.teensyScale.amplifier2.S = 6.25f;    // Level 3 (Scale 0-63): Percent chance for S.

        // Default values for Humungo Scale
        defaultConfig.humungoScale = new ConfigData.HumungoScaleSettings();
        // Humungo Power increases the chance of large size Pokémon appearing.
        defaultConfig.humungoScale.amplifier0 = new ConfigData.HumungoScaleAmplifierSettings();
        defaultConfig.humungoScale.amplifier0.L = 21.875f;    // Level 1 : Percent chance for L.
        defaultConfig.humungoScale.amplifier0.XL = 31.25f;   // Level 1 : Percent chance for XL.
        defaultConfig.humungoScale.amplifier0.XXL = 27.344f;  // Level 1 : Percent chance for XXL.
        defaultConfig.humungoScale.amplifier0.XXXL = 18.75f; // Level 1: Percent chance for XXXL
        defaultConfig.humungoScale.amplifier1 = new ConfigData.HumungoScaleAmplifierSettings();
        defaultConfig.humungoScale.amplifier1.L = 37.5f;    // Level 2 : Percent chance for L.
        defaultConfig.humungoScale.amplifier1.XL = 36.458f;   // Level 2 : Percent chance for XL.
        defaultConfig.humungoScale.amplifier1.XXL = 25f;  // Level 2 : Percent chance for XXL.
        defaultConfig.humungoScale.amplifier1.XXXL = 1.042f;// Level 2: Percent chance for XXXL
        defaultConfig.humungoScale.amplifier2 = new ConfigData.HumungoScaleAmplifierSettings();
        defaultConfig.humungoScale.amplifier2.L = 6.25f; // Level 3 : Percent chance for L.
        defaultConfig.humungoScale.amplifier2.XL = 54.688f;   // Level 3 : Percent chance for XL.
        defaultConfig.humungoScale.amplifier2.XXL = 37.5f;  // Level 3 : Percent chance for XXL.
        defaultConfig.humungoScale.amplifier2.XXXL = 1.563f;// Level 3: Percent chance for XXXL

        // Default values for Encounter Power
        defaultConfig.encounterPower = new ConfigData.EncounterPowerSettings();
        // Encounter Power forces a specific type of Pokémon to spawn, if possible.
        defaultConfig.encounterPower.amplifier0 = 1.5f; // Level 1: Multiplier for forcing spawn (50% = 1.5x).
        defaultConfig.encounterPower.amplifier1 = 1.75f; // Level 2: Multiplier for forcing spawn (75% = 1.75x).
        defaultConfig.encounterPower.amplifier2 = 2.0f; // Level 3: Multiplier for forcing spawn (100% = 2.0x).
        defaultConfig.encounterPower.defaultMultiplier = 2.0f;       // Default multiplier
        defaultConfig.encounterPower.increasePerLevel = 0.5f; // How much the multiplier increases per level

        // Default values for Sparkling Power
        defaultConfig.sparklingPower = new ConfigData.SparklingPowerSettings();
        // Sparkling Power increases the chance for Shiny Pokémon to appear.
        defaultConfig.sparklingPower.additionalRollsAmplifier0 = 1; // Level 1: 1 additional Shiny roll.
        defaultConfig.sparklingPower.additionalRollsAmplifier1 = 2; // Level 2: 2 additional Shiny rolls.
        defaultConfig.sparklingPower.additionalRollsAmplifier2 = 3; // Level 3: 3 additional Shiny rolls.
        defaultConfig.sparklingPower.baseAdditionalRolls = 3;     // Base additional rolls
        defaultConfig.sparklingPower.extraRollsPerAmplifier = 1;    //extra roll per amplifier

        // Default values for Experience Power
        defaultConfig.experiencePower = new ConfigData.ExperiencePowerSettings();
        // Exp. Point Power increases the Experience received for defeating a specific type of Pokémon.
        defaultConfig.experiencePower.additionalExpAmplifier0 = 1.1f; // Level 1: x1.1 bonus.
        defaultConfig.experiencePower.additionalExpAmplifier1 = 1.3f; // Level 2: x1.3 bonus.
        defaultConfig.experiencePower.additionalExpAmplifier2 = 1.5f; // Level 3: x1.5 bonus.
        defaultConfig.experiencePower.baseAdditionalExp = 1.5f; //Base additional Exp
        defaultConfig.experiencePower.extraExpPerAmplifier = 0.5f;    // Extra exp per amplifier

        // Default values for Catch Rate Power
        defaultConfig.catchRatePower = new ConfigData.CatchRatePowerSettings();
        // Catching Power increases the catch rate in battle.
        defaultConfig.catchRatePower.additionalCatchRateAmplifier0 = 1.1f; // Level 1: x1.1 bonus.
        defaultConfig.catchRatePower.additionalCatchRateAmplifier1 = 1.25f; // Level 2: x1.25 bonus.
        defaultConfig.catchRatePower.additionalCatchRateAmplifier2 = 2.0f; // Level 3: x2 bonus.
        defaultConfig.catchRatePower.baseAdditionalCatchRate = 2.0f;    // Base additional Catch Rate
        defaultConfig.catchRatePower.extraCatchRatePerAmplifier = 0.5f;       // Extra Catch Rate per amplifier

        // Default values for Item Drop Power
        defaultConfig.itemDropPower = new ConfigData.ItemDropPowerSettings();
        // Item Drop Power increases the chance for a specific type of Pokémon to drop 1 additional item.
        defaultConfig.itemDropPower.additionalItemDropAmplifier0 = 1.25f; // Level 1: 25% increase (represented as 1.25x).
        defaultConfig.itemDropPower.additionalItemDropAmplifier1 = 1.5f; // Level 2: 50% increase (represented as 1.5x).
        defaultConfig.itemDropPower.additionalItemDropAmplifier2 = 2.0f; // Level 3: 100% increase (represented as 2.0x).
        defaultConfig.itemDropPower.baseAdditionalItemDrop = 2.0f;  //base additional Item Drop
        defaultConfig.itemDropPower.extraItemDropPerAmplifier = 0.5f;   // Extra Item Drop Per Amplifier

        defaultConfig.debugMode = false;

        defaultConfig.experimentalSettings = false;

        return defaultConfig;
    }

    private void saveConfigWithGeneralDescriptions(File configFile) {
        TomlWriter tomlWriter = new TomlWriter();
        Map<String, Object> tomlMap = new LinkedHashMap<>();

        tomlMap.put("sandwichEffectDurationLevel1", configData.sandwichEffectDurationLevel1);
        tomlMap.put("sandwichEffectDurationLevel2", configData.sandwichEffectDurationLevel2);
        tomlMap.put("sandwichEffectDurationLevel3", configData.sandwichEffectDurationLevel3);
        tomlMap.put("maxConcurrentSandwichEffects", configData.maxConcurrentSandwichEffects);
        tomlMap.put("preventEatingWithMaxEffects", configData.preventEatingWithMaxEffects);
        tomlMap.put("enableDynamicPokemonSizes", configData.enableDynamicPokemonSizes);

        tomlMap.put("pokemonSizesMIN_SCALE", configData.pokemonSizesMIN_SCALE);
        tomlMap.put("pokemonSizesMAX_SCALE", configData.pokemonSizesMAX_SCALE);

        // --- Default Scale ---
        Map<String, Object> defaultScaleMap = new LinkedHashMap<>();
        defaultScaleMap.put("XXXS", configData.defaultScale.XXXS);
        defaultScaleMap.put("XXS", configData.defaultScale.XXS);
        defaultScaleMap.put("XS", configData.defaultScale.XS);
        defaultScaleMap.put("S", configData.defaultScale.S);
        defaultScaleMap.put("M", configData.defaultScale.M);
        defaultScaleMap.put("L", configData.defaultScale.L);
        defaultScaleMap.put("XL", configData.defaultScale.XL);
        defaultScaleMap.put("XXL", configData.defaultScale.XXL);
        defaultScaleMap.put("XXXL", configData.defaultScale.XXXL);
        tomlMap.put("defaultScale", defaultScaleMap);

        // --- Teensy Scale ---
        Map<String, Object> teensyScaleMap = new LinkedHashMap<>();
        teensyScaleMap.put("amplifier0", configData.teensyScale.amplifier0);
        teensyScaleMap.put("amplifier1", configData.teensyScale.amplifier1);
        teensyScaleMap.put("amplifier2", configData.teensyScale.amplifier2);
        tomlMap.put("teensyScale", teensyScaleMap);

        // --- Humungo Scale ---
        Map<String, Object> humungoScaleMap = new LinkedHashMap<>();
        humungoScaleMap.put("amplifier0", configData.humungoScale.amplifier0);
        humungoScaleMap.put("amplifier1", configData.humungoScale.amplifier1);
        humungoScaleMap.put("amplifier2", configData.humungoScale.amplifier2);
        tomlMap.put("humungoScale", humungoScaleMap);

        // --- Encounter Power ---
        Map<String, Object> encounterPowerMap = new LinkedHashMap<>();
        encounterPowerMap.put("amplifier0", configData.encounterPower.amplifier0);
        encounterPowerMap.put("amplifier1", configData.encounterPower.amplifier1);
        encounterPowerMap.put("amplifier2", configData.encounterPower.amplifier2);
        encounterPowerMap.put("defaultMultiplier", configData.encounterPower.defaultMultiplier);
        encounterPowerMap.put("increasePerLevel", configData.encounterPower.increasePerLevel);
        tomlMap.put("encounterPower", encounterPowerMap);

        // --- Sparkling Power ---
        Map<String, Object> sparklingPowerMap = new LinkedHashMap<>();
        sparklingPowerMap.put("additionalRollsAmplifier0", configData.sparklingPower.additionalRollsAmplifier0);
        sparklingPowerMap.put("additionalRollsAmplifier1", configData.sparklingPower.additionalRollsAmplifier1);
        sparklingPowerMap.put("additionalRollsAmplifier2", configData.sparklingPower.additionalRollsAmplifier2);
        sparklingPowerMap.put("baseAdditionalRolls", configData.sparklingPower.baseAdditionalRolls);
        sparklingPowerMap.put("extraRollsPerAmplifier", configData.sparklingPower.extraRollsPerAmplifier);
        tomlMap.put("sparklingPower", sparklingPowerMap);

        // --- Experience Power ---
        Map<String, Object> experiencePowerMap = new LinkedHashMap<>();
        experiencePowerMap.put("additionalExpAmplifier0", configData.experiencePower.additionalExpAmplifier0);
        experiencePowerMap.put("additionalExpAmplifier1", configData.experiencePower.additionalExpAmplifier1);
        experiencePowerMap.put("additionalExpAmplifier2", configData.experiencePower.additionalExpAmplifier2);
        experiencePowerMap.put("baseAdditionalExp", configData.experiencePower.baseAdditionalExp);
        experiencePowerMap.put("extraExpPerAmplifier", configData.experiencePower.extraExpPerAmplifier);
        tomlMap.put("experiencePower", experiencePowerMap);

        // --- Catch Rate Power ---
        Map<String, Object> catchRatePowerMap = new LinkedHashMap<>();
        catchRatePowerMap.put("additionalCatchRateAmplifier0", configData.catchRatePower.additionalCatchRateAmplifier0);
        catchRatePowerMap.put("additionalCatchRateAmplifier1", configData.catchRatePower.additionalCatchRateAmplifier1);
        catchRatePowerMap.put("additionalCatchRateAmplifier2", configData.catchRatePower.additionalCatchRateAmplifier2);
        catchRatePowerMap.put("baseAdditionalCatchRate", configData.catchRatePower.baseAdditionalCatchRate);
        catchRatePowerMap.put("extraCatchRatePerAmplifier", configData.catchRatePower.extraCatchRatePerAmplifier);
        tomlMap.put("catchRatePower", catchRatePowerMap);

        // --- Item Drop Power ---
        Map<String, Object> itemDropPowerMap = new LinkedHashMap<>();
        itemDropPowerMap.put("additionalItemDropAmplifier1", configData.itemDropPower.additionalItemDropAmplifier1);
        itemDropPowerMap.put("additionalItemDropAmplifier2", configData.itemDropPower.additionalItemDropAmplifier2);
        itemDropPowerMap.put("baseAdditionalItemDrop", configData.itemDropPower.baseAdditionalItemDrop);
        itemDropPowerMap.put("extraItemDropPerAmplifier", configData.itemDropPower.extraItemDropPerAmplifier);
        tomlMap.put("itemDropPower", itemDropPowerMap);

        // --- DEBUG SETTINGS
        tomlMap.put("debugMode", configData.debugMode);

        // --- EXPERIMENTAL SETTINGS
        tomlMap.put("experimentalSettings", configData.experimentalSettings);

        StringBuilder tomlContent = new StringBuilder();

        tomlContent.append("# Duration of sandwich effects for each level in ticks (20 ticks = 1 second) (36000 = 30 minutes).\n");
        tomlContent.append(tomlWriter.write(Map.of("sandwichEffectDurationLevel1", configData.sandwichEffectDurationLevel1))).append("\n");
        tomlContent.append(tomlWriter.write(Map.of("sandwichEffectDurationLevel2", configData.sandwichEffectDurationLevel2))).append("\n");
        tomlContent.append(tomlWriter.write(Map.of("sandwichEffectDurationLevel3", configData.sandwichEffectDurationLevel3))).append("\n");
        tomlContent.append("# Maximum number of concurrent sandwich effects allowed.\n");
        tomlContent.append(tomlWriter.write(Map.of("maxConcurrentSandwichEffects", configData.maxConcurrentSandwichEffects))).append("\n");
        tomlContent.append("# Prevent eating another sandwich when the maximum number of effects are already active.\n");
        tomlContent.append(tomlWriter.write(Map.of("preventEatingWithMaxEffects", configData.preventEatingWithMaxEffects))).append("\n");
        tomlContent.append("# Enable(true) or Disable(false) dynamic size changes of Pokemon. | Note: Disabling will turn Teensy and Humungo non functional & wild Pokemon wont spawn in different sizes! \n");
        tomlContent.append(tomlWriter.write(Map.of("enableDynamicPokemonSizes", configData.enableDynamicPokemonSizes))).append("\n");

        tomlContent.append("# Minimum and maximum scale modifiers for Pokemon sizes.\n");
        tomlContent.append("# These values act as multipliers to the default Pokemon size. For example:\n");
        tomlContent.append("# pokemonSizesMIN_SCALE = 0.8 means 80% of the normal size.\n");
        tomlContent.append("# pokemonSizesMAX_SCALE = 1.2 means 120% of the normal size.\n");
        tomlContent.append(tomlWriter.write(Map.of("pokemonSizesMIN_SCALE", configData.pokemonSizesMIN_SCALE))).append("\n");
        tomlContent.append(tomlWriter.write(Map.of("pokemonSizesMAX_SCALE", configData.pokemonSizesMAX_SCALE))).append("\n");


        tomlContent.append("# Settings for the Default scale distribution (when no sandwich powers are active).\n");
        tomlContent.append("# This determines the percentage chance of a Pokemon spawning with a certain size.\n");
        tomlContent.append("# defaultScale:  Represents a list of scales with associated probabilities.\n");
        tomlContent.append(tomlWriter.write(Map.of("defaultScale", defaultScaleMap))).append("\n");

        tomlContent.append("# Settings for Teensy Power scale distribution.\n");
        tomlContent.append("# This power drastically increases the chance of smaller Pokemon spawning.\n");
        tomlContent.append("# teensyScale: Represents a list of scales with associated probabilities.\n");
        tomlContent.append(tomlWriter.write(Map.of("teensyScale", teensyScaleMap))).append("\n");

        tomlContent.append("# Settings for Humungo Power scale distribution.\n");
        tomlContent.append("# This power drastically increases the chance of larger Pokemon spawning.\n");
        tomlContent.append("# humungoScale: Represents a list of scales with associated probabilities.\n");
        tomlContent.append(tomlWriter.write(Map.of("humungoScale", humungoScaleMap))).append("\n");

        tomlContent.append("# Settings for Encounter Power weight multipliers.\n");
        tomlContent.append("# Encounter Power forces a specific type of Pokémon to spawn, if possible.\n");
        tomlContent.append("# The levels increase the chance of forcing the specified type:\n");
        tomlContent.append("# Level 1: 50% chance to force spawn.\n");
        tomlContent.append("# Level 2: 75% chance to force spawn.\n");
        tomlContent.append("# Level 3: 100% chance to force spawn.\n");
        tomlContent.append(tomlWriter.write(Map.of("encounterPower", encounterPowerMap))).append("\n");

        tomlContent.append("# Settings for Sparkling Power additional shiny rolls.\n");
        tomlContent.append("# Sparkling Power increases the chance for Shiny Pokémon to appear by granting additional rolls.\n");
        tomlContent.append("# Each level adds a number of extra chances to find a shiny Pokemon:\n");
        tomlContent.append("# Level 1: 1 additional Shiny roll\n");
        tomlContent.append("# Level 2: 2 additional Shiny rolls\n");
        tomlContent.append("# Level 3: 3 additional Shiny rolls\n");
        tomlContent.append(tomlWriter.write(Map.of("sparklingPower", sparklingPowerMap))).append("\n");

        tomlContent.append("# Settings for Exp. Point Power.\n");
        tomlContent.append("# Exp. Point Power increases the Experience received for defeating a specific type of Pokémon.\n");
        tomlContent.append("# The levels provide the following multipliers:\n");
        tomlContent.append("# Level 1: x1.1 bonus\n");
        tomlContent.append("# Level 2: x1.3 bonus\n");
        tomlContent.append("# Level 3: x1.5 bonus\n");
        tomlContent.append(tomlWriter.write(Map.of("experiencePower", experiencePowerMap))).append("\n");

        tomlContent.append("# Settings for Catching Power.\n");
        tomlContent.append("# Catching Power increases the catch rate in battle.\n");
        tomlContent.append("# Level 1: x1.1 bonus.\n");
        tomlContent.append("# Level 2: x1.25 bonus.\n");
        tomlContent.append("# Level 3: x2 bonus.\n");
        tomlContent.append(tomlWriter.write(Map.of("catchRatePower", catchRatePowerMap))).append("\n");

        tomlContent.append("# Settings for Item Drop Power.\n");
        tomlContent.append("# Item Drop Power increases the chance for a specific type of Pokémon to drop 1 additional item.\n");
        tomlContent.append("# The levels increase the chance of the extra drop:\n");
        tomlContent.append("# Level 1: 25% increase\n");
        tomlContent.append("# Level 2: 50% increase\n");
        tomlContent.append("# Level 3: 100% increase\n");
        tomlContent.append(tomlWriter.write(Map.of("itemDropPower", itemDropPowerMap))).append("\n");

        // --- DEBUG SETTINGS
        tomlContent.append("# Enables or disables debug mode. When enabled, more detailed information is printed.\n");
        tomlContent.append(tomlWriter.write(Map.of("debugMode", configData.debugMode))).append("\n"); // Add debugMode to the file content

        // --- EXPERIMENTAL SETTINGS
        tomlContent.append("# Enables or disables experimental settings. Turning this on might result in undocumented changes and should only be used in a development environment to compare results.\n");
        tomlContent.append(tomlWriter.write(Map.of("experimentalSettings", configData.experimentalSettings))).append("\n");

        // Write the constructed content to the configuration file
        try (FileWriter writer = new FileWriter(configFile)) {
            writer.write(tomlContent.toString());
        } catch (IOException e) {
            System.err.println("Failed to save configuration to file: " + configFile + ". Error: " + e.getMessage()); //Use System.err for errors
            throw new RuntimeException("Failed to save configuration to file: " + configFile, e);  // Re-throw to match original
        }
    }


    public static class ConfigData {
        public float pokemonSizesMIN_SCALE;
        public float pokemonSizesMAX_SCALE;
        public DefaultScaleSettings defaultScale;
        public TeensyScaleSettings teensyScale;
        public HumungoScaleSettings humungoScale;
        public EncounterPowerSettings encounterPower;
        public SparklingPowerSettings sparklingPower;
        public ExperiencePowerSettings experiencePower;
        public CatchRatePowerSettings catchRatePower;
        public ItemDropPowerSettings itemDropPower;
        public boolean debugMode;
        public boolean experimentalSettings;
        public int sandwichEffectDurationLevel1;
        public int sandwichEffectDurationLevel2;
        public int sandwichEffectDurationLevel3;
        public int maxConcurrentSandwichEffects;
        public boolean preventEatingWithMaxEffects;
        public boolean enableDynamicPokemonSizes;


        public static class DefaultScaleSettings {
            public float XXXS;
            public float XXS;
            public float XS;
            public float S;
            public float M;
            public float L;
            public float XL;
            public float XXL;
            public float XXXL;
        }

        public static class TeensyScaleSettings {
            public TeensyScaleAmplifierSettings amplifier0;
            public TeensyScaleAmplifierSettings amplifier1;
            public TeensyScaleAmplifierSettings amplifier2;
        }

        public static class TeensyScaleAmplifierSettings {
            public float XXXS;
            public float XXS;
            public float XS;
            public float S;
        }

        public static class HumungoScaleSettings {
            public HumungoScaleAmplifierSettings amplifier0;
            public HumungoScaleAmplifierSettings amplifier1;
            public HumungoScaleAmplifierSettings amplifier2;
        }

        public static class HumungoScaleAmplifierSettings {
            public float L;
            public float XL;
            public float XXL;
            public float XXXL;
        }

        public static class EncounterPowerSettings {
            public float amplifier0;
            public float amplifier1;
            public float amplifier2;
            public float defaultMultiplier;
            public float increasePerLevel;
        }

        public static class SparklingPowerSettings {
            public int additionalRollsAmplifier0;
            public int additionalRollsAmplifier1;
            public int additionalRollsAmplifier2;
            public int baseAdditionalRolls;
            public int extraRollsPerAmplifier;
        }

        public static class ExperiencePowerSettings {
            public float additionalExpAmplifier0;
            public float additionalExpAmplifier1;
            public float additionalExpAmplifier2;
            public float baseAdditionalExp;
            public float extraExpPerAmplifier;
        }

        public static class CatchRatePowerSettings {
            public float additionalCatchRateAmplifier0;
            public float additionalCatchRateAmplifier1;
            public float additionalCatchRateAmplifier2;
            public float baseAdditionalCatchRate;
            public float extraCatchRatePerAmplifier;
        }

        public static class ItemDropPowerSettings {
            public float additionalItemDropAmplifier0;
            public float additionalItemDropAmplifier1;
            public float additionalItemDropAmplifier2;
            public float baseAdditionalItemDrop;
            public float extraItemDropPerAmplifier;
        }

    }
}