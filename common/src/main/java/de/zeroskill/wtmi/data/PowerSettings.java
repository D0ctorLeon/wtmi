package de.zeroskill.wtmi.data;

import de.zeroskill.wtmi.calculator.CalcPowerType;
import de.zeroskill.wtmi.calculator.CalculatorRules;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable datapack-configurable Meal Power settings and lifecycle rules.
 */
public final class PowerSettings {

    public enum EncounterFallbackStrategy {
        NORMAL_SELECTION("normal_selection"),
        CANCEL_SPAWN("cancel_spawn");

        private final String id;

        EncounterFallbackStrategy(String id) {
            this.id = id;
        }

        public String id() {
            return id;
        }

        public static EncounterFallbackStrategy fromId(String raw) {
            if (raw == null || raw.isBlank()) {
                throw new IllegalArgumentException("Encounter fallback strategy must not be blank");
            }
            for (EncounterFallbackStrategy value : values()) {
                if (value.id.equalsIgnoreCase(raw.trim()) || value.name().equalsIgnoreCase(raw.trim())) {
                    return value;
                }
            }
            throw new IllegalArgumentException("Unknown encounter fallback strategy: " + raw);
        }
    }

    public static final class SizeRange {
        private final int min;
        private final int max;

        public SizeRange(int min, int max) {
            if (min < 0 || max > 255 || min > max) {
                throw new IllegalArgumentException("Invalid inclusive size range [" + min + ", " + max + "] (must be within [0, 255] with min <= max)");
            }
            this.min = min;
            this.max = max;
        }

        public int min() {
            return min;
        }

        public int max() {
            return max;
        }
    }

    public static final class ScaleMapping {
        private final float minScale;
        private final float maxScale;

        public ScaleMapping(float minScale, float maxScale) {
            if (Float.isNaN(minScale) || Float.isNaN(maxScale) || minScale <= 0f || minScale > maxScale) {
                throw new IllegalArgumentException("Invalid scale mapping [" + minScale + ", " + maxScale + "]");
            }
            this.minScale = minScale;
            this.maxScale = maxScale;
        }

        public float minScale() {
            return minScale;
        }

        public float maxScale() {
            return maxScale;
        }

        public float mapSizeValue(int sizeValue) {
            int clamped = Math.max(0, Math.min(255, sizeValue));
            return minScale + (maxScale - minScale) * (clamped / 255.0f);
        }
    }

    private final int defaultDurationTicks;
    private final boolean persistAcrossRestart;
    private final boolean persistAcrossDeath;
    private final boolean replaceActiveMealOnEat;
    private final Map<CalcPowerType, Boolean> enabledPowers;
    private final double[] encounterForceChances;
    private final EncounterFallbackStrategy encounterFallbackStrategy;
    private final double[] catchingMultipliers;
    private final double[] expPointMultipliers;
    private final double[] itemDropExtraChances;
    private final int[] sparklingExtraRolls;
    private final int[] titleExtraRolls;
    private final SizeRange[] humungoRanges;
    private final ScaleMapping humungoScaleMapping;
    private final SizeRange[] teensyRanges;
    private final ScaleMapping teensyScaleMapping;
    private final double[] eggHatchSpeedMultipliers;
    private final double[] eggBasketRateMultipliers;
    private final int eggPastureRangeBlocks;
    private final int[] raidExtraRewards;
    private final CalculatorRules calculatorRules;

    public static final double[] DEFAULT_EGG_BASKET_RATE_MULTIPLIERS = {5.0, 7.0, 10.0};
    public static final int DEFAULT_EGG_PASTURE_RANGE_BLOCKS = 32;

    public PowerSettings(
            int defaultDurationTicks,
            boolean persistAcrossRestart,
            boolean persistAcrossDeath,
            boolean replaceActiveMealOnEat,
            Map<CalcPowerType, Boolean> enabledPowers,
            double[] encounterForceChances,
            EncounterFallbackStrategy encounterFallbackStrategy,
            double[] catchingMultipliers,
            double[] expPointMultipliers,
            double[] itemDropExtraChances,
            int[] sparklingExtraRolls,
            int[] titleExtraRolls,
            SizeRange[] humungoRanges,
            ScaleMapping humungoScaleMapping,
            SizeRange[] teensyRanges,
            ScaleMapping teensyScaleMapping,
            double[] eggHatchSpeedMultipliers,
            int[] raidExtraRewards,
            CalculatorRules calculatorRules
    ) {
        this(
                defaultDurationTicks,
                persistAcrossRestart,
                persistAcrossDeath,
                replaceActiveMealOnEat,
                enabledPowers,
                encounterForceChances,
                encounterFallbackStrategy,
                catchingMultipliers,
                expPointMultipliers,
                itemDropExtraChances,
                sparklingExtraRolls,
                titleExtraRolls,
                humungoRanges,
                humungoScaleMapping,
                teensyRanges,
                teensyScaleMapping,
                eggHatchSpeedMultipliers,
                DEFAULT_EGG_BASKET_RATE_MULTIPLIERS,
                DEFAULT_EGG_PASTURE_RANGE_BLOCKS,
                raidExtraRewards,
                calculatorRules
        );
    }

    public PowerSettings(
            int defaultDurationTicks,
            boolean persistAcrossRestart,
            boolean persistAcrossDeath,
            boolean replaceActiveMealOnEat,
            Map<CalcPowerType, Boolean> enabledPowers,
            double[] encounterForceChances,
            EncounterFallbackStrategy encounterFallbackStrategy,
            double[] catchingMultipliers,
            double[] expPointMultipliers,
            double[] itemDropExtraChances,
            int[] sparklingExtraRolls,
            int[] titleExtraRolls,
            SizeRange[] humungoRanges,
            ScaleMapping humungoScaleMapping,
            SizeRange[] teensyRanges,
            ScaleMapping teensyScaleMapping,
            double[] eggHatchSpeedMultipliers,
            double[] eggBasketRateMultipliers,
            int eggPastureRangeBlocks,
            int[] raidExtraRewards,
            CalculatorRules calculatorRules
    ) {
        if (defaultDurationTicks <= 0) {
            throw new IllegalArgumentException("defaultDurationTicks must be > 0, got " + defaultDurationTicks);
        }
        if (eggPastureRangeBlocks < 0) {
            throw new IllegalArgumentException("eggPastureRangeBlocks must be >= 0, got " + eggPastureRangeBlocks);
        }
        validateProbabilities("encounterForceChances", encounterForceChances);
        validatePositiveMultipliers("catchingMultipliers", catchingMultipliers);
        validatePositiveMultipliers("expPointMultipliers", expPointMultipliers);
        validateProbabilities("itemDropExtraChances", itemDropExtraChances);
        validateNonNegativeInts("sparklingExtraRolls", sparklingExtraRolls);
        validateNonNegativeInts("titleExtraRolls", titleExtraRolls);
        validateSizeRanges("humungoRanges", humungoRanges);
        validateSizeRanges("teensyRanges", teensyRanges);
        validatePositiveMultipliers("eggHatchSpeedMultipliers", eggHatchSpeedMultipliers);
        validatePositiveMultipliers("eggBasketRateMultipliers", eggBasketRateMultipliers);
        validateNonNegativeInts("raidExtraRewards", raidExtraRewards);

        this.defaultDurationTicks = defaultDurationTicks;
        this.persistAcrossRestart = persistAcrossRestart;
        this.persistAcrossDeath = persistAcrossDeath;
        this.replaceActiveMealOnEat = replaceActiveMealOnEat;

        EnumMap<CalcPowerType, Boolean> enabledCopy = new EnumMap<>(CalcPowerType.class);
        for (CalcPowerType type : CalcPowerType.values()) {
            enabledCopy.put(type, enabledPowers != null ? enabledPowers.getOrDefault(type, true) : true);
        }
        this.enabledPowers = Collections.unmodifiableMap(enabledCopy);

        this.encounterForceChances = Arrays.copyOf(encounterForceChances, 3);
        this.encounterFallbackStrategy = Objects.requireNonNull(encounterFallbackStrategy, "encounterFallbackStrategy");
        this.catchingMultipliers = Arrays.copyOf(catchingMultipliers, 3);
        this.expPointMultipliers = Arrays.copyOf(expPointMultipliers, 3);
        this.itemDropExtraChances = Arrays.copyOf(itemDropExtraChances, 3);
        this.sparklingExtraRolls = Arrays.copyOf(sparklingExtraRolls, 3);
        this.titleExtraRolls = Arrays.copyOf(titleExtraRolls, 3);
        this.humungoRanges = Arrays.copyOf(humungoRanges, 3);
        this.humungoScaleMapping = Objects.requireNonNull(humungoScaleMapping, "humungoScaleMapping");
        this.teensyRanges = Arrays.copyOf(teensyRanges, 3);
        this.teensyScaleMapping = Objects.requireNonNull(teensyScaleMapping, "teensyScaleMapping");
        this.eggHatchSpeedMultipliers = Arrays.copyOf(eggHatchSpeedMultipliers, 3);
        this.eggBasketRateMultipliers = Arrays.copyOf(eggBasketRateMultipliers, 3);
        this.eggPastureRangeBlocks = eggPastureRangeBlocks;
        this.raidExtraRewards = Arrays.copyOf(raidExtraRewards, 3);
        this.calculatorRules = Objects.requireNonNull(calculatorRules, "calculatorRules");
    }

    public static PowerSettings scarletVioletDefault() {
        EnumMap<CalcPowerType, Boolean> enabled = new EnumMap<>(CalcPowerType.class);
        for (CalcPowerType type : CalcPowerType.values()) {
            enabled.put(type, type != CalcPowerType.TITLE_POWER && type != CalcPowerType.RAID_POWER);
        }
        return new PowerSettings(
                36000,
                false,
                true,
                true,
                enabled,
                new double[]{0.5, 0.75, 1.0},
                EncounterFallbackStrategy.NORMAL_SELECTION,
                new double[]{1.1, 1.25, 2.0},
                new double[]{1.1, 1.3, 1.5},
                new double[]{0.25, 0.5, 1.0},
                new int[]{1, 2, 3},
                new int[]{1, 2, 3},
                new SizeRange[]{new SizeRange(128, 255), new SizeRange(160, 255), new SizeRange(192, 255)},
                new ScaleMapping(0.75f, 1.25f),
                new SizeRange[]{new SizeRange(0, 127), new SizeRange(0, 95), new SizeRange(0, 63)},
                new ScaleMapping(0.75f, 1.25f),
                new double[]{1.25, 1.5, 2.0},
                DEFAULT_EGG_BASKET_RATE_MULTIPLIERS,
                DEFAULT_EGG_PASTURE_RANGE_BLOCKS,
                new int[]{1, 2, 3},
                CalculatorRules.SCARLET_VIOLET_DEFAULT
        );
    }

    public int defaultDurationTicks() {
        return defaultDurationTicks;
    }

    public boolean persistAcrossRestart() {
        return persistAcrossRestart;
    }

    public boolean persistAcrossDeath() {
        return persistAcrossDeath;
    }

    public boolean replaceActiveMealOnEat() {
        return replaceActiveMealOnEat;
    }

    public boolean isPowerEnabled(CalcPowerType powerType) {
        return enabledPowers.getOrDefault(powerType, true);
    }

    public Map<CalcPowerType, Boolean> enabledPowers() {
        return enabledPowers;
    }

    public double encounterForceChance(int level) {
        return encounterForceChances[clampLevelIndex(level)];
    }

    public double[] encounterForceChances() {
        return Arrays.copyOf(encounterForceChances, 3);
    }

    public EncounterFallbackStrategy encounterFallbackStrategy() {
        return encounterFallbackStrategy;
    }

    public double catchingMultiplier(int level) {
        return catchingMultipliers[clampLevelIndex(level)];
    }

    public double[] catchingMultipliers() {
        return Arrays.copyOf(catchingMultipliers, 3);
    }

    public double expPointMultiplier(int level) {
        return expPointMultipliers[clampLevelIndex(level)];
    }

    public double[] expPointMultipliers() {
        return Arrays.copyOf(expPointMultipliers, 3);
    }

    public double itemDropExtraChance(int level) {
        return itemDropExtraChances[clampLevelIndex(level)];
    }

    public double[] itemDropExtraChances() {
        return Arrays.copyOf(itemDropExtraChances, 3);
    }

    public int sparklingExtraRolls(int level) {
        return sparklingExtraRolls[clampLevelIndex(level)];
    }

    public int[] sparklingExtraRolls() {
        return Arrays.copyOf(sparklingExtraRolls, 3);
    }

    public int titleExtraRolls(int level) {
        return titleExtraRolls[clampLevelIndex(level)];
    }

    public int[] titleExtraRolls() {
        return Arrays.copyOf(titleExtraRolls, 3);
    }

    public SizeRange humungoRange(int level) {
        return humungoRanges[clampLevelIndex(level)];
    }

    public SizeRange[] humungoRanges() {
        return Arrays.copyOf(humungoRanges, 3);
    }

    public ScaleMapping humungoScaleMapping() {
        return humungoScaleMapping;
    }

    public SizeRange teensyRange(int level) {
        return teensyRanges[clampLevelIndex(level)];
    }

    public SizeRange[] teensyRanges() {
        return Arrays.copyOf(teensyRanges, 3);
    }

    public ScaleMapping teensyScaleMapping() {
        return teensyScaleMapping;
    }

    public double eggHatchSpeedMultiplier(int level) {
        return eggHatchSpeedMultipliers[clampLevelIndex(level)];
    }

    public double[] eggHatchSpeedMultipliers() {
        return Arrays.copyOf(eggHatchSpeedMultipliers, 3);
    }

    public double eggBasketRateMultiplier(int level) {
        return eggBasketRateMultipliers[clampLevelIndex(level)];
    }

    public double[] eggBasketRateMultipliers() {
        return Arrays.copyOf(eggBasketRateMultipliers, 3);
    }

    public int eggPastureRangeBlocks() {
        return eggPastureRangeBlocks;
    }

    public int raidExtraRewards(int level) {
        return raidExtraRewards[clampLevelIndex(level)];
    }

    public int[] raidExtraRewards() {
        return Arrays.copyOf(raidExtraRewards, 3);
    }

    public CalculatorRules calculatorRules() {
        return calculatorRules;
    }

    private static int clampLevelIndex(int level) {
        return Math.max(0, Math.min(2, level - 1));
    }

    private static void validateProbabilities(String name, double[] values) {
        if (values == null || values.length != 3) {
            throw new IllegalArgumentException(name + " must have length 3");
        }
        for (double v : values) {
            if (Double.isNaN(v) || v < 0.0 || v > 1.0) {
                throw new IllegalArgumentException(name + " values must be within [0.0, 1.0], got " + v);
            }
        }
    }

    private static void validatePositiveMultipliers(String name, double[] values) {
        if (values == null || values.length != 3) {
            throw new IllegalArgumentException(name + " must have length 3");
        }
        for (double v : values) {
            if (Double.isNaN(v) || Double.isInfinite(v) || v <= 0.0) {
                throw new IllegalArgumentException(name + " values must be > 0, got " + v);
            }
        }
    }

    private static void validateNonNegativeInts(String name, int[] values) {
        if (values == null || values.length != 3) {
            throw new IllegalArgumentException(name + " must have length 3");
        }
        for (int v : values) {
            if (v < 0) {
                throw new IllegalArgumentException(name + " values must be >= 0, got " + v);
            }
        }
    }

    private static void validateSizeRanges(String name, SizeRange[] ranges) {
        if (ranges == null || ranges.length != 3) {
            throw new IllegalArgumentException(name + " must have length 3");
        }
        for (SizeRange range : ranges) {
            if (range == null) {
                throw new IllegalArgumentException(name + " must not contain null entries");
            }
        }
    }
}
