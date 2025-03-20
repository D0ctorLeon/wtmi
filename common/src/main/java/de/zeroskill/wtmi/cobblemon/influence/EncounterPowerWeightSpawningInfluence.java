package de.zeroskill.wtmi.cobblemon.influence;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.api.spawning.context.SpawningContext;
import com.cobblemon.mod.common.api.spawning.detail.PokemonSpawnDetail;
import com.cobblemon.mod.common.api.spawning.detail.SpawnDetail;
import com.cobblemon.mod.common.api.spawning.spawner.PlayerSpawner;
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

public class EncounterPowerWeightSpawningInfluence extends SpawningInfluences {

    // Configurable target encounter percentages.
    private static final double TARGET_ENCOUNTER_LOW = 0.34; // 34%
    private static final double TARGET_ENCOUNTER_HIGH = 0.66; // 66%

    // Boolean flag to toggle between original and dynamic scaling.
    private final boolean useDynamicWeighting;

    public EncounterPowerWeightSpawningInfluence(ServerPlayerEntity player, boolean useDynamicWeighting) {
        super(player);
        this.useDynamicWeighting = useDynamicWeighting;
        Wtmi.getLogger().debug("EncounterPowerWeightSpawningInfluence initialized for player: " + player.getName().getString() + ", useDynamicWeighting: " + useDynamicWeighting);
    }

    @Override
    public float affectWeight(@NotNull SpawnDetail spawnDetail, @NotNull SpawningContext spawningContext, float weight) {
        assert spawnDetail.getDisplayName() != null;
        Wtmi.getLogger().debug("affectWeight called for spawn detail: {}, useDynamicWeighting: {}", spawnDetail.getDisplayName(), useDynamicWeighting);
        Spawner spawner = spawningContext.getSpawner();

        if (spawner instanceof PlayerSpawner playerSpawner) {
            Wtmi.getLogger().debug("Spawner is PlayerSpawner.");
            if (spawnDetail instanceof PokemonSpawnDetail pokemonSpawnDetail) {
                String speciesName = pokemonSpawnDetail.getPokemon().getSpecies();
                assert speciesName != null;
                Species species = PokemonSpecies.INSTANCE.getByName(speciesName);
                Wtmi.getLogger().debug("Pokemon species: {}", speciesName);

                if (species != null) {
                    ElementalType primaryType = species.getPrimaryType();
                    ElementalType secondaryType = species.getSecondaryType();
                    Wtmi.getLogger().debug("Pokemon types - Primary: {}, Secondary: {}", primaryType.getName(), secondaryType != null ? secondaryType.getName() : "None");

                    // Iterate over player's status effects to find Encounter Power effect
                    for (StatusEffectInstance effectInstance : player.getStatusEffects()) {
                        RegistryEntry<StatusEffect> effectEntry = effectInstance.getEffectType();
                        StatusEffect effect = effectEntry.value();
                        Wtmi.getLogger().debug("Checking status effect: {}", effect.getName().getString());

                        if (effect instanceof SandwichPowerEffect sandwichPowerEffect) {
                            Wtmi.getLogger().debug("Status effect is a SandwichPowerEffect.");

                            // Check if the effect is Encounter Power and matches either ElementalType
                            if (sandwichPowerEffect.getPowerType() == PowerType.ENCOUNTER_POWER &&
                                    (sandwichPowerEffect.getElementalType() == primaryType ||
                                            sandwichPowerEffect.getElementalType() == secondaryType)) {

                                Wtmi.getLogger().info("Encounter Power effect found matching Pokemon type.");

                                // Calculate the new weight based on the amplifier level and weighting mode
                                int amplifier = effectInstance.getAmplifier();
                                Wtmi.getLogger().debug("Encounter Power amplifier level: {}, useDynamicWeighting: {}", amplifier, useDynamicWeighting);

                                if (useDynamicWeighting) {
                                    // Dynamic Scaling Logic
                                    float totalOriginalWeight = calculateTotalOriginalWeight(playerSpawner, sandwichPowerEffect.getElementalType());
                                    Wtmi.getLogger().debug("Total original weight for type {}: {}", sandwichPowerEffect.getElementalType().getName(), totalOriginalWeight);

                                    if (totalOriginalWeight == 0f) {
                                        Wtmi.getLogger().info("No Pokémon of the target type found in the biome. Skipping modification.");
                                        return weight; // No Pokémon of this type, so don't modify.
                                    }

                                    float newWeight;
                                    if (amplifier == 0) {
                                        newWeight = totalOriginalWeight * (float) TARGET_ENCOUNTER_LOW;
                                    } else if (amplifier == 1) {
                                        newWeight = totalOriginalWeight * (float) TARGET_ENCOUNTER_HIGH;
                                    } else { // amplifier >= 2
                                        // For level 3 and above, maximize the encounter type.
                                        newWeight = Float.MAX_VALUE;
                                    }
                                    Wtmi.getLogger().info("Dynamic - Original weight: {}, New weight: {}", weight, newWeight);
                                    return newWeight;

                                } else {
                                    // Original Logic (from config)
                                    float multiplier;
                                    if (amplifier >= 0 && amplifier <= 2) {
                                        multiplier = switch (amplifier) {
                                            case 0 -> Wtmi.configData.encounterPower.amplifier0;
                                            case 1 -> Wtmi.configData.encounterPower.amplifier1;
                                            case 2 -> Wtmi.configData.encounterPower.amplifier2;
                                            default ->
                                                    Wtmi.configData.encounterPower.defaultMultiplier; // Should not happen
                                        };
                                        Wtmi.getLogger().debug("Multiplier from switch case: {}", multiplier);
                                    } else {
                                        // Calculate multiplier for higher levels (amplifier > 2)
                                        multiplier = Wtmi.configData.encounterPower.defaultMultiplier + (amplifier - 2) * Wtmi.configData.encounterPower.increasePerLevel;
                                        Wtmi.getLogger().debug("Multiplier for higher levels: {}", multiplier);
                                    }

                                    // Apply the new spawn weight
                                    float newWeight = weight * multiplier;
                                    Wtmi.getLogger().info("Original Logic - Original weight: {}, New weight: {}", weight, newWeight);
                                    return newWeight;
                                }
                            }
                        }
                    }
                    Wtmi.getLogger().debug("No matching Encounter Power found for the Pokemon's type.");

                } else {
                    Wtmi.getLogger().debug("Species not found in PokemonSpecies registry.");
                }
            } else {
                Wtmi.getLogger().debug("Spawn detail is not a PokemonSpawnDetail.");
            }
        } else {
            Wtmi.getLogger().debug("Spawner is not a PlayerSpawner. Using super.affectWeight().");
        }
        return super.affectWeight(spawnDetail, spawningContext, weight);
    }

    /**
     * Calculates the total original weight of all Pokémon of the given type in the current biome.
     * This is necessary for the dynamic scaling to function correctly.
     *
     * @param playerSpawner The PlayerSpawner instance.
     * @param targetType    The ElementalType we're calculating the total weight for.
     * @return The total original weight of all Pokémon of the target type.
     */
    private float calculateTotalOriginalWeight(PlayerSpawner playerSpawner, ElementalType targetType) {
        float totalWeight = 0f;

        for (SpawnDetail detail : playerSpawner.getSpawns().getDetails()) {
            if (detail instanceof PokemonSpawnDetail pokemonSpawnDetail) {
                assert pokemonSpawnDetail.getPokemon().getSpecies() != null;
                Species species = PokemonSpecies.INSTANCE.getByName(pokemonSpawnDetail.getPokemon().getSpecies());

                // Check if the species matches the target type (either primary or secondary)
                assert species != null;
                if (species.getPrimaryType() == targetType || (species.getSecondaryType() != null && species.getSecondaryType() == targetType)) {
                    // Use the original, unmodified weight of the spawn detail.
                    // The 'weight' parameter passed to affectWeight might already be modified,
                    // so we need the *original* weight from the SpawnDetail itself.
                    totalWeight += pokemonSpawnDetail.getWeight(); // Use getWeight()
                    Wtmi.getLogger().debug("Adding weight {} for {} to total weight, species: {}", pokemonSpawnDetail.getWeight(), targetType, species.getName());
                }
            }
        }
        return totalWeight;
    }
}