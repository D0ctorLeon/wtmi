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
    }

    @Override
    public float affectWeight(@NotNull SpawnDetail spawnDetail, @NotNull SpawningContext spawningContext, float weight) {
        Spawner spawner = spawningContext.getSpawner();
        if (spawner instanceof PlayerSpawner playerSpawner) {
            if (spawnDetail instanceof PokemonSpawnDetail pokemonSpawnDetail) {
                String speciesName = pokemonSpawnDetail.getPokemon().getSpecies();
                assert speciesName != null;
                Species species = PokemonSpecies.INSTANCE.getByName(speciesName);

                if (species != null) {
                    ElementalType primaryType = species.getPrimaryType();
                    ElementalType secondaryType = species.getSecondaryType();

                    // Iterate over player's status effects to find Encounter Power effect
                    for (StatusEffectInstance effectInstance : player.getStatusEffects()) {
                        RegistryEntry<StatusEffect> effectEntry = effectInstance.getEffectType();
                        StatusEffect effect = effectEntry.value();

                        if (effect instanceof SandwichPowerEffect sandwichPowerEffect) {

                            // Check if the effect is Encounter Power and matches either ElementalType
                            if (sandwichPowerEffect.getPowerType() == PowerType.ENCOUNTER_POWER &&
                                    (sandwichPowerEffect.getElementalType() == primaryType ||
                                            sandwichPowerEffect.getElementalType() == secondaryType)) {


                                // Calculate the new weight based on the amplifier level
                                int amplifier = effectInstance.getAmplifier();
                                float multiplier;

                                if (amplifier >= 0 && amplifier <= 2) {
                                    multiplier = switch (amplifier) {
                                        case 0 -> Wtmi.configData.encounterPower.amplifier0;
                                        case 1 -> Wtmi.configData.encounterPower.amplifier1;
                                        case 2 -> Wtmi.configData.encounterPower.amplifier2;
                                        default ->
                                                Wtmi.configData.encounterPower.defaultMultiplier; // Should not happen, kept for safety
                                    };
                                } else {
                                    // Calculate multiplier for higher levels (amplifier > 2)
                                    multiplier = Wtmi.configData.encounterPower.defaultMultiplier + (amplifier - 2) * Wtmi.configData.encounterPower.increasePerLevel;
                                }


                                // Apply the new spawn weight
                                return weight * multiplier; // Multiplying directly with `weight` instead of using `*=`
                            }
                        }
                    }

                }
            }
        }
        return super.affectWeight(spawnDetail, spawningContext, weight);
    }
}
