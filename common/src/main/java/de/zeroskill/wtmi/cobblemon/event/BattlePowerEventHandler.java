package de.zeroskill.wtmi.cobblemon.event;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.pokeball.PokemonCatchRateEvent;
import com.cobblemon.mod.common.pokemon.Pokemon;
import de.zeroskill.wtmi.calculator.CalcPowerType;
import de.zeroskill.wtmi.data.PowerSettings;
import de.zeroskill.wtmi.data.WtmiDataManager;
import de.zeroskill.wtmi.meal.ActiveMealManager;
import kotlin.Unit;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * Handles Catching Power via {@link CobblemonEvents#POKEMON_CATCH_RATE}
 * and coordinates installation of {@link WtmiExperienceCalculator} for Exp. Point Power.
 */
public final class BattlePowerEventHandler {
    private static volatile boolean registered = false;

    private BattlePowerEventHandler() {
    }

    public static void register(Priority priority) {
        if (registered) {
            return;
        }
        registered = true;

        CobblemonEvents.POKEMON_CATCH_RATE.subscribe(priority, event -> {
            handleCatchRate(event);
            return Unit.INSTANCE;
        });
    }

    private static void handleCatchRate(PokemonCatchRateEvent event) {
        if (!(event.getThrower() instanceof ServerPlayerEntity player)) {
            return;
        }
        Pokemon pokemon = event.getPokemonEntity().getPokemon();
        if (!pokemon.isWild()) {
            return;
        }

        PowerSettings settings = WtmiDataManager.getEffectivePowerSettings();
        int level = ActiveMealManager.getPowerLevel(
                player.getUuid(),
                CalcPowerType.CATCHING_POWER,
                pokemon.getPrimaryType(),
                pokemon.getSecondaryType(),
                settings
        );
        if (level <= 0) {
            return;
        }

        float multiplier = (float) settings.catchingMultiplier(level);
        event.setCatchRate(event.getCatchRate() * multiplier);
    }
}