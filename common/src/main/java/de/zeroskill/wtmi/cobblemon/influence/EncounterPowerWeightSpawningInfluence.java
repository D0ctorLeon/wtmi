package de.zeroskill.wtmi.cobblemon.influence;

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

    public EncounterPowerWeightSpawningInfluence(ServerPlayerEntity player) {
        super(player);
        Wtmi.getLogger().debug("EncounterPowerWeightSpawningInfluence initialized for player: " + player.getName().getString());
    }

    @Override
    public float affectWeight(@NotNull SpawnDetail spawnDetail, @NotNull SpawningContext spawningContext, float weight) {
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