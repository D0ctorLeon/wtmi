package de.zeroskill.wtmi.cobblemon.influence;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.api.spawning.CobblemonWorldSpawnerManager;
import com.cobblemon.mod.common.api.spawning.SpawnBucket;
import com.cobblemon.mod.common.api.spawning.SpawnCause;
import com.cobblemon.mod.common.api.spawning.WorldSlice;
import com.cobblemon.mod.common.api.spawning.context.SpawningContext;
import com.cobblemon.mod.common.api.spawning.detail.PokemonSpawnDetail;
import com.cobblemon.mod.common.api.spawning.detail.SpawnDetail;
import com.cobblemon.mod.common.api.spawning.influence.SpawningInfluence;
import com.cobblemon.mod.common.api.spawning.spawner.PlayerSpawner;
import com.cobblemon.mod.common.api.spawning.spawner.PlayerSpawnerFactory;
import com.cobblemon.mod.common.api.spawning.spawner.SpawningArea;
import com.cobblemon.mod.common.api.types.ElementalType;
import com.cobblemon.mod.common.pokemon.Species;
import de.zeroskill.wtmi.enums.PowerType;
import de.zeroskill.wtmi.statuseffect.SandwichPowerEffect;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.NotNull;


import java.text.DecimalFormat;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static dev.architectury.event.events.common.TickEvent.SERVER_POST;
public class EncounterPowerHandlerAlternative {

    private static final Logger LOGGER = LogManager.getLogger("Wtmi-EncounterPowerAlt");
    private static EncounterPowerHandlerAlternative instance;
    private static final Map<UUID, PlayerEncounterData> playerDataMap = new HashMap<>();
    private static final long CACHE_UPDATE_INTERVAL_MILLIS = TimeUnit.SECONDS.toMillis(2); // Update every 2 seconds


    public EncounterPowerHandlerAlternative() {
        SERVER_POST.register(this::serverTick);
        instance = this;
        registerInfluence();
    }

    public static EncounterPowerHandlerAlternative getInstance() {
        if (instance == null) {
            instance = new EncounterPowerHandlerAlternative();
        }
        return instance;
    }

    private void registerInfluence() {
        PlayerSpawnerFactory.INSTANCE.getInfluenceBuilders().add(player -> new EncounterPowerWeightSpawningInfluence2(player));
        LOGGER.info("Registered Encounter Power SpawningInfluence (Alternative).");
    }

    public void serverTick(MinecraftServer minecraftServer) {
        long currentTime = System.currentTimeMillis();
        for (ServerPlayerEntity player : minecraftServer.getPlayerManager().getPlayerList()) {
            updatePlayerData(player, currentTime);
        }
    }

    private void updatePlayerData(ServerPlayerEntity player, long currentTime) {
        PlayerEncounterData playerData = playerDataMap.get(player.getUuid());

        // Check if we need to update the cached data (either no data, or cache expired).
        if (playerData == null || currentTime - playerData.lastUpdateTime > CACHE_UPDATE_INTERVAL_MILLIS) {
            calculateAndCacheEncounterData(player);
        }
    }
    private void calculateAndCacheEncounterData(ServerPlayerEntity player) {
        ElementalType targetType = null;
        int amplifier = -1;
        float targetPercentage = 0f;

        for (StatusEffectInstance effectInstance : player.getStatusEffects()) {
            StatusEffect effect = effectInstance.getEffectType().value();
            if (effect instanceof SandwichPowerEffect sandwichPowerEffect &&
                    sandwichPowerEffect.getPowerType() == PowerType.ENCOUNTER_POWER) {

                targetType = sandwichPowerEffect.getElementalType();
                amplifier = effectInstance.getAmplifier();
                targetPercentage = calculateTargetPercentage(amplifier);
                break;
            }
        }

        if (targetType == null) {
            playerDataMap.remove(player.getUuid()); // Remove if no active power.
            return;
        }

        // Calculate the total probability of the target type.  This is similar to checkspawns.
        float totalTypeProbability = calculateTotalTypeProbability(player, targetType);

        // Store the data in the cache.
        PlayerEncounterData newData = new PlayerEncounterData(targetType, amplifier, targetPercentage, totalTypeProbability, System.currentTimeMillis());
        playerDataMap.put(player.getUuid(), newData);
        //LOGGER.info("Updated encounter data for {}: type={}, prob={}", player.getName().getString(), targetType, totalTypeProbability);
    }

    private float calculateTargetPercentage(int amplifier) {
        return switch (amplifier) {
            case 0 -> 0.34f;
            case 1 -> 0.66f;
            case 2 -> 0.99f; // Effectively 100%, handled in affectWeight
            default -> 0.99f; // Should not happen, but handle gracefully
        };
    }
    private float calculateTotalTypeProbability(ServerPlayerEntity player, ElementalType targetType) {
        PlayerSpawner playerSpawner = CobblemonWorldSpawnerManager.INSTANCE.getSpawnersForPlayers().get(player.getUuid());
        if (playerSpawner == null) {
            return 0f; // No spawner, no probability.
        }


        var buckets = Cobblemon.INSTANCE.getBestSpawner().getConfig().getBuckets();
        float totalTypeProbability = 0f;

        for (var bucket : buckets) {
            // Calculate a SpawningArea.  Same as in checkspawns, but we use BlockPos.
            WorldSlice slice = playerSpawner.getProspector().prospect(playerSpawner, new SpawningArea(
                    new SpawnCause(playerSpawner,bucket, player),
                    player.getServerWorld(),
                    (int) (player.getX() - Cobblemon.config.getWorldSliceDiameter() / 2.0),
                    (int) (player.getY() - Cobblemon.config.getWorldSliceHeight() / 2.0),
                    (int) (player.getZ() - Cobblemon.config.getWorldSliceDiameter() / 2.0),
                    Cobblemon.config.getWorldSliceDiameter(),
                    Cobblemon.config.getWorldSliceHeight(),
                    Cobblemon.config.getWorldSliceDiameter()
            ));

            // Resolve and get probabilities, *but* without the influence.  We're doing a "raw" calculation.
            var contexts = playerSpawner.getResolver().resolve(playerSpawner, playerSpawner.getContextCalculators(), slice);
            var spawnProbabilities = playerSpawner.getSpawningSelector().getProbabilities(playerSpawner, contexts);

            for (var entry : spawnProbabilities.entrySet()) {
                if (entry.getKey() instanceof PokemonSpawnDetail detail) {
                    Species species = getSpeciesFromDetail(detail);
                    if (species != null && (species.getPrimaryType() == targetType || species.getSecondaryType() == targetType)) {
                        totalTypeProbability += entry.getValue();
                    }
                }
            }
        }
        return totalTypeProbability;
    }

    private static Species getSpeciesFromDetail(PokemonSpawnDetail pDetail) {
        if(pDetail.getPokemon().getSpecies() == null) return null;
        return PokemonSpecies.INSTANCE.getByName(pDetail.getPokemon().getSpecies());
    }




    private static class EncounterPowerWeightSpawningInfluence2 extends SpawningInfluences {
        // The ThreadLocal flag to prevent re-entrancy.
        private static final ThreadLocal<Boolean> isAffectingWeight = ThreadLocal.withInitial(() -> false);

        private final ServerPlayerEntity player;
        public EncounterPowerWeightSpawningInfluence2(ServerPlayerEntity player) {
            super(player);
            this.player = player;
        }

        @Override
        public float affectWeight(@NotNull SpawnDetail spawnDetail, @NotNull SpawningContext spawningContext, float originalWeight) {
            if (!(spawnDetail instanceof PokemonSpawnDetail pokemonDetail)) {
                return originalWeight;
            }

            // Check the re-entrancy flag.
            if (isAffectingWeight.get()) {
                return originalWeight;
            }

            PlayerEncounterData playerData = playerDataMap.get(player.getUuid());
            if (playerData == null) {
                return originalWeight;
            }

            Species species = getSpeciesFromDetail(pokemonDetail);
            if (species == null) {
                return originalWeight;
            }

            boolean matchesType = species.getPrimaryType() == playerData.targetType || species.getSecondaryType() == playerData.targetType;

            isAffectingWeight.set(true);
            try {
                float modifiedWeight = originalWeight; // Initialize with the original weight

                if (playerData.totalTypeProbability == 1.0f) {
                    // If the total probability of the target type is already 100%,
                    // only modify if it doesn't match.
                    if (!matchesType) {
                        modifiedWeight = 0.0001f;
                    }
                    return modifiedWeight;
                }


                if (playerData.amplifier >= 2) {
                    if (!matchesType) {
                        modifiedWeight = 0.0001f;  // Drastically reduce non-matching types at level 2+
                    }
                    //If matching type at level 2, no need to adjust.
                } else { // Amplifier 0 or 1
                    if (matchesType) {
                        // Increase weight for matching types.
                        if (playerData.totalTypeProbability > 0 && playerData.totalTypeProbability < 1) {
                            modifiedWeight = originalWeight * (playerData.targetPercentage / playerData.totalTypeProbability);
                        }
                    } else {
                        // Decrease weight for non-matching types.
                        if (playerData.totalTypeProbability < 1.0f) {
                            modifiedWeight = originalWeight * ((1 - playerData.targetPercentage) / (1 - playerData.totalTypeProbability));
                        }
                    }
                }


                if (Float.isNaN(modifiedWeight) || Float.isInfinite(modifiedWeight)) {
                    LOGGER.error("Calculated weight is NaN or Infinite! originalWeight={}, typeProbability={}, targetPercentage={}, matchesType={}",
                            originalWeight, playerData.totalTypeProbability, playerData.targetPercentage, matchesType);
                    modifiedWeight = originalWeight; // Fallback to original weight on error
                }

                return modifiedWeight;

            } finally {
                isAffectingWeight.set(false);
            }
        }
    }


    private static class PlayerEncounterData {
        final ElementalType targetType;
        final int amplifier;
        final float targetPercentage;
        final float totalTypeProbability; // Cached probability.
        final long lastUpdateTime; // Timestamp of last update.


        PlayerEncounterData(ElementalType targetType, int amplifier, float targetPercentage, float totalTypeProbability, long lastUpdateTime) {
            this.targetType = targetType;
            this.amplifier = amplifier;
            this.targetPercentage = targetPercentage;
            this.totalTypeProbability = totalTypeProbability;
            this.lastUpdateTime = lastUpdateTime;
        }
    }
}
