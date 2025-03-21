package de.zeroskill.wtmi.cobblemon.influence;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.api.spawning.CobblemonWorldSpawnerManager;
import com.cobblemon.mod.common.api.spawning.context.SpawningContext;
import com.cobblemon.mod.common.api.spawning.detail.PokemonSpawnDetail;
import com.cobblemon.mod.common.api.spawning.detail.SpawnDetail;
import com.cobblemon.mod.common.api.spawning.detail.SpawnPool;
import com.cobblemon.mod.common.api.spawning.spawner.PlayerSpawner;
import com.cobblemon.mod.common.api.spawning.spawner.Spawner;
import com.cobblemon.mod.common.api.types.ElementalType;
import com.cobblemon.mod.common.config.CobblemonConfig;
import com.cobblemon.mod.common.pokemon.Species;
import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.enums.PowerType;
import de.zeroskill.wtmi.statuseffect.SandwichPowerEffect;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class EncounterPowerWeightSpawningInfluence2 extends SpawningInfluences {

    private final ServerPlayerEntity player;

    public EncounterPowerWeightSpawningInfluence2(ServerPlayerEntity player) {
        super(player);
        this.player = player;
        Wtmi.getLogger().debug("EncounterPowerWeightSpawningInfluence2 initialized for player: " + player.getName().getString());
    }


    @Override
    public float affectWeight(@NotNull SpawnDetail spawnDetail, @NotNull SpawningContext spawningContext, float weight) {
        //if (!Wtmi.configData.experimentalSettings) {
        //    Wtmi.getLogger().debug(Wtmi.configData.experimentalSettings + " is disabled");
        //    return affectWeightOld(spawnDetail, spawningContext, weight); // Use original logic
        //}

        if (!(spawnDetail instanceof PokemonSpawnDetail pokemonSpawnDetail)) {
            Wtmi.getLogger().debug(spawnDetail + " is not a PokemonSpawnDetail");
            return weight; // Only apply to Pokémon spawns
        }

        String speciesName = pokemonSpawnDetail.getPokemon().getSpecies();
        assert speciesName != null;
        Species species = PokemonSpecies.INSTANCE.getByName(speciesName);
        if (species == null) {
            return weight; // Skip if species not found
        }

        ElementalType primaryType = species.getPrimaryType();
        ElementalType secondaryType = species.getSecondaryType();

        for (StatusEffectInstance effectInstance : player.getStatusEffects()) {
            StatusEffect effect = effectInstance.getEffectType().value();

            if (effect instanceof SandwichPowerEffect sandwichPowerEffect &&
                    sandwichPowerEffect.getPowerType() == PowerType.ENCOUNTER_POWER &&
                    (sandwichPowerEffect.getElementalType() == primaryType || sandwichPowerEffect.getElementalType() == secondaryType)) {

                int amplifier = effectInstance.getAmplifier();
                Wtmi.getLogger().debug("Encounter Power amplifier level: {}", amplifier);

                Spawner spawner = spawningContext.getSpawner();
                if (!(spawner instanceof PlayerSpawner playerSpawner)) {
                    return weight; // Should be a PlayerSpawner
                }

                SpawnPool currentSpawnPool = spawner.getSpawnPool();
                //SpawnPool currentSpawnPool = playerSpawner.getSpawns();
                List<SpawnDetail> details = currentSpawnPool.getDetails();

                // Separate matching and non-matching Pokémon and their weights
                float totalMatchingWeight = 0f;
                float totalNonMatchingWeight = 0f;

                for (SpawnDetail detail : details) {
                    if (detail instanceof PokemonSpawnDetail pDetail) {
                        float detailWeight = pDetail.getWeight();
                        assert pDetail.getPokemon().getSpecies() != null;
                        Species species2 = PokemonSpecies.INSTANCE.getByName(pDetail.getPokemon().getSpecies());

                        if (species2 != null && (species2.getPrimaryType() == sandwichPowerEffect.getElementalType()
                                || species2.getSecondaryType() == sandwichPowerEffect.getElementalType())) {
                            totalMatchingWeight += detailWeight;
                        } else {
                            totalNonMatchingWeight += detailWeight;
                        }
                    }
                }

                float totalWeight = totalMatchingWeight + totalNonMatchingWeight;

                if (totalMatchingWeight == 0) {
                    return weight; // Skip adjustment if no matching Pokémon exist in the biome
                }

                float targetPercentage;
                if (amplifier == 0) {
                    targetPercentage = 0.33f; // 33%
                } else if (amplifier == 1) {
                    targetPercentage = 0.66f; // 66%
                } else if (amplifier >= 2) {
                    targetPercentage = 1f; // 100%, set non-matching weights to 0 later
                } else {
                    return weight; // Should not happen
                }

                float newWeight;

                if (amplifier >= 2 && !(species.getPrimaryType() == sandwichPowerEffect.getElementalType() || species.getSecondaryType() == sandwichPowerEffect.getElementalType())) {
                    newWeight = 0; // amplifier 2 or higher sets non-matching types to 0
                } else {
                    float desiredMatchingTotal = totalWeight * targetPercentage;
                    float multiplier = desiredMatchingTotal / totalMatchingWeight;
                    newWeight = weight * multiplier;
                }

                Wtmi.getLogger().info("Original weight: {}, New weight (dynamic): {}", weight, newWeight);
                return newWeight;
            }
        }
        return weight; // No matching Encounter Power effect
    }


    public float affectWeightOld(@NotNull SpawnDetail spawnDetail, @NotNull SpawningContext spawningContext, float weight) {
        assert spawnDetail.getDisplayName() != null;
        Wtmi.getLogger().debug("affectWeight called for spawn detail: {}", spawnDetail.getDisplayName());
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

                                // Calculate the new weight based on the amplifier level
                                int amplifier = effectInstance.getAmplifier();
                                Wtmi.getLogger().debug("Encounter Power amplifier level: {}", amplifier);
                                float multiplier;

                                if (amplifier >= 0 && amplifier <= 2) {
                                    multiplier = switch (amplifier) {
                                        case 0 -> Wtmi.configData.encounterPower.amplifier0;
                                        case 1 -> Wtmi.configData.encounterPower.amplifier1;
                                        case 2 -> Wtmi.configData.encounterPower.amplifier2;
                                        default ->
                                                Wtmi.configData.encounterPower.defaultMultiplier; // Should not happen, kept for safety
                                    };
                                    Wtmi.getLogger().debug("Multiplier from switch case: {}", multiplier);
                                } else {
                                    // Calculate multiplier for higher levels (amplifier > 2)
                                    multiplier = Wtmi.configData.encounterPower.defaultMultiplier + (amplifier - 2) * Wtmi.configData.encounterPower.increasePerLevel;
                                    Wtmi.getLogger().debug("Multiplier for higher levels: {}", multiplier);
                                }


                                // Apply the new spawn weight
                                float newWeight = weight * multiplier;
                                Wtmi.getLogger().info("Original weight: {}, New weight: {}", weight, newWeight);
                                return newWeight; // Multiplying directly with `weight` instead of using `*=`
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

}