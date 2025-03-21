package de.zeroskill.wtmi.cobblemon.influence;

import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.api.spawning.context.SpawningContext;
import com.cobblemon.mod.common.api.spawning.detail.PokemonSpawnDetail;
import com.cobblemon.mod.common.api.spawning.detail.SpawnDetail;
import com.cobblemon.mod.common.api.spawning.detail.SpawnPool;
import com.cobblemon.mod.common.api.spawning.spawner.PlayerSpawner;
import com.cobblemon.mod.common.api.spawning.spawner.Spawner;
import com.cobblemon.mod.common.api.types.ElementalType;
import com.cobblemon.mod.common.pokemon.Species;
import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.enums.PowerType;
import de.zeroskill.wtmi.statuseffect.SandwichPowerEffect;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.server.network.ServerPlayerEntity;
import org.jetbrains.annotations.NotNull;

public class EncounterPowerWeightSpawningInfluence extends SpawningInfluences {

    private static final double TARGET_ENCOUNTER_LOW = 0.34;
    private static final double TARGET_ENCOUNTER_HIGH = 0.66;
    private static final int MAX_AMPLIFIER = 255; // For level 3+ dynamic scaling

    private long lastUpdateTick = -1;
    private SpawnPool originalPool = null;

    public EncounterPowerWeightSpawningInfluence(ServerPlayerEntity player) {
        super(player);
        Wtmi.getLogger().info("EncounterPowerWeightSpawningInfluence initialized - Dynamic Weighting: {}", Wtmi.configData.experimentalSettings);
    }

    @Override
    public float affectWeight(@NotNull SpawnDetail spawnDetail, @NotNull SpawningContext spawningContext, float weight) {
        Spawner spawner = spawningContext.getSpawner();
        if (!(spawner instanceof PlayerSpawner playerSpawner)) {
            return weight;
        }

        ServerPlayerEntity player = (ServerPlayerEntity) playerSpawner.getCauseEntity();
        if (player == null || player.getWorld().isClient()) {
            return weight;
        }

        long currentTick = player.getWorld().getTime();
        if (currentTick == lastUpdateTick) {
            return weight;
        }
        lastUpdateTick = currentTick;

        StatusEffectInstance encounterPowerEffect = getEncounterPowerEffect(player);

        if (encounterPowerEffect == null) {
            restoreOriginalSpawnPool(playerSpawner);
            return weight;
        }

        ElementalType encounterPowerType = ((SandwichPowerEffect) encounterPowerEffect.getEffectType().value()).getElementalType();
        int amplifier = encounterPowerEffect.getAmplifier();

        modifySpawnPool(playerSpawner, encounterPowerType, amplifier);
        return weight;
    }

    private StatusEffectInstance getEncounterPowerEffect(ServerPlayerEntity player) {
        for (StatusEffectInstance effectInstance : player.getStatusEffects()) {
            StatusEffect effect = effectInstance.getEffectType().value();
            if (effect instanceof SandwichPowerEffect sandwichPowerEffect &&
                    sandwichPowerEffect.getPowerType() == PowerType.ENCOUNTER_POWER) {
                return effectInstance; // Return the entire effect instance
            }
        }
        return null;
    }

    private void modifySpawnPool(PlayerSpawner playerSpawner, ElementalType targetType, int amplifier) {
        if (originalPool == null) {
            originalPool = playerSpawner.getSpawnPool().copy("original_" + playerSpawner.getName());
            Wtmi.getLogger().debug("Cached original SpawnPool for spawner: {}", playerSpawner.getName());
        }

        SpawnPool modifiedPool = originalPool.copy("modified_" + playerSpawner.getName());
        float totalOriginalWeight = calculateTotalOriginalWeight(modifiedPool, targetType);

        if (totalOriginalWeight == 0f) {
            Wtmi.getLogger().info("No Pokémon of type {} found. Restoring original pool.", targetType.getName());
            restoreOriginalSpawnPool(playerSpawner);
            return;
        }
        Wtmi.getLogger().debug("Total original weight for {}: {}", targetType.getName(), totalOriginalWeight); // log this

        for (SpawnDetail detail : modifiedPool.getDetails()) {
            if (detail instanceof PokemonSpawnDetail pokemonSpawnDetail) {
                Species species = PokemonSpecies.INSTANCE.getByName(pokemonSpawnDetail.getId());
                if (species == null) {
                    continue;
                }

                if (species.getPrimaryType() == targetType || (species.getSecondaryType() != null && species.getSecondaryType() == targetType)) {
                    float newWeight;

                    if (Wtmi.configData.experimentalSettings) {
                        if (amplifier == 0) {
                            newWeight = totalOriginalWeight * (float) TARGET_ENCOUNTER_LOW;
                        } else if (amplifier == 1) {
                            newWeight = totalOriginalWeight * (float) TARGET_ENCOUNTER_HIGH;
                        } else {
                            newWeight = totalOriginalWeight * MAX_AMPLIFIER;
                        }
                        Wtmi.getLogger().debug("Dynamic - New weight for {}: {}", species.getName(), newWeight); //log
                    } else {
                        // Original Logic
                        float multiplier = getMultiplier(amplifier);
                        newWeight = detail.getWeight() * multiplier;
                        Wtmi.getLogger().debug("Original - New weight for {}: {}", species.getName(), newWeight); //log
                    }
                    pokemonSpawnDetail.setWeight(newWeight); // Set the calculated weight

                }
            }
        }

        modifiedPool.precalculate();
        playerSpawner.setSpawns(modifiedPool);
        Wtmi.getLogger().debug("Applied modified SpawnPool to spawner: {}", playerSpawner.getName());
    }


    private float getMultiplier(int amplifier) {
        if (amplifier >= 0 && amplifier <= 2) {
            return switch (amplifier) {
                case 0 -> Wtmi.configData.encounterPower.amplifier0;
                case 1 -> Wtmi.configData.encounterPower.amplifier1;
                case 2 -> Wtmi.configData.encounterPower.amplifier2;
                default -> Wtmi.configData.encounterPower.defaultMultiplier; // Should not happen
            };
        } else {
            return Wtmi.configData.encounterPower.defaultMultiplier + (amplifier - 2) * Wtmi.configData.encounterPower.increasePerLevel;
        }
    }
    private float calculateTotalOriginalWeight(SpawnPool pool, ElementalType targetType) {
        float totalWeight = 0f;
        for (SpawnDetail detail : pool.getDetails()) {
            if (detail instanceof PokemonSpawnDetail pokemonSpawnDetail) {
                Species species = PokemonSpecies.INSTANCE.getByName(pokemonSpawnDetail.getId());
                if (species == null) {
                    continue;
                }
                if (species.getPrimaryType() == targetType || (species.getSecondaryType() != null && species.getSecondaryType() == targetType)) {
                    totalWeight += detail.getWeight();
                }
            }
        }
        return totalWeight;
    }

    private void restoreOriginalSpawnPool(PlayerSpawner playerSpawner) {
        if (originalPool != null) {
            playerSpawner.setSpawns(originalPool);
            Wtmi.getLogger().debug("Restored original SpawnPool for spawner: {}", playerSpawner.getName());
        }
    }

}