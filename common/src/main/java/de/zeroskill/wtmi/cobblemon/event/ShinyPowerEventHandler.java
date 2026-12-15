package de.zeroskill.wtmi.cobblemon.event;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.pokemon.ShinyChanceCalculationEvent;
import de.zeroskill.wtmi.calculator.CalcPowerType;
import de.zeroskill.wtmi.cobblemon.spawning.SizeAndSparklingMath;
import de.zeroskill.wtmi.cobblemon.spawning.WildSpawnContext;
import de.zeroskill.wtmi.data.PowerSettings;
import de.zeroskill.wtmi.data.WtmiDataManager;
import de.zeroskill.wtmi.meal.ActiveMealManager;
import kotlin.Unit;

/**
 * Handles Sparkling Power via {@link CobblemonEvents#SHINY_CHANCE_CALCULATION}
 * guarded by {@link WildSpawnContext} so starters, gifts, eggs, and commands are never affected.
 * Uses the exact additive-roll formula in {@link SizeAndSparklingMath#applySparklingExtraRolls}.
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

        CobblemonEvents.SHINY_CHANCE_CALCULATION.subscribe(priority, event -> {
            onShinyChanceCalculation(event);
            return Unit.INSTANCE;
        });
    }

    private static void onShinyChanceCalculation(ShinyChanceCalculationEvent event) {
        float baseChance = event.getBaseChance();
        event.addModificationFunction((currentRate, player, pokemon) -> {
            if (player == null || pokemon == null) {
                return currentRate;
            }
            // Strictly wild PlayerSpawner spawns only (excludes starters, gifts, eggs, commands)
            if (!WildSpawnContext.isWildSpawnFor(player.getUuid())) {
                return currentRate;
            }

            PowerSettings settings = WtmiDataManager.getEffectivePowerSettings();
            int level = ActiveMealManager.getPowerLevel(
                    player.getUuid(),
                    CalcPowerType.SPARKLING_POWER,
                    pokemon.getPrimaryType(),
                    pokemon.getSecondaryType(),
                    settings
            );
            if (level <= 0) {
                return currentRate;
            }

            int extraRolls = settings.sparklingExtraRolls(level);
            return SizeAndSparklingMath.applySparklingExtraRolls(currentRate, baseChance, extraRolls);
        });
    }
}