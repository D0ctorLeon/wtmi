package de.zeroskill.wtmi;

import de.zeroskill.wtmi.calculator.CalcElementType;
import de.zeroskill.wtmi.cobblemon.spawning.EncounterSelectionLogic;
import de.zeroskill.wtmi.data.PowerSettings;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EncounterSelectionTest {

    private record DummyCandidate(String name, Set<CalcElementType> types, double weight) {
        boolean hasType(CalcElementType type) {
            return types.contains(type);
        }
    }

    private static Function<List<DummyCandidate>, List<DummyCandidate>> weightedPicker(Random rng) {
        return candidates -> {
            double total = candidates.stream().mapToDouble(DummyCandidate::weight).sum();
            if (total <= 0.0) {
                return List.of();
            }
            double roll = rng.nextDouble() * total;
            double acc = 0.0;
            for (DummyCandidate c : candidates) {
                acc += c.weight();
                if (roll < acc) {
                    return List.of(c);
                }
            }
            return List.of(candidates.get(candidates.size() - 1));
        };
    }

    @Test
    void forceChanceMatchesLevelThresholds() {
        PowerSettings settings = PowerSettings.scarletVioletDefault();

        // Lv 1: 50%
        assertTrue(EncounterSelectionLogic.shouldForceEncounter(1, settings, () -> 0.4999));
        assertFalse(EncounterSelectionLogic.shouldForceEncounter(1, settings, () -> 0.5000));

        // Lv 2: 75%
        assertTrue(EncounterSelectionLogic.shouldForceEncounter(2, settings, () -> 0.7499));
        assertFalse(EncounterSelectionLogic.shouldForceEncounter(2, settings, () -> 0.7500));

        // Lv 3: 100% deterministically even at boundary 0.999999
        assertTrue(EncounterSelectionLogic.shouldForceEncounter(3, settings, () -> 0.999999));
        assertTrue(EncounterSelectionLogic.shouldForceEncounter(3, settings, () -> 0.0));
    }

    @Test
    void level3ExcludesAllNonMatchingCandidatesWhenAtLeastOneMatchExists() {
        PowerSettings settings = PowerSettings.scarletVioletDefault();
        // Ultra-rare Fire/Flying dual-type candidate (weight 0.01) vs common Water candidate (weight 1000.0)
        List<DummyCandidate> pool = List.of(
                new DummyCandidate("magikarp", Set.of(CalcElementType.WATER), 1000.0),
                new DummyCandidate("pidgey", Set.of(CalcElementType.NORMAL, CalcElementType.FLYING), 500.0),
                new DummyCandidate("charizard", Set.of(CalcElementType.FIRE, CalcElementType.FLYING), 0.01)
        );

        Random rng = new Random(42L);
        for (int i = 0; i < 2000; i++) {
            List<DummyCandidate> selected = EncounterSelectionLogic.selectWithEncounterPower(
                    pool,
                    c -> c.hasType(CalcElementType.FIRE),
                    3,
                    settings,
                    rng::nextDouble,
                    weightedPicker(rng)
            );
            assertEquals(1, selected.size());
            assertEquals("charizard", selected.get(0).name(),
                    "Lv 3 Encounter Power must NEVER select non-matching candidate when >=1 matching candidate exists");
        }
    }

    @Test
    void relativeWeightsAmongMatchingCandidatesArePreserved() {
        PowerSettings settings = PowerSettings.scarletVioletDefault();
        List<DummyCandidate> pool = List.of(
                new DummyCandidate("magikarp", Set.of(CalcElementType.WATER), 500.0),
                new DummyCandidate("growlithe", Set.of(CalcElementType.FIRE), 10.0),
                new DummyCandidate("vulpix", Set.of(CalcElementType.FIRE), 30.0)
        );

        Random rng = new Random(12345L);
        int growlitheCount = 0;
        int vulpixCount = 0;
        int trials = 10_000;
        for (int i = 0; i < trials; i++) {
            List<DummyCandidate> selected = EncounterSelectionLogic.selectWithEncounterPower(
                    pool,
                    c -> c.hasType(CalcElementType.FIRE),
                    3,
                    settings,
                    rng::nextDouble,
                    weightedPicker(rng)
            );
            assertEquals(1, selected.size());
            String name = selected.get(0).name();
            if ("growlithe".equals(name)) {
                growlitheCount++;
            } else if ("vulpix".equals(name)) {
                vulpixCount++;
            } else {
                throw new AssertionError("Unexpected non-fire selection: " + name);
            }
        }

        double vulpixRatio = (double) vulpixCount / trials;
        assertEquals(0.75, vulpixRatio, 0.025, "Expected 3:1 (75%) ratio for vulpix vs growlithe");
        assertEquals(trials, growlitheCount + vulpixCount);
    }

    @Test
    void zeroMatchFallbackRespectsConfiguredStrategy() {
        PowerSettings normalFallback = PowerSettings.scarletVioletDefault();
        PowerSettings cancelFallback = new PowerSettings(
                normalFallback.defaultDurationTicks(),
                normalFallback.persistAcrossRestart(),
                normalFallback.persistAcrossDeath(),
                normalFallback.replaceActiveMealOnEat(),
                normalFallback.enabledPowers(),
                normalFallback.encounterForceChances(),
                PowerSettings.EncounterFallbackStrategy.CANCEL_SPAWN,
                normalFallback.catchingMultipliers(),
                normalFallback.expPointMultipliers(),
                normalFallback.itemDropExtraChances(),
                normalFallback.sparklingExtraRolls(),
                normalFallback.titleExtraRolls(),
                normalFallback.humungoRanges(),
                normalFallback.humungoScaleMapping(),
                normalFallback.teensyRanges(),
                normalFallback.teensyScaleMapping(),
                normalFallback.eggHatchSpeedMultipliers(),
                normalFallback.raidExtraRewards(),
                normalFallback.calculatorRules()
        );

        List<DummyCandidate> waterOnlyPool = List.of(
                new DummyCandidate("magikarp", Set.of(CalcElementType.WATER), 50.0),
                new DummyCandidate("psyduck", Set.of(CalcElementType.WATER), 50.0)
        );
        Random rng = new Random(7L);

        // NORMAL_SELECTION falls back to full pool (no spawn stall)
        List<DummyCandidate> normalResult = EncounterSelectionLogic.selectWithEncounterPower(
                waterOnlyPool,
                c -> c.hasType(CalcElementType.DRAGON),
                3,
                normalFallback,
                () -> 0.0,
                weightedPicker(rng)
        );
        assertEquals(1, normalResult.size());
        assertTrue(normalResult.get(0).hasType(CalcElementType.WATER));

        // CANCEL_SPAWN returns empty list
        List<DummyCandidate> cancelResult = EncounterSelectionLogic.selectWithEncounterPower(
                waterOnlyPool,
                c -> c.hasType(CalcElementType.DRAGON),
                3,
                cancelFallback,
                () -> 0.0,
                weightedPicker(rng)
        );
        assertTrue(cancelResult.isEmpty());
    }

    @Test
    void blendProbabilitiesMatchesLv1Lv2Lv3AndFallbackRules() {
        PowerSettings settings = PowerSettings.scarletVioletDefault();
        java.util.Map<String, Float> normal = new java.util.LinkedHashMap<>();
        normal.put("magikarp", 60.0f);
        normal.put("pidgey", 20.0f);
        normal.put("growlithe", 15.0f);
        normal.put("vulpix", 5.0f);

        java.util.Map<String, Float> forcedFire = new java.util.LinkedHashMap<>();
        forcedFire.put("growlithe", 75.0f);
        forcedFire.put("vulpix", 25.0f);

        // Lv 3 (p = 1.00): strictly 0% non-matching, 100% matching
        java.util.Map<String, Float> lv3 = EncounterSelectionLogic.blendProbabilities(
                normal,
                forcedFire,
                EncounterSelectionLogic.getForceChance(3, settings),
                PowerSettings.EncounterFallbackStrategy.NORMAL_SELECTION
        );
        assertFalse(lv3.containsKey("magikarp"));
        assertFalse(lv3.containsKey("pidgey"));
        assertEquals(75.0f, lv3.get("growlithe"), 1e-4f);
        assertEquals(25.0f, lv3.get("vulpix"), 1e-4f);
        assertEquals(100.0f, lv3.values().stream().reduce(0f, Float::sum), 1e-4f);

        // Lv 2 (p = 0.75): 75% forced + 25% normal, exact 100% sum
        java.util.Map<String, Float> lv2 = EncounterSelectionLogic.blendProbabilities(
                normal,
                forcedFire,
                EncounterSelectionLogic.getForceChance(2, settings),
                PowerSettings.EncounterFallbackStrategy.NORMAL_SELECTION
        );
        assertEquals(0.25f * 60.0f, lv2.get("magikarp"), 1e-4f);
        assertEquals(0.25f * 20.0f, lv2.get("pidgey"), 1e-4f);
        assertEquals(0.75f * 75.0f + 0.25f * 15.0f, lv2.get("growlithe"), 1e-4f);
        assertEquals(0.75f * 25.0f + 0.25f * 5.0f, lv2.get("vulpix"), 1e-4f);
        assertEquals(100.0f, lv2.values().stream().reduce(0f, Float::sum), 1e-4f);

        // Lv 1 (p = 0.50): 50% forced + 50% normal, exact 100% sum
        java.util.Map<String, Float> lv1 = EncounterSelectionLogic.blendProbabilities(
                normal,
                forcedFire,
                EncounterSelectionLogic.getForceChance(1, settings),
                PowerSettings.EncounterFallbackStrategy.NORMAL_SELECTION
        );
        assertEquals(0.50f * 60.0f, lv1.get("magikarp"), 1e-4f);
        assertEquals(0.50f * 20.0f, lv1.get("pidgey"), 1e-4f);
        assertEquals(0.50f * 75.0f + 0.50f * 15.0f, lv1.get("growlithe"), 1e-4f);
        assertEquals(0.50f * 25.0f + 0.50f * 5.0f, lv1.get("vulpix"), 1e-4f);
        assertEquals(100.0f, lv1.values().stream().reduce(0f, Float::sum), 1e-4f);

        // 0-match fallback: NORMAL_SELECTION returns normal pool
        java.util.Map<String, Float> fallbackNormal = EncounterSelectionLogic.blendProbabilities(
                normal,
                java.util.Collections.emptyMap(),
                1.0,
                PowerSettings.EncounterFallbackStrategy.NORMAL_SELECTION
        );
        assertEquals(normal, fallbackNormal);

        // 0-match fallback: CANCEL_SPAWN returns empty map
        java.util.Map<String, Float> fallbackCancel = EncounterSelectionLogic.blendProbabilities(
                normal,
                java.util.Collections.emptyMap(),
                1.0,
                PowerSettings.EncounterFallbackStrategy.CANCEL_SPAWN
        );
        assertTrue(fallbackCancel.isEmpty());
    }
}
