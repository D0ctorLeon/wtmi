package de.zeroskill.wtmi;

import de.zeroskill.wtmi.cobblemon.spawning.SizeAndSparklingMath;
import de.zeroskill.wtmi.data.PowerSettings;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SizeAndSparklingMathTest {

    @Test
    void humungoInclusiveBoundariesAndUniformCoverage() {
        PowerSettings settings = PowerSettings.scarletVioletDefault();
        int[][] expected = {
                {128, 255}, // Lv 1
                {160, 255}, // Lv 2
                {192, 255}  // Lv 3
        };

        for (int level = 1; level <= 3; level++) {
            int expectedMin = expected[level - 1][0];
            int expectedMax = expected[level - 1][1];
            PowerSettings.SizeRange range = settings.humungoRange(level);
            assertEquals(expectedMin, range.min());
            assertEquals(expectedMax, range.max());

            // Deterministic lower and upper boundary checks
            assertEquals(expectedMin, SizeAndSparklingMath.rollUniformInclusive(range, bound -> 0));
            assertEquals(expectedMax, SizeAndSparklingMath.rollUniformInclusive(range, bound -> bound - 1));

            // Uniform sampling covers every integer in [min, max] and never leaves it
            Random rng = new Random(100L + level);
            Set<Integer> seen = new HashSet<>();
            for (int i = 0; i < 10_000; i++) {
                int val = SizeAndSparklingMath.rollUniformInclusive(range, rng::nextInt);
                assertTrue(val >= expectedMin && val <= expectedMax, "Out of range: " + val);
                seen.add(val);
            }
            assertEquals((expectedMax - expectedMin) + 1, seen.size(), "Every integer in inclusive range must be reachable");
        }
    }

    @Test
    void teensyInclusiveBoundariesAndUniformCoverage() {
        PowerSettings settings = PowerSettings.scarletVioletDefault();
        int[][] expected = {
                {0, 127}, // Lv 1
                {0, 95},  // Lv 2
                {0, 63}   // Lv 3 (SV Patch 1.2+ verified: 0..63, 64 values)
        };

        for (int level = 1; level <= 3; level++) {
            int expectedMin = expected[level - 1][0];
            int expectedMax = expected[level - 1][1];
            PowerSettings.SizeRange range = settings.teensyRange(level);
            assertEquals(expectedMin, range.min());
            assertEquals(expectedMax, range.max());

            assertEquals(expectedMin, SizeAndSparklingMath.rollUniformInclusive(range, bound -> 0));
            assertEquals(expectedMax, SizeAndSparklingMath.rollUniformInclusive(range, bound -> bound - 1));

            Random rng = new Random(200L + level);
            Set<Integer> seen = new HashSet<>();
            for (int i = 0; i < 10_000; i++) {
                int val = SizeAndSparklingMath.rollUniformInclusive(range, rng::nextInt);
                assertTrue(val >= expectedMin && val <= expectedMax, "Out of range: " + val);
                seen.add(val);
            }
            assertEquals((expectedMax - expectedMin) + 1, seen.size());
        }
    }

    @Test
    void dualTypeHumungoAndTeensyConflictUsesFiftyFiftyChoice() {
        PowerSettings settings = PowerSettings.scarletVioletDefault();
        assertNull(SizeAndSparklingMath.rollSize(0, 0, settings, bound -> 0, () -> 0.5));

        SizeAndSparklingMath.SizeRollResult humungoBranch =
                SizeAndSparklingMath.rollSize(3, 3, settings, bound -> 0, () -> 0.25);
        assertNotNull(humungoBranch);
        assertTrue(humungoBranch.isHumungo());
        assertEquals(192, humungoBranch.sizeValue0To255());

        SizeAndSparklingMath.SizeRollResult teensyBranch =
                SizeAndSparklingMath.rollSize(3, 3, settings, bound -> 0, () -> 0.75);
        assertNotNull(teensyBranch);
        assertFalse(teensyBranch.isHumungo());
        assertEquals(0, teensyBranch.sizeValue0To255());
    }

    @Test
    void sparklingPowerExactAdditiveRollProbabilityMath() {
        float base = 4096.0f;

        // Lv 1 (+1 roll -> 2 total rolls): p = 1 - (1 - 1/4096)^2
        float lv1Rate = SizeAndSparklingMath.applySparklingExtraRolls(base, base, 1);
        double expectedLv1 = 1.0 / (1.0 - Math.pow(1.0 - 1.0 / 4096.0, 2));
        assertEquals(expectedLv1, lv1Rate, 0.05);

        // Lv 3 (+3 rolls -> 4 total rolls): p = 1 - (1 - 1/4096)^4 ≈ 1 / 1024.375
        float lv3Rate = SizeAndSparklingMath.applySparklingExtraRolls(base, base, 3);
        double expectedLv3 = 1.0 / (1.0 - Math.pow(1.0 - 1.0 / 4096.0, 4));
        assertEquals(expectedLv3, lv3Rate, 0.05);

        // Additive stacking with Shiny Charm (+2 rolls -> 3 rolls incoming) + Sparkling Lv 3 (+3 rolls) == 6 total rolls
        float shinyCharmRate = (float) (1.0 / (1.0 - Math.pow(1.0 - 1.0 / 4096.0, 3)));
        float stackedRate = SizeAndSparklingMath.applySparklingExtraRolls(shinyCharmRate, base, 3);
        double expectedSixRolls = 1.0 / (1.0 - Math.pow(1.0 - 1.0 / 4096.0, 6));
        assertEquals(expectedSixRolls, stackedRate, 0.05);

        // Edge cases: disabled shiny (<= 0), guaranteed shiny (<= 1), zero extra rolls
        assertEquals(0.0f, SizeAndSparklingMath.applySparklingExtraRolls(0.0f, base, 3));
        assertEquals(-1.0f, SizeAndSparklingMath.applySparklingExtraRolls(-1.0f, base, 3));
        assertEquals(1.0f, SizeAndSparklingMath.applySparklingExtraRolls(1.0f, base, 3));
        assertEquals(base, SizeAndSparklingMath.applySparklingExtraRolls(base, base, 0));
    }
}
