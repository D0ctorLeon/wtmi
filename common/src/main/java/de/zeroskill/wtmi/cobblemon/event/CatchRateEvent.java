package de.zeroskill.wtmi.cobblemon.event;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.pokeball.PokemonCatchRateEvent;
import com.cobblemon.mod.common.api.types.ElementalType;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.config.ConfigManager;
import de.zeroskill.wtmi.enums.PowerType;
import de.zeroskill.wtmi.statuseffect.SandwichPowerEffect;
import kotlin.Unit;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.entry.RegistryEntry;

public class CatchRateEvent {

    public static void registerPokemonCatchRateEvent(Priority priority) {
        CobblemonEvents.POKEMON_CATCH_RATE.subscribe(
                priority, // Use the appropriate priority
                event -> {
                    // Assuming `CatchEvent` is parameterized with `PokemonEntity`
                    onPokemonCatchRateEvent(event);
                    return Unit.INSTANCE; // Explicitly return Unit.INSTANCE for Kotlin's Unit type
                }
        );
    }

    private static void onPokemonCatchRateEvent(PokemonCatchRateEvent event) {
        // Get the Pokémon entity and its types
        PokemonEntity pokemonEntity = event.getPokemonEntity();
        Pokemon pokemon = pokemonEntity.getPokemon();
        ElementalType primaryType = pokemon.getPrimaryType();
        ElementalType secondaryType = pokemon.getSecondaryType();

        // Get the thrower and check if it's a player
        LivingEntity thrower = event.getThrower();
        if (thrower instanceof PlayerEntity player) {

            // Check for Catching Power effect with matching ElementalType
            for (StatusEffectInstance effectInstance : player.getStatusEffects()) {
                RegistryEntry<StatusEffect> effectEntry = effectInstance.getEffectType();
                StatusEffect effect = effectEntry.value();

                if (effect instanceof SandwichPowerEffect sandwichPowerEffect) {

                    // Check if the effect is Catching Power and has the same ElementalType
                    if (sandwichPowerEffect.getPowerType() == PowerType.CATCHING_POWER &&
                            (sandwichPowerEffect.getElementalType() == primaryType ||
                                    sandwichPowerEffect.getElementalType() == secondaryType)) {

                        // Calculate the new catch rate based on the amplifier level
                        float newCatchRate = getNewCatchRate(event, effectInstance);
                        event.setCatchRate(newCatchRate);

                        // Exit the loop since we found a matching effect
                        break;
                    }
                }
            }
        }
    }

    private static float getNewCatchRate(PokemonCatchRateEvent event, StatusEffectInstance effectInstance) {
        int amplifier = effectInstance.getAmplifier();
        float multiplier = switch (amplifier) {
            case 0 -> Wtmi.configData.catchRatePower.additionalCatchRateAmplifier0; // 10% increase
            case 1 -> Wtmi.configData.catchRatePower.additionalCatchRateAmplifier1; // 25% increase
            case 2 -> Wtmi.configData.catchRatePower.additionalCatchRateAmplifier2; // 50% increase
            default ->
                    Wtmi.configData.catchRatePower.baseAdditionalCatchRate + (amplifier - 2) * Wtmi.configData.catchRatePower.extraCatchRatePerAmplifier;
        };

        // Apply the new catch rate
        return event.getCatchRate() * multiplier;
    }
}
