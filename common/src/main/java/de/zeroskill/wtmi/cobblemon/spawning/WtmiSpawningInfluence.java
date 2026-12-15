package de.zeroskill.wtmi.cobblemon.spawning;

import com.cobblemon.mod.common.api.mark.Mark;
import com.cobblemon.mod.common.api.spawning.detail.PokemonSpawnAction;
import com.cobblemon.mod.common.api.spawning.detail.SpawnAction;
import com.cobblemon.mod.common.api.spawning.detail.SpawnDetail;
import com.cobblemon.mod.common.api.spawning.influence.SpawningInfluence;
import com.cobblemon.mod.common.api.spawning.position.SpawnablePosition;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import de.zeroskill.wtmi.calculator.CalcElementType;
import de.zeroskill.wtmi.calculator.CalcPowerType;
import de.zeroskill.wtmi.data.PowerSettings;
import de.zeroskill.wtmi.data.WtmiDataManager;
import de.zeroskill.wtmi.meal.ActiveMealManager;
import net.minecraft.entity.Entity;
import org.jetbrains.annotations.NotNull;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Player-scoped Cobblemon {@link SpawningInfluence} attached to each player's {@code PlayerSpawner}.
 * Stores ONLY the player's {@link UUID} (never leaks {@code ServerPlayerEntity}).
 * <p>
 * Handles four wild-spawn Meal Powers without any Mixins:
 * <ol>
 *   <li><b>Encounter Power</b>: when {@link WtmiEncounterSelector} enters a forced-type pass,
 *       {@link #affectSpawnable} filters candidates strictly by concrete form types.</li>
 *   <li><b>Sparkling Power (wild-spawn guard)</b>: {@link #affectAction} marks {@link WildSpawnContext}
 *       for this player right before {@code PokemonSpawnAction.createEntity()} runs, and
 *       {@link #affectSpawn} clears it.</li>
 *   <li><b>Humungo &amp; Teensy Power</b>: {@link #affectSpawn} draws a uniform inclusive SV scale
 *       value (skipping Alphas and explicit {@code props.scaleModifier}) and persists it via
 *       {@link Pokemon#setScaleModifier(float)}.</li>
 *   <li><b>Title Power</b>: {@link #affectSpawn} runs {@code +1/+2/+3} extra independent wild mark
 *       rolls via {@link Pokemon#applyPotentialMarks(double)}, snapshotting and restoring
 *       {@code potentialMarks} on misses so Cobblemon's capture-time base roll still executes.</li>
 * </ol>
 */
public final class WtmiSpawningInfluence implements SpawningInfluence {
    private final UUID playerId;
    private volatile CalcElementType enforcedEncounterType;

    public WtmiSpawningInfluence(UUID playerId) {
        this.playerId = playerId;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public void setEnforcedEncounterType(CalcElementType type) {
        this.enforcedEncounterType = type;
    }

    public void clearEnforcedEncounterType() {
        this.enforcedEncounterType = null;
    }

    @Override
    public boolean isExpired() {
        return false;
    }

    @Override
    public boolean affectSpawnable(@NotNull SpawnDetail detail, @NotNull SpawnablePosition spawnablePosition) {
        CalcElementType target = this.enforcedEncounterType;
        if (target == null) {
            return true;
        }
        return WtmiSpawnTypeResolver.matchesType(detail, target);
    }

    @Override
    public void affectAction(@NotNull SpawnAction<?> action) {
        if (action instanceof PokemonSpawnAction) {
            WildSpawnContext.setWildSpawnPlayer(playerId);
        }
    }

    @Override
    public void affectSpawn(@NotNull SpawnAction<?> action, @NotNull Entity entity) {
        try {
            if (!(entity instanceof PokemonEntity pokemonEntity)) {
                return;
            }
            Pokemon pokemon = pokemonEntity.getPokemon();
            PowerSettings settings = WtmiDataManager.getEffectivePowerSettings();

            applySizePowers(action, pokemon, settings);
            applyTitlePower(pokemon, settings);
        } finally {
            WildSpawnContext.clear();
        }
    }

    private void applySizePowers(SpawnAction<?> action, Pokemon pokemon, PowerSettings settings) {
        // Skip Alphas (Cobblemon's fixed-size Titan equivalent) and explicitly fixed-scale spawn details
        if (pokemon.isAlpha()) {
            return;
        }
        if (action instanceof PokemonSpawnAction psa && psa.getProps().getScaleModifier() != null) {
            return;
        }

        int humungoLevel = ActiveMealManager.getPowerLevel(
                playerId,
                CalcPowerType.HUMUNGO_POWER,
                pokemon.getPrimaryType(),
                pokemon.getSecondaryType(),
                settings
        );
        int teensyLevel = ActiveMealManager.getPowerLevel(
                playerId,
                CalcPowerType.TEENSY_POWER,
                pokemon.getPrimaryType(),
                pokemon.getSecondaryType(),
                settings
        );

        if (humungoLevel <= 0 && teensyLevel <= 0) {
            return;
        }

        ThreadLocalRandom rng = ThreadLocalRandom.current();
        SizeAndSparklingMath.SizeRollResult roll = SizeAndSparklingMath.rollSize(
                humungoLevel,
                teensyLevel,
                settings,
                rng::nextInt,
                rng::nextDouble
        );
        if (roll != null) {
            pokemon.setScaleModifier(roll.scaleModifier());
        }
    }

    private void applyTitlePower(Pokemon pokemon, PowerSettings settings) {
        int titleLevel = ActiveMealManager.getPowerLevel(
                playerId,
                CalcPowerType.TITLE_POWER,
                pokemon.getPrimaryType(),
                pokemon.getSecondaryType(),
                settings
        );
        if (titleLevel <= 0) {
            return;
        }

        int extraRolls = settings.titleExtraRolls(titleLevel);
        if (extraRolls <= 0) {
            return;
        }

        Set<Mark> savedPotentials = new LinkedHashSet<>(pokemon.getPotentialMarks());
        if (savedPotentials.isEmpty()) {
            return;
        }

        boolean awarded = false;
        for (int i = 0; i < extraRolls; i++) {
            pokemon.setPotentialMarks(new LinkedHashSet<>(savedPotentials));
            if (pokemon.applyPotentialMarks(1.0)) {
                awarded = true;
                break;
            }
        }

        if (!awarded) {
            // Restore potentialMarks so Cobblemon's native capture-time roll still performs the 1 base roll
            pokemon.setPotentialMarks(new LinkedHashSet<>(savedPotentials));
        }
    }
}
