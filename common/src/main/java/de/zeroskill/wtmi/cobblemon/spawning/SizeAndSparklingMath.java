package de.zeroskill.wtmi.cobblemon.spawning;

import de.zeroskill.wtmi.data.PowerSettings;

import java.util.function.DoubleSupplier;
import java.util.function.IntUnaryOperator;

/**
 * Pure, deterministic mathematical functions for Sparkling Power (exact additive extra-roll formula)
 * and Humungo/Teensy Power (uniform inclusive 0..255 size draw + scale mapping).
 */
public final class SizeAndSparklingMath {

    public record SizeRollResult(int sizeValue0To255, float scaleModifier, boolean isHumungo) {
    }

    private SizeAndSparklingMath() {
    }

    /**
     * Computes the new Cobblemon shiny denominator after adding {@code extraRolls} independent base rolls.
     * <p>
     * In Cobblemon, {@code shinyRate} is the denominator {@code R} with shiny probability {@code p = 1 / R}.
     * Given base denominator {@code R_0} and incoming denominator {@code R_cur} (after earlier modifiers
     * such as Shiny Charm):
     * <pre>
     *   p_0   = min(1, 1 / R_0)
     *   q_cur = max(0, 1 - 1 / R_cur)
     *   p_new = 1 - q_cur * (1 - p_0)^extraRolls
     *   R_new = 1 / p_new
     * </pre>
     * This stacks additively in roll count with other independent-roll modifiers.
     */
    public static float applySparklingExtraRolls(float currentRate, float baseChance, int extraRolls) {
        if (extraRolls <= 0 || currentRate <= 0.0f || baseChance <= 0.0f
                || Float.isNaN(currentRate) || Float.isNaN(baseChance)) {
            return currentRate;
        }
        if (currentRate <= 1.0f) {
            return 1.0f;
        }
        double p0 = Math.min(1.0, 1.0 / (double) baseChance);
        double qCur = Math.max(0.0, 1.0 - (1.0 / (double) currentRate));
        double survival = qCur * Math.pow(1.0 - p0, extraRolls);
        double pNew = 1.0 - survival;
        if (pNew <= 0.0) {
            return currentRate;
        }
        if (pNew >= 1.0) {
            return 1.0f;
        }
        return (float) (1.0 / pNew);
    }

    /**
     * Draws a single uniform integer in the inclusive interval {@code [range.min(), range.max()]}.
     *
     * @param range        inclusive bounds within {@code [0, 255]}
     * @param nextIntBound supplier returning a uniform int in {@code [0, bound)}
     */
    public static int rollUniformInclusive(PowerSettings.SizeRange range, IntUnaryOperator nextIntBound) {
        int span = (range.max() - range.min()) + 1;
        int offset = nextIntBound.applyAsInt(span);
        if (offset < 0 || offset >= span) {
            throw new IllegalArgumentException("nextIntBound returned out-of-range offset " + offset + " for span " + span);
        }
        return range.min() + offset;
    }

    /**
     * Resolves a wild Pokémon's size roll when Humungo and/or Teensy Power is active for its type(s).
     * When both match a dual-type Pokémon simultaneously, chooses 50/50 between the two active intervals.
     *
     * @return {@code null} if neither power is active (level <= 0).
     */
    public static SizeRollResult rollSize(
            int humungoLevel,
            int teensyLevel,
            PowerSettings settings,
            IntUnaryOperator nextIntBound,
            DoubleSupplier nextDoubleUnit
    ) {
        boolean hasHumungo = humungoLevel > 0;
        boolean hasTeensy = teensyLevel > 0;
        if (!hasHumungo && !hasTeensy) {
            return null;
        }

        boolean useHumungo;
        if (hasHumungo && hasTeensy) {
            useHumungo = nextDoubleUnit.getAsDouble() < 0.5;
        } else {
            useHumungo = hasHumungo;
        }

        if (useHumungo) {
            PowerSettings.SizeRange range = settings.humungoRange(humungoLevel);
            int value = rollUniformInclusive(range, nextIntBound);
            float scale = settings.humungoScaleMapping().mapSizeValue(value);
            return new SizeRollResult(value, scale, true);
        } else {
            PowerSettings.SizeRange range = settings.teensyRange(teensyLevel);
            int value = rollUniformInclusive(range, nextIntBound);
            float scale = settings.teensyScaleMapping().mapSizeValue(value);
            return new SizeRollResult(value, scale, false);
        }
    }
}
