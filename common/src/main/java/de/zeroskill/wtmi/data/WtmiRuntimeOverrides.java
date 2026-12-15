package de.zeroskill.wtmi.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.zeroskill.wtmi.calculator.CalcPowerType;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;

/**
 * Runtime overrides persisted in {@code config/wtmi_overrides.json} and layered cleanly on top of
 * datapack {@link PowerSettings} so server admins / Admin Settings GUI can tune durations,
 * multipliers, and toggles live without editing datapack files.
 */
public final class WtmiRuntimeOverrides {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private Integer defaultDurationTicks;
    private Boolean persistAcrossRestart;
    private Boolean persistAcrossDeath;
    private Boolean replaceActiveMealOnEat;
    private final EnumMap<CalcPowerType, Boolean> enabledPowers = new EnumMap<>(CalcPowerType.class);
    private double[] encounterForceChances;
    private PowerSettings.EncounterFallbackStrategy encounterFallbackStrategy;
    private double[] catchingMultipliers;
    private double[] expPointMultipliers;
    private double[] itemDropExtraChances;
    private int[] sparklingExtraRolls;
    private int[] titleExtraRolls;
    private double[] eggHatchSpeedMultipliers;
    private double[] eggBasketRateMultipliers;
    private Integer eggPastureRangeBlocks;
    private int[] raidExtraRewards;

    public synchronized boolean isEmpty() {
        return defaultDurationTicks == null
                && persistAcrossRestart == null
                && persistAcrossDeath == null
                && replaceActiveMealOnEat == null
                && enabledPowers.isEmpty()
                && encounterForceChances == null
                && encounterFallbackStrategy == null
                && catchingMultipliers == null
                && expPointMultipliers == null
                && itemDropExtraChances == null
                && sparklingExtraRolls == null
                && titleExtraRolls == null
                && eggHatchSpeedMultipliers == null
                && eggBasketRateMultipliers == null
                && eggPastureRangeBlocks == null
                && raidExtraRewards == null;
    }

    public synchronized void clear() {
        defaultDurationTicks = null;
        persistAcrossRestart = null;
        persistAcrossDeath = null;
        replaceActiveMealOnEat = null;
        enabledPowers.clear();
        encounterForceChances = null;
        encounterFallbackStrategy = null;
        catchingMultipliers = null;
        expPointMultipliers = null;
        itemDropExtraChances = null;
        sparklingExtraRolls = null;
        titleExtraRolls = null;
        eggHatchSpeedMultipliers = null;
        eggBasketRateMultipliers = null;
        eggPastureRangeBlocks = null;
        raidExtraRewards = null;
    }

    public synchronized void setDefaultDurationTicks(Integer ticks) {
        if (ticks != null && ticks <= 0) {
            throw new IllegalArgumentException("defaultDurationTicks must be > 0");
        }
        this.defaultDurationTicks = ticks;
    }

    public synchronized void setPersistAcrossRestart(Boolean value) {
        this.persistAcrossRestart = value;
    }

    public synchronized void setPersistAcrossDeath(Boolean value) {
        this.persistAcrossDeath = value;
    }

    public synchronized void setReplaceActiveMealOnEat(Boolean value) {
        this.replaceActiveMealOnEat = value;
    }

    public synchronized void setPowerEnabled(CalcPowerType powerType, Boolean enabled) {
        if (enabled == null) {
            enabledPowers.remove(powerType);
        } else {
            enabledPowers.put(powerType, enabled);
        }
    }

    public synchronized void setEncounterForceChances(double[] chances) {
        this.encounterForceChances = chances != null ? chances.clone() : null;
    }

    public synchronized void setEncounterFallbackStrategy(PowerSettings.EncounterFallbackStrategy strategy) {
        this.encounterFallbackStrategy = strategy;
    }

    public synchronized void setCatchingMultipliers(double[] multipliers) {
        this.catchingMultipliers = multipliers != null ? multipliers.clone() : null;
    }

    public synchronized void setExpPointMultipliers(double[] multipliers) {
        this.expPointMultipliers = multipliers != null ? multipliers.clone() : null;
    }

    public synchronized void setItemDropExtraChances(double[] chances) {
        this.itemDropExtraChances = chances != null ? chances.clone() : null;
    }

    public synchronized void setSparklingExtraRolls(int[] rolls) {
        this.sparklingExtraRolls = rolls != null ? rolls.clone() : null;
    }

    public synchronized void setTitleExtraRolls(int[] rolls) {
        this.titleExtraRolls = rolls != null ? rolls.clone() : null;
    }

    public synchronized void setEggHatchSpeedMultipliers(double[] multipliers) {
        this.eggHatchSpeedMultipliers = multipliers != null ? multipliers.clone() : null;
    }

    public synchronized void setEggBasketRateMultipliers(double[] multipliers) {
        this.eggBasketRateMultipliers = multipliers != null ? multipliers.clone() : null;
    }

    public synchronized void setEggPastureRangeBlocks(Integer rangeBlocks) {
        if (rangeBlocks != null && rangeBlocks < 0) {
            throw new IllegalArgumentException("eggPastureRangeBlocks must be >= 0");
        }
        this.eggPastureRangeBlocks = rangeBlocks;
    }

    public synchronized void setRaidExtraRewards(int[] rewards) {
        this.raidExtraRewards = rewards != null ? rewards.clone() : null;
    }

    public synchronized PowerSettings applyTo(PowerSettings base) {
        if (isEmpty()) {
            return base;
        }
        EnumMap<CalcPowerType, Boolean> mergedEnabled = new EnumMap<>(CalcPowerType.class);
        mergedEnabled.putAll(base.enabledPowers());
        mergedEnabled.putAll(enabledPowers);

        return new PowerSettings(
                defaultDurationTicks != null ? defaultDurationTicks : base.defaultDurationTicks(),
                persistAcrossRestart != null ? persistAcrossRestart : base.persistAcrossRestart(),
                persistAcrossDeath != null ? persistAcrossDeath : base.persistAcrossDeath(),
                replaceActiveMealOnEat != null ? replaceActiveMealOnEat : base.replaceActiveMealOnEat(),
                mergedEnabled,
                encounterForceChances != null ? encounterForceChances : base.encounterForceChances(),
                encounterFallbackStrategy != null ? encounterFallbackStrategy : base.encounterFallbackStrategy(),
                catchingMultipliers != null ? catchingMultipliers : base.catchingMultipliers(),
                expPointMultipliers != null ? expPointMultipliers : base.expPointMultipliers(),
                itemDropExtraChances != null ? itemDropExtraChances : base.itemDropExtraChances(),
                sparklingExtraRolls != null ? sparklingExtraRolls : base.sparklingExtraRolls(),
                titleExtraRolls != null ? titleExtraRolls : base.titleExtraRolls(),
                base.humungoRanges(),
                base.humungoScaleMapping(),
                base.teensyRanges(),
                base.teensyScaleMapping(),
                eggHatchSpeedMultipliers != null ? eggHatchSpeedMultipliers : base.eggHatchSpeedMultipliers(),
                eggBasketRateMultipliers != null ? eggBasketRateMultipliers : base.eggBasketRateMultipliers(),
                eggPastureRangeBlocks != null ? eggPastureRangeBlocks : base.eggPastureRangeBlocks(),
                raidExtraRewards != null ? raidExtraRewards : base.raidExtraRewards(),
                base.calculatorRules()
        );
    }

    public synchronized void save(Path file) throws IOException {
        JsonObject root = new JsonObject();
        if (defaultDurationTicks != null) root.addProperty("default_duration_ticks", defaultDurationTicks);
        if (persistAcrossRestart != null) root.addProperty("persist_across_restart", persistAcrossRestart);
        if (persistAcrossDeath != null) root.addProperty("persist_across_death", persistAcrossDeath);
        if (replaceActiveMealOnEat != null) root.addProperty("replace_active_meal_on_eat", replaceActiveMealOnEat);
        if (!enabledPowers.isEmpty()) {
            JsonObject ep = new JsonObject();
            for (Map.Entry<CalcPowerType, Boolean> e : enabledPowers.entrySet()) {
                ep.addProperty(e.getKey().id(), e.getValue());
            }
            root.add("enabled_powers", ep);
        }
        if (encounterForceChances != null) root.add("encounter_force_chances", toDoubleArray(encounterForceChances));
        if (encounterFallbackStrategy != null) root.addProperty("encounter_fallback_strategy", encounterFallbackStrategy.id());
        if (catchingMultipliers != null) root.add("catching_multipliers", toDoubleArray(catchingMultipliers));
        if (expPointMultipliers != null) root.add("exp_point_multipliers", toDoubleArray(expPointMultipliers));
        if (itemDropExtraChances != null) root.add("item_drop_extra_chances", toDoubleArray(itemDropExtraChances));
        if (sparklingExtraRolls != null) root.add("sparkling_extra_rolls", toIntArray(sparklingExtraRolls));
        if (titleExtraRolls != null) root.add("title_extra_rolls", toIntArray(titleExtraRolls));
        if (eggHatchSpeedMultipliers != null) root.add("egg_hatch_speed_multipliers", toDoubleArray(eggHatchSpeedMultipliers));
        if (eggBasketRateMultipliers != null) root.add("egg_basket_rate_multipliers", toDoubleArray(eggBasketRateMultipliers));
        if (eggPastureRangeBlocks != null) root.addProperty("egg_pasture_range_blocks", eggPastureRangeBlocks);
        if (raidExtraRewards != null) root.add("raid_extra_rewards", toIntArray(raidExtraRewards));

        if (file.getParent() != null) {
            Files.createDirectories(file.getParent());
        }
        Files.writeString(file, GSON.toJson(root) + "\n", StandardCharsets.UTF_8);
    }

    public synchronized void load(Path file) throws IOException {
        clear();
        if (!Files.exists(file)) {
            return;
        }
        String content = Files.readString(file, StandardCharsets.UTF_8);
        JsonObject root = JsonParser.parseString(content).getAsJsonObject();
        if (root.has("default_duration_ticks")) setDefaultDurationTicks(root.get("default_duration_ticks").getAsInt());
        if (root.has("persist_across_restart")) setPersistAcrossRestart(root.get("persist_across_restart").getAsBoolean());
        if (root.has("persist_across_death")) setPersistAcrossDeath(root.get("persist_across_death").getAsBoolean());
        if (root.has("replace_active_meal_on_eat")) setReplaceActiveMealOnEat(root.get("replace_active_meal_on_eat").getAsBoolean());
        if (root.has("enabled_powers") && root.get("enabled_powers").isJsonObject()) {
            JsonObject ep = root.getAsJsonObject("enabled_powers");
            for (String key : ep.keySet()) {
                enabledPowers.put(CalcPowerType.fromId(key), ep.get(key).getAsBoolean());
            }
        }
        if (root.has("encounter_force_chances")) encounterForceChances = readDoubleArray3(root.getAsJsonArray("encounter_force_chances"));
        if (root.has("encounter_fallback_strategy")) encounterFallbackStrategy = PowerSettings.EncounterFallbackStrategy.fromId(root.get("encounter_fallback_strategy").getAsString());
        if (root.has("catching_multipliers")) catchingMultipliers = readDoubleArray3(root.getAsJsonArray("catching_multipliers"));
        if (root.has("exp_point_multipliers")) expPointMultipliers = readDoubleArray3(root.getAsJsonArray("exp_point_multipliers"));
        if (root.has("item_drop_extra_chances")) itemDropExtraChances = readDoubleArray3(root.getAsJsonArray("item_drop_extra_chances"));
        if (root.has("sparkling_extra_rolls")) sparklingExtraRolls = readIntArray3(root.getAsJsonArray("sparkling_extra_rolls"));
        if (root.has("title_extra_rolls")) titleExtraRolls = readIntArray3(root.getAsJsonArray("title_extra_rolls"));
        if (root.has("egg_hatch_speed_multipliers")) eggHatchSpeedMultipliers = readDoubleArray3(root.getAsJsonArray("egg_hatch_speed_multipliers"));
        if (root.has("egg_basket_rate_multipliers")) eggBasketRateMultipliers = readDoubleArray3(root.getAsJsonArray("egg_basket_rate_multipliers"));
        if (root.has("egg_pasture_range_blocks")) setEggPastureRangeBlocks(root.get("egg_pasture_range_blocks").getAsInt());
        if (root.has("raid_extra_rewards")) raidExtraRewards = readIntArray3(root.getAsJsonArray("raid_extra_rewards"));
    }

    private static JsonArray toDoubleArray(double[] values) {
        JsonArray arr = new JsonArray();
        for (double v : values) arr.add(v);
        return arr;
    }

    private static JsonArray toIntArray(int[] values) {
        JsonArray arr = new JsonArray();
        for (int v : values) arr.add(v);
        return arr;
    }

    private static double[] readDoubleArray3(JsonArray arr) {
        if (arr.size() != 3) throw new IllegalArgumentException("Expected array of length 3, got " + arr.size());
        double[] out = new double[3];
        for (int i = 0; i < 3; i++) out[i] = arr.get(i).getAsDouble();
        return out;
    }

    private static int[] readIntArray3(JsonArray arr) {
        if (arr.size() != 3) throw new IllegalArgumentException("Expected array of length 3, got " + arr.size());
        int[] out = new int[3];
        for (int i = 0; i < 3; i++) out[i] = arr.get(i).getAsInt();
        return out;
    }
}
