package de.zeroskill.wtmi.calculator;

import java.util.Arrays;

/**
 * Immutable numeric tables for the Scarlet/Violet sandwich calculator.
 * Loaded from datapacks with the verified SV profile as default.
 */
public final class CalculatorRules {
    public static final CalculatorRules SCARLET_VIOLET_DEFAULT = new CalculatorRules(
            new int[]{-500, 0, 20, 100},
            new int[]{1, 200, 400},
            100,
            10000,
            20000,
            new int[]{13, 13, 19, 25},
            100,
            300,
            500,
            3,
            -20,
            2
    );

    private final int[] deliciousnessTypeBonus; // length 4: 1*, 2*, 3*, 4*
    private final int[] levelThresholds;        // length 3: Lv1, Lv2, Lv3
    private final int flavorComboBonus;
    private final int oneHerbaTitleBonus;
    private final int twoHerbaSparklingBonus;
    private final int[] overfillLimits;         // length 4: 1P, 2P, 3P, 4P
    private final int fourStarMinFlavor;
    private final int repeatSecondTypeThreshold;
    private final int repeatThirdTypeThreshold;
    private final int fillInFirstDivisor;
    private final int fillInFirstOffset;
    private final int fillInSecondDivisor;

    public CalculatorRules(
            int[] deliciousnessTypeBonus,
            int[] levelThresholds,
            int flavorComboBonus,
            int oneHerbaTitleBonus,
            int twoHerbaSparklingBonus,
            int[] overfillLimits,
            int fourStarMinFlavor,
            int repeatSecondTypeThreshold,
            int repeatThirdTypeThreshold,
            int fillInFirstDivisor,
            int fillInFirstOffset,
            int fillInSecondDivisor
    ) {
        if (deliciousnessTypeBonus == null || deliciousnessTypeBonus.length != 4) {
            throw new IllegalArgumentException("deliciousnessTypeBonus must have length 4");
        }
        if (levelThresholds == null || levelThresholds.length != 3) {
            throw new IllegalArgumentException("levelThresholds must have length 3");
        }
        if (!(levelThresholds[0] <= levelThresholds[1] && levelThresholds[1] <= levelThresholds[2])) {
            throw new IllegalArgumentException("levelThresholds must be non-decreasing");
        }
        if (overfillLimits == null || overfillLimits.length != 4) {
            throw new IllegalArgumentException("overfillLimits must have length 4");
        }
        for (int limit : overfillLimits) {
            if (limit <= 0) {
                throw new IllegalArgumentException("overfillLimits entries must be > 0");
            }
        }
        if (fillInFirstDivisor <= 0 || fillInSecondDivisor <= 0) {
            throw new IllegalArgumentException("fillIn divisors must be > 0");
        }
        this.deliciousnessTypeBonus = Arrays.copyOf(deliciousnessTypeBonus, 4);
        this.levelThresholds = Arrays.copyOf(levelThresholds, 3);
        this.flavorComboBonus = flavorComboBonus;
        this.oneHerbaTitleBonus = oneHerbaTitleBonus;
        this.twoHerbaSparklingBonus = twoHerbaSparklingBonus;
        this.overfillLimits = Arrays.copyOf(overfillLimits, 4);
        this.fourStarMinFlavor = fourStarMinFlavor;
        this.repeatSecondTypeThreshold = repeatSecondTypeThreshold;
        this.repeatThirdTypeThreshold = repeatThirdTypeThreshold;
        this.fillInFirstDivisor = fillInFirstDivisor;
        this.fillInFirstOffset = fillInFirstOffset;
        this.fillInSecondDivisor = fillInSecondDivisor;
    }

    public int deliciousnessTypeBonus(int deliciousnessIndex) {
        int idx = Math.max(0, Math.min(3, deliciousnessIndex));
        return deliciousnessTypeBonus[idx];
    }

    public int[] deliciousnessTypeBonusArray() {
        return Arrays.copyOf(deliciousnessTypeBonus, 4);
    }

    public int levelForTypePoints(int typePoints) {
        if (typePoints >= levelThresholds[2]) {
            return 3;
        }
        if (typePoints >= levelThresholds[1]) {
            return 2;
        }
        if (typePoints >= levelThresholds[0]) {
            return 1;
        }
        return 0;
    }

    public int[] levelThresholdsArray() {
        return Arrays.copyOf(levelThresholds, 3);
    }

    public int flavorComboBonus() {
        return flavorComboBonus;
    }

    public int oneHerbaTitleBonus() {
        return oneHerbaTitleBonus;
    }

    public int twoHerbaSparklingBonus() {
        return twoHerbaSparklingBonus;
    }

    public int overfillLimitForPlayers(int players) {
        if (players <= 1) return overfillLimits[0];
        if (players == 2) return overfillLimits[1];
        if (players == 3) return overfillLimits[2];
        return overfillLimits[3];
    }

    public int[] overfillLimitsArray() {
        return Arrays.copyOf(overfillLimits, 4);
    }

    public int fourStarMinFlavor() {
        return fourStarMinFlavor;
    }

    public int repeatSecondTypeThreshold() {
        return repeatSecondTypeThreshold;
    }

    public int repeatThirdTypeThreshold() {
        return repeatThirdTypeThreshold;
    }

    public int fillInFirstDivisor() {
        return fillInFirstDivisor;
    }

    public int fillInFirstOffset() {
        return fillInFirstOffset;
    }

    public int fillInSecondDivisor() {
        return fillInSecondDivisor;
    }
}
