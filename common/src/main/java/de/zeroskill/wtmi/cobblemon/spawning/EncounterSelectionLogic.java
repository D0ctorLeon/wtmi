package de.zeroskill.wtmi.cobblemon.spawning;

import de.zeroskill.wtmi.data.PowerSettings;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleSupplier;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Pure, deterministic Encounter Power selection logic decoupled from Cobblemon's runtime classes
 * so unit tests can verify Lv 1/2/3 force chances, strict Lv 3 0% non-matching exclusion,
 * relative weight preservation, probability blending, and 0-match fallback policies.
 */
public final class EncounterSelectionLogic {

    private EncounterSelectionLogic() {
    }

    /**
     * Returns the clamped force chance in {@code [0.0, 1.0]} for the given Encounter Power level.
     * Defaults: Lv 1 = 0.50, Lv 2 = 0.75, Lv 3 = 1.00.
     */
    public static double getForceChance(int level, PowerSettings settings) {
        if (level <= 0 || settings == null) {
            return 0.0;
        }
        double chance = settings.encounterForceChance(level);
        if (Double.isNaN(chance) || chance <= 0.0) {
            return 0.0;
        }
        return Math.min(1.0, chance);
    }

    /**
     * Rolls whether Encounter Power enforces type filtering for the current spawn selection pass.
     * When {@code forceChance >= 1.0} (default Lv. 3), returns {@code true} deterministically.
     * When {@code forceChance <= 0.0}, returns {@code false} deterministically.
     */
    public static boolean shouldForceEncounter(int level, PowerSettings settings, DoubleSupplier randomUnit) {
        double chance = getForceChance(level, settings);
        if (chance >= 1.0) {
            return true;
        }
        if (chance <= 0.0) {
            return false;
        }
        return randomUnit.getAsDouble() < chance;
    }

    /**
     * Blends normal and forced-type spawn probability maps according to the active Encounter Power
     * force chance {@code p} and 0-match fallback strategy, preserving the exact total probability sum.
     * <ul>
     *   <li>If {@code p <= 0}: returns a copy of {@code normal}.</li>
     *   <li>If {@code forced} is empty: returns an empty map for {@link PowerSettings.EncounterFallbackStrategy#CANCEL_SPAWN},
     *       otherwise a copy of {@code normal}.</li>
     *   <li>If {@code p >= 1}: returns a copy of {@code forced} (strictly 0% non-matching).</li>
     *   <li>If {@code 0 < p < 1}: returns {@code p * forced[k] + (1 - p) * normal[k]} for each candidate {@code k}.</li>
     * </ul>
     */
    public static <K> Map<K, Float> blendProbabilities(
            Map<K, Float> normal,
            Map<K, Float> forced,
            double forceChance,
            PowerSettings.EncounterFallbackStrategy fallback
    ) {
        double p = Double.isNaN(forceChance) ? 0.0 : Math.max(0.0, Math.min(1.0, forceChance));
        if (p <= 0.0) {
            return normal != null && !normal.isEmpty() ? new LinkedHashMap<>(normal) : Collections.emptyMap();
        }
        if (forced == null || forced.isEmpty()) {
            if (fallback == PowerSettings.EncounterFallbackStrategy.CANCEL_SPAWN) {
                return Collections.emptyMap();
            }
            return normal != null && !normal.isEmpty() ? new LinkedHashMap<>(normal) : Collections.emptyMap();
        }
        if (p >= 1.0) {
            return new LinkedHashMap<>(forced);
        }

        Map<K, Float> safeNormal = normal != null ? normal : Collections.emptyMap();
        Map<K, Float> blended = new LinkedHashMap<>();
        double oneMinusP = 1.0 - p;

        for (Map.Entry<K, Float> entry : forced.entrySet()) {
            K key = entry.getKey();
            float f = entry.getValue() != null ? entry.getValue() : 0f;
            float n = safeNormal.getOrDefault(key, 0f);
            float value = (float) (p * f + oneMinusP * n);
            if (value > 0f) {
                blended.put(key, value);
            }
        }
        for (Map.Entry<K, Float> entry : safeNormal.entrySet()) {
            K key = entry.getKey();
            if (blended.containsKey(key) || forced.containsKey(key)) {
                continue;
            }
            float n = entry.getValue() != null ? entry.getValue() : 0f;
            float value = (float) (oneMinusP * n);
            if (value > 0f) {
                blended.put(key, value);
            }
        }
        return blended;
    }

    /**
     * Applies Encounter Power selection semantics over a candidate pool while preserving the caller's
     * weighted selector and relative weights among valid candidates.
     *
     * @param allCandidates    all context-valid spawn candidates
     * @param matchesType      predicate testing whether a candidate matches the active Encounter Power type
     * @param level            active Encounter Power level (1..3)
     * @param settings         effective {@link PowerSettings}
     * @param randomUnit       uniform double in {@code [0.0, 1.0)}
     * @param weightedSelector selector operating on a list of candidates while preserving relative weights
     * @return selected candidates
     */
    public static <T> List<T> selectWithEncounterPower(
            List<T> allCandidates,
            Predicate<T> matchesType,
            int level,
            PowerSettings settings,
            DoubleSupplier randomUnit,
            Function<List<T>, List<T>> weightedSelector
    ) {
        if (allCandidates == null || allCandidates.isEmpty()) {
            return Collections.emptyList();
        }
        if (level <= 0 || !shouldForceEncounter(level, settings, randomUnit)) {
            return weightedSelector.apply(allCandidates);
        }

        List<T> matching = new ArrayList<>();
        for (T candidate : allCandidates) {
            if (matchesType.test(candidate)) {
                matching.add(candidate);
            }
        }

        if (!matching.isEmpty()) {
            return weightedSelector.apply(matching);
        }

        if (settings.encounterFallbackStrategy() == PowerSettings.EncounterFallbackStrategy.CANCEL_SPAWN) {
            return Collections.emptyList();
        }
        return weightedSelector.apply(allCandidates);
    }
}
