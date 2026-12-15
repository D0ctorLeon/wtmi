package de.zeroskill.wtmi.cobblemon.spawning;

import de.zeroskill.wtmi.data.PowerSettings;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.DoubleSupplier;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Pure, deterministic Encounter Power selection logic decoupled from Cobblemon's runtime classes
 * so unit tests can verify Lv 1/2/3 force chances, strict Lv 3 0% non-matching exclusion,
 * relative weight preservation, and 0-match fallback policies.
 */
public final class EncounterSelectionLogic {

    private EncounterSelectionLogic() {
    }

    /**
     * Rolls whether Encounter Power enforces type filtering for the current spawn selection pass.
     * When {@code forceChance >= 1.0} (default Lv. 3), returns {@code true} deterministically.
     * When {@code forceChance <= 0.0}, returns {@code false} deterministically.
     */
    public static boolean shouldForceEncounter(int level, PowerSettings settings, DoubleSupplier randomUnit) {
        double chance = settings.encounterForceChance(level);
        if (chance >= 1.0) {
            return true;
        }
        if (chance <= 0.0) {
            return false;
        }
        return randomUnit.getAsDouble() < chance;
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
