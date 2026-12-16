package de.zeroskill.wtmi.cobblemon.spawning;

import com.cobblemon.mod.common.api.spawning.context.SpawningContext;
import com.cobblemon.mod.common.api.spawning.detail.SpawnDetail;
import com.cobblemon.mod.common.api.spawning.selection.SpawningSelector;
import com.cobblemon.mod.common.api.spawning.spawner.Spawner;
import de.zeroskill.wtmi.calculator.CalculatedPower;
import de.zeroskill.wtmi.data.PowerSettings;
import de.zeroskill.wtmi.data.WtmiDataManager;
import de.zeroskill.wtmi.meal.ActiveMeal;
import de.zeroskill.wtmi.meal.ActiveMealManager;
import kotlin.Pair;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Thin delegating {@link SpawningSelector} wrapper installed per {@code PlayerSpawner} (Cobblemon 1.5.2).
 * Preserves any existing third-party selector and all Cobblemon influences.
 * <p>
 * When the player has no active Encounter Power (or fails the Lv 1/2 force roll), this selector
 * delegates directly to {@code delegate.select(...)} with zero behavioral change.
 * When Encounter Power enforces a type (50% / 75% / 100% by default), it scopes
 * {@link WtmiSpawningInfluence#setEnforcedEncounterType} around {@code delegate.select(...)} so
 * non-matching candidates have strictly 0% probability while preserving relative weights and all
 * biome/time/dimension/bucket conditions among valid matching candidates.
 */
public final class WtmiEncounterSelector implements SpawningSelector {
    private final SpawningSelector delegate;
    private final UUID playerId;
    private final WtmiSpawningInfluence influence;

    public WtmiEncounterSelector(SpawningSelector delegate, UUID playerId, WtmiSpawningInfluence influence) {
        this.delegate = delegate;
        this.playerId = playerId;
        this.influence = influence;
    }

    public SpawningSelector getDelegate() {
        return delegate;
    }

    @Override
    public @NotNull Map<SpawnDetail, Float> getTotalWeights(@NotNull Spawner spawner, @NotNull List<? extends SpawningContext> contexts) {
        Optional<ActiveMeal> mealOpt = ActiveMealManager.getActiveMeal(playerId);
        if (mealOpt.isEmpty()) {
            return delegate.getTotalWeights(spawner, contexts);
        }

        PowerSettings settings = WtmiDataManager.getEffectivePowerSettings();
        Optional<CalculatedPower> encounterOpt = mealOpt.get().getEncounterPower(settings);
        if (encounterOpt.isEmpty()) {
            return delegate.getTotalWeights(spawner, contexts);
        }

        CalculatedPower encounter = encounterOpt.get();
        double p = EncounterSelectionLogic.getForceChance(encounter.level(), settings);
        if (p < 1.0) {
            return delegate.getTotalWeights(spawner, contexts);
        }

        Map<SpawnDetail, Float> forced;
        influence.setEnforcedEncounterType(encounter.elementType());
        try {
            forced = delegate.getTotalWeights(spawner, contexts);
        } finally {
            influence.clearEnforcedEncounterType();
        }

        if (!forced.isEmpty()) {
            return forced;
        }
        if (settings.encounterFallbackStrategy() == PowerSettings.EncounterFallbackStrategy.CANCEL_SPAWN) {
            return Collections.emptyMap();
        }
        return delegate.getTotalWeights(spawner, contexts);
    }

    @Override
    public @NotNull Map<SpawnDetail, Float> getProbabilities(@NotNull Spawner spawner, @NotNull List<? extends SpawningContext> contexts) {
        Optional<ActiveMeal> mealOpt = ActiveMealManager.getActiveMeal(playerId);
        if (mealOpt.isEmpty()) {
            return delegate.getProbabilities(spawner, contexts);
        }

        PowerSettings settings = WtmiDataManager.getEffectivePowerSettings();
        Optional<CalculatedPower> encounterOpt = mealOpt.get().getEncounterPower(settings);
        if (encounterOpt.isEmpty()) {
            return delegate.getProbabilities(spawner, contexts);
        }

        CalculatedPower encounter = encounterOpt.get();
        double p = EncounterSelectionLogic.getForceChance(encounter.level(), settings);
        if (p <= 0.0) {
            return delegate.getProbabilities(spawner, contexts);
        }

        Map<SpawnDetail, Float> forced;
        influence.setEnforcedEncounterType(encounter.elementType());
        try {
            forced = delegate.getProbabilities(spawner, contexts);
        } finally {
            influence.clearEnforcedEncounterType();
        }

        if (forced.isEmpty()) {
            if (settings.encounterFallbackStrategy() == PowerSettings.EncounterFallbackStrategy.CANCEL_SPAWN) {
                return Collections.emptyMap();
            }
            return delegate.getProbabilities(spawner, contexts);
        }

        if (p >= 1.0) {
            return forced;
        }

        Map<SpawnDetail, Float> normal = delegate.getProbabilities(spawner, contexts);
        return EncounterSelectionLogic.blendProbabilities(normal, forced, p, settings.encounterFallbackStrategy());
    }

    @Override
    public @Nullable Pair<SpawningContext, SpawnDetail> select(
            @NotNull Spawner spawner,
            @NotNull List<? extends SpawningContext> contexts
    ) {
        Optional<ActiveMeal> mealOpt = ActiveMealManager.getActiveMeal(playerId);
        if (mealOpt.isEmpty()) {
            return delegate.select(spawner, contexts);
        }

        PowerSettings settings = WtmiDataManager.getEffectivePowerSettings();
        Optional<CalculatedPower> encounterOpt = mealOpt.get().getEncounterPower(settings);
        if (encounterOpt.isEmpty()) {
            return delegate.select(spawner, contexts);
        }

        CalculatedPower encounter = encounterOpt.get();
        boolean enforce = EncounterSelectionLogic.shouldForceEncounter(
                encounter.level(),
                settings,
                ThreadLocalRandom.current()::nextDouble
        );
        if (!enforce) {
            return delegate.select(spawner, contexts);
        }

        Pair<SpawningContext, SpawnDetail> forced;
        influence.setEnforcedEncounterType(encounter.elementType());
        try {
            forced = delegate.select(spawner, contexts);
        } finally {
            influence.clearEnforcedEncounterType();
        }

        if (forced != null) {
            return forced;
        }

        if (settings.encounterFallbackStrategy() == PowerSettings.EncounterFallbackStrategy.CANCEL_SPAWN) {
            return null;
        }
        return delegate.select(spawner, contexts);
    }
}
