package de.zeroskill.wtmi.cobblemon.influence;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.api.spawning.detail.PokemonSpawnAction;
import com.cobblemon.mod.common.api.spawning.detail.SpawnAction;
import com.cobblemon.mod.common.api.spawning.spawner.Spawner;
import com.cobblemon.mod.common.api.types.ElementalType;
import com.cobblemon.mod.common.pokemon.Species;
import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.enums.PowerType;
import de.zeroskill.wtmi.statuseffect.SandwichPowerEffect;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import org.jetbrains.annotations.NotNull;

public class SparklingPowerSpawningInfluence extends SpawningInfluences {

    public SparklingPowerSpawningInfluence(ServerPlayerEntity player) {
        super(player);
        Wtmi.getLogger().debug("SparklingPowerSpawningInfluence created for player: {}", player.getName().getString());
    }

    @Override
    public void affectAction(@NotNull SpawnAction<?> spawnAction) {
        if (spawnAction instanceof PokemonSpawnAction pokemonSpawnAction) {
            PokemonProperties pokemonProperties = pokemonSpawnAction.getProps();
            String pokemonSpeciesName = pokemonProperties.getSpecies();
            assert pokemonSpeciesName != null;
            Species species = PokemonSpecies.INSTANCE.getByName(pokemonSpeciesName);
            float shinyRate = Cobblemon.config.getShinyRate(); // Example: 8192.0
            Wtmi.getLogger().debug("Affecting spawn action for Pokémon: {}, Shiny Rate: {}", pokemonSpeciesName, shinyRate);

            if (species != null) {
                ElementalType primaryType = species.getPrimaryType();
                ElementalType secondaryType = species.getSecondaryType();
                Wtmi.getLogger().debug("Pokémon types - Primary: {}, Secondary: {}", primaryType.getName(), secondaryType != null ? secondaryType.getName() : "None");

                // Check if the Pokémon isn't shiny
                for (StatusEffectInstance effectInstance : player.getStatusEffects()) {
                    RegistryEntry<StatusEffect> effectEntry = effectInstance.getEffectType();
                    StatusEffect effect = effectEntry.value();

                    if (effect instanceof SandwichPowerEffect sandwichPowerEffect) {
                        // Check if the effect is Sparkling Power and matches either ElementalType
                        if (sandwichPowerEffect.getPowerType() == PowerType.SPARKLING_POWER &&
                                (sandwichPowerEffect.getElementalType() == primaryType ||
                                        sandwichPowerEffect.getElementalType() == secondaryType)) {

                            Wtmi.getLogger().debug("Found Sparkling Power effect matching Pokémon type: {}", sandwichPowerEffect.getElementalType().getName());

                            // Calculate the number of additional rolls based on the amplifier level
                            int amplifier = effectInstance.getAmplifier();
                            int additionalRolls = switch (amplifier) {
                                case 0 -> Wtmi.configData.sparklingPower.additionalRollsAmplifier0;
                                case 1 -> Wtmi.configData.sparklingPower.additionalRollsAmplifier1;
                                case 2 -> Wtmi.configData.sparklingPower.additionalRollsAmplifier2;
                                default -> Wtmi.configData.sparklingPower.baseAdditionalRolls +
                                        (amplifier - 2) * Wtmi.configData.sparklingPower.extraRollsPerAmplifier;
                            };

                            Wtmi.getLogger().debug("Additional shiny rolls for amplifier {}: {}", amplifier, additionalRolls);

                            // Perform multiple rolls to determine if the Pokémon becomes shiny
                            for (int i = 0; i < additionalRolls; i++) {
                                if (player.getRandom().nextFloat() < (1 / shinyRate)) {
                                    pokemonProperties.setShiny(true); // Set Pokémon as shiny
                                    Wtmi.getLogger().info("Pokémon set to shiny due to Sparkling Power effect.");
                                    break; // Exit the loop once shiny is determined
                                }
                            }

                            break; // Exit the loop once we've applied the effect
                        }
                    }
                }
            }
        } else {
            Wtmi.getLogger().debug("Spawn action is not a PokemonSpawnAction, skipping SparklingPowerSpawningInfluence.");
        }
    }

}