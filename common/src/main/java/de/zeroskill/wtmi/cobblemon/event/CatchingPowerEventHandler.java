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

public class CatchingPowerEventHandler {

    public static void registerPokemonCatchRateEvent(Priority priority) {
        //Wtmi.getLogger().info("Registering CatchingPowerEventHandler");
        CobblemonEvents.POKEMON_CATCH_RATE.subscribe(
                priority,
                event -> {
                    //Wtmi.getLogger().debug("CatchingPowerEventHandler triggered with priority: {}", priority);
                    onPokemonCatchRateEvent(event);
                    return Unit.INSTANCE;
                }
        );
        //Wtmi.getLogger().info("CatchingPowerEventHandler Registered");
    }

    private static void onPokemonCatchRateEvent(PokemonCatchRateEvent event) {
        // Get the Pokémon entity and its types
        PokemonEntity pokemonEntity = event.getPokemonEntity();
        //Wtmi.getLogger().debug("Caught PokemonCatchRateEvent for Pokémon: {}", pokemonEntity.getDisplayName().getString());
        Pokemon pokemon = pokemonEntity.getPokemon();
        ElementalType primaryType = pokemon.getPrimaryType();
        ElementalType secondaryType = pokemon.getSecondaryType();
        //Wtmi.getLogger().debug("Pokémon types: Primary={}, Secondary={}", primaryType.getName(), secondaryType != null ? secondaryType.getName() : "None");

        // Get the thrower and check if it's a player
        LivingEntity thrower = event.getThrower();
        if (thrower instanceof PlayerEntity player) {
            //Wtmi.getLogger().debug("Thrower is a player: {}", player.getName().getString());

            // Check for Catching Power effect with matching ElementalType
            for (StatusEffectInstance effectInstance : player.getStatusEffects()) {
                //Wtmi.getLogger().debug("Checking player status effect: {}", effectInstance.getEffectType());
                RegistryEntry<StatusEffect> effectEntry = effectInstance.getEffectType();

                StatusEffect effect = effectEntry.value();


                if (effect instanceof SandwichPowerEffect sandwichPowerEffect) {
                    //Wtmi.getLogger().debug("Effect is a SandwichPowerEffect");

                    // Check if the effect is Catching Power and has the same ElementalType
                    if (sandwichPowerEffect.getPowerType() == PowerType.CATCHING_POWER &&
                            (sandwichPowerEffect.getElementalType() == primaryType ||
                                    sandwichPowerEffect.getElementalType() == secondaryType)) {

                        //Wtmi.getLogger().debug("Found matching Catching Power effect for type: {}", sandwichPowerEffect.getElementalType().getName());

                        // Calculate the new catch rate based on the amplifier level
                        float newCatchRate = getNewCatchRate(event, effectInstance);
                        //Wtmi.getLogger().debug("Original catch rate: {}, New catch rate: {}", event.getCatchRate(), newCatchRate);
                        event.setCatchRate(newCatchRate);


                        // Exit the loop since we found a matching effect
                        break;
                    } else {
                        //Wtmi.getLogger().debug("SandwichPowerEffect either not Catching Power or type mismatch. Power: {}, Type: {}", sandwichPowerEffect.getPowerType(), sandwichPowerEffect.getElementalType().getName());
                    }
                }
                else{
                    //Wtmi.getLogger().debug("Is not instance of Sandwichpower");

                }
            }
        } else {
            //Wtmi.getLogger().debug("Thrower is not a player.");
        }
    }

    private static float getNewCatchRate(PokemonCatchRateEvent event, StatusEffectInstance effectInstance) {
        int amplifier = effectInstance.getAmplifier();
        //Wtmi.getLogger().debug("Catching Power amplifier level: {}", amplifier);
        float multiplier;

        ConfigManager.ConfigData configData = Wtmi.configData;
        if (configData == null) {
            //Wtmi.getLogger().error("ConfigData is null!  Defaulting to baseAdditionalCatchRate.");
            multiplier = 1.1f; // Use a default, *safe* value.  Never hardcode potentially breaking values.
        }
        else {

            multiplier = switch (amplifier) {
                case 0 -> configData.catchRatePower.additionalCatchRateAmplifier0; // 10% increase
                case 1 -> configData.catchRatePower.additionalCatchRateAmplifier1; // 25% increase
                case 2 -> configData.catchRatePower.additionalCatchRateAmplifier2; // 50% increase
                default ->
                        configData.catchRatePower.baseAdditionalCatchRate + (amplifier - 2) * configData.catchRatePower.extraCatchRatePerAmplifier;
            };
        }
        //Wtmi.getLogger().debug("Catch rate multiplier: {}", multiplier);

        // Apply the new catch rate
        return event.getCatchRate() * multiplier;
    }
}
