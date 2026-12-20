package de.zeroskill.wtmi.cobblemon.event;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.entity.SpawnEvent;
import com.cobblemon.mod.common.api.spawning.spawner.PlayerSpawner;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.entity.pokemon.PokemonServerDelegate;
import com.cobblemon.mod.common.pokemon.Pokemon;
import de.zeroskill.wtmi.calculator.CalcPowerType;
import de.zeroskill.wtmi.cobblemon.spawning.SizeAndSparklingMath;
import de.zeroskill.wtmi.cobblemon.spawning.WildSpawnContext;
import de.zeroskill.wtmi.data.PowerSettings;
import de.zeroskill.wtmi.data.WtmiDataManager;
import de.zeroskill.wtmi.meal.ActiveMealManager;
import kotlin.Unit;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Handles wild-spawn Sparkling Power and Humungo/Teensy Power on Cobblemon 1.5.2 via
 * {@link CobblemonEvents#POKEMON_ENTITY_SPAWN} (fired BEFORE {@code world.spawnEntity(e)}).
 * <p>
 * <ul>
 *   <li><b>Sparkling Power</b>: Cobblemon 1.5.2 does not have {@code SHINY_CHANCE_CALCULATION};
 *       performs {@code +1/+2/+3} extra independent shiny rolls at {@code Cobblemon.config.shinyRate}
 *       for wild {@link PlayerSpawner} spawns when {@code props.shiny == null} (tracked via
 *       {@link WildSpawnContext}) and {@code !pokemon.getShiny()}.</li>
 *   <li><b>Humungo / Teensy Power</b>: applies SV uniform inclusive 0..255 size distribution via
 *       {@link SizeAndSparklingMath#rollSize} and persists {@link Pokemon#setScaleModifier(float)}
 *       before the entity enters the world (zero client pop-in).</li>
 * </ul>
 */
public final class ShinyPowerEventHandler {
    private static volatile boolean registered = false;

    private ShinyPowerEventHandler() {
    }

    public static void register(Priority priority) {
        if (registered) {
            return;
        }
        registered = true;

        CobblemonEvents.POKEMON_ENTITY_SPAWN.subscribe(priority, event -> {
            onPokemonEntitySpawn(event);
            return Unit.INSTANCE;
        });
    }

    private static void onPokemonEntitySpawn(SpawnEvent<?> event) {
        try {
            if (event.isCanceled()) {
                return;
            }
            if (!(event.getEntity() instanceof PokemonEntity pokemonEntity)) {
                return;
            }
            // Strictly wild PlayerSpawner spawns only (excludes starters, gifts, eggs, commands)
            if (!(event.getCtx().getSpawner() instanceof PlayerSpawner playerSpawner)) {
                return;
            }

            boolean contextMatches = event.getCtx() != null && event.getCtx() == WildSpawnContext.getSpawningContext();
            boolean explicitShinyWasNull = contextMatches && WildSpawnContext.wasExplicitShinyNull();

            UUID playerId = playerSpawner.getUuid();
            Pokemon pokemon = pokemonEntity.getPokemon();
            PowerSettings settings = WtmiDataManager.getEffectivePowerSettings();

            applySparklingPower(playerId, pokemonEntity, pokemon, settings, explicitShinyWasNull);
            applySizePowers(playerId, pokemonEntity, pokemon, settings);
        } finally {
            WildSpawnContext.clear();
        }
    }

    private static void applySparklingPower(
            UUID playerId,
            PokemonEntity pokemonEntity,
            Pokemon pokemon,
            PowerSettings settings,
            boolean explicitShinyWasNull
    ) {
        if (pokemon.getShiny() || !explicitShinyWasNull) {
            return;
        }
        int level = ActiveMealManager.getPowerLevel(
                playerId,
                CalcPowerType.SPARKLING_POWER,
                pokemon.getPrimaryType(),
                pokemon.getSecondaryType(),
                settings
        );
        if (level <= 0) {
            return;
        }

        int extraRolls = settings.sparklingExtraRolls(level);
        float shinyRate = Cobblemon.config.getShinyRate();
        if (extraRolls <= 0 || shinyRate < 1.0F) {
            return;
        }

        float chance = 1.0F / shinyRate;
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        for (int i = 0; i < extraRolls; i++) {
            if (rng.nextFloat() < chance) {
                pokemon.setShiny(true);
                if (pokemonEntity.getDelegate() instanceof PokemonServerDelegate sd) {
                    sd.updateTrackedValues();
                } else {
                    pokemonEntity.getDataTracker().set(PokemonEntity.Companion.getASPECTS(), pokemon.getAspects());
                }
                break;
            }
        }
    }

    private static void applySizePowers(
            UUID playerId,
            PokemonEntity pokemonEntity,
            Pokemon pokemon,
            PowerSettings settings
    ) {
        if (Math.abs(pokemon.getScaleModifier() - 1.0F) > 1.0e-5F) {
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
            pokemonEntity.calculateDimensions();
        }
    }
}