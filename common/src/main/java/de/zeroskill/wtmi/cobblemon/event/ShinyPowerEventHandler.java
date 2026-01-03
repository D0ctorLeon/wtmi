package de.zeroskill.wtmi.cobblemon.event;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.pokemon.ShinyChanceCalculationEvent;
import com.cobblemon.mod.common.pokemon.Pokemon;
import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.enums.PowerType;
import de.zeroskill.wtmi.util.SandwichPowerUtils;
import kotlin.Unit;

public class ShinyPowerEventHandler {

    public static void register(Priority priority) {
        CobblemonEvents.SHINY_CHANCE_CALCULATION.subscribe(priority, event -> {
            onShinyChanceCalculation(event);
            return Unit.INSTANCE;
        });
        //Wtmi.getLogger().debug("Registered ShinyChanceCalculationEvent");
    }

    private static void onShinyChanceCalculation(ShinyChanceCalculationEvent event) {
        // We add a modification function to the event.
        // This function will be called by Cobblemon when calculating the rate.
        event.addModificationFunction((originalRate, player, pokemon) -> {

            // Safety check
            if (player == null || pokemon == null) return originalRate;

            // Use our utility to get the power level (1, 2, or 3)
            int powerLevel = SandwichPowerUtils.getPowerLevel(
                    player,
                    PowerType.SPARKLING_POWER,
                    pokemon.getPrimaryType(),
                    pokemon.getSecondaryType()
            );

            if (powerLevel > 0) {
                // Sparkling Power Mechanics (Gen 9):
                // Level 1: +1 Roll
                // Level 2: +2 Rolls
                // Level 3: +3 Rolls

                // In Cobblemon, 'originalRate' is the denominator (e.g., 8192).
                // To simulate extra rolls, we divide the denominator by (1 + extraRolls).
                // Example: 1/8192 with 3 extra rolls -> 4/8192 -> 1/2048.
                // Calculation: 8192 / (1 + 3) = 2048.

                float newRate = originalRate / (1.0f + powerLevel);

                //Wtmi.getLogger().debug("Sparkling Power Lv{} applied. Rate changed: {} -> {}", powerLevel, originalRate, newRate);
                return newRate;
            }

            return originalRate;
        });
    }
}