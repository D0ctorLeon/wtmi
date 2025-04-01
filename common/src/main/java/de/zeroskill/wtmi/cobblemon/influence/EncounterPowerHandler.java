package de.zeroskill.wtmi.cobblemon.influence;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.api.spawning.CobblemonSpawnPools;
import com.cobblemon.mod.common.api.spawning.CobblemonWorldSpawnerManager;
import com.cobblemon.mod.common.api.spawning.SpawnCause;
import com.cobblemon.mod.common.api.spawning.WorldSlice;
import com.cobblemon.mod.common.api.spawning.condition.SpawningPrecalculation;
import com.cobblemon.mod.common.api.spawning.context.SpawningContext;
import com.cobblemon.mod.common.api.spawning.detail.PokemonSpawnDetail;
import com.cobblemon.mod.common.api.spawning.detail.SpawnDetail;
import com.cobblemon.mod.common.api.spawning.spawner.PlayerSpawner;
import com.cobblemon.mod.common.api.spawning.spawner.PlayerSpawnerFactory;
import com.cobblemon.mod.common.api.spawning.spawner.SpawningArea;
import com.cobblemon.mod.common.api.types.ElementalType;
import com.cobblemon.mod.common.pokemon.Species;
import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.enums.PowerType;
import de.zeroskill.wtmi.statuseffect.SandwichPowerEffect;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import org.jetbrains.annotations.NotNull;


import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static dev.architectury.event.events.common.TickEvent.SERVER_POST;

public class EncounterPowerHandler {

    private static EncounterPowerHandler instance;
    private static final Map<UUID, PlayerEncounterData> playerDataMap = new HashMap<>();
    private static final long CACHE_UPDATE_INTERVAL_MILLIS = TimeUnit.SECONDS.toMillis(2); // Update every 2 seconds


    public EncounterPowerHandler() {
        SERVER_POST.register(this::serverTick);
        instance = this;
        registerInfluence();
    }

    public static EncounterPowerHandler getInstance() {
        if (instance == null) {
            instance = new EncounterPowerHandler();
        }
        return instance;
    }

    private void registerInfluence() {
        PlayerSpawnerFactory.INSTANCE.getInfluenceBuilders().add(EncounterPowerWeightSpawningInfluenceCommon::new);
        PlayerSpawnerFactory.INSTANCE.getInfluenceBuilders().add(EncounterPowerWeightSpawningInfluenceUncommon::new);
        PlayerSpawnerFactory.INSTANCE.getInfluenceBuilders().add(EncounterPowerWeightSpawningInfluenceRare::new);
        PlayerSpawnerFactory.INSTANCE.getInfluenceBuilders().add(EncounterPowerWeightSpawningInfluenceUltraRare::new);
        Wtmi.getLogger().info("Registered Encounter Power SpawningInfluence");
    }


    public void serverTick(MinecraftServer minecraftServer) {
        long currentTime = System.currentTimeMillis();
        for (ServerPlayerEntity player : minecraftServer.getPlayerManager().getPlayerList()) {
            updatePlayerData(player, currentTime);
        }
    }


    private void updatePlayerData(ServerPlayerEntity player, long currentTime) {
        PlayerEncounterData playerData = playerDataMap.get(player.getUuid());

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
                break; // Important: Break after finding the first relevant effect.
            }
        }

        if (targetType == null) {
            playerDataMap.remove(player.getUuid()); // Remove if no active power.
            return;
        }
        Map<String, Float> bucketProbabilities = calculateTotalTypeProbability(player, targetType);

        PlayerEncounterData newData = new PlayerEncounterData(targetType, amplifier, targetPercentage, bucketProbabilities, System.currentTimeMillis());
        playerDataMap.put(player.getUuid(), newData);

    }

    private float calculateTargetPercentage(int amplifier) {
        return switch (amplifier) {
            case 0 -> 0.34f;
            case 1 -> 0.66f;
            case 2 -> 0.99f; // Effectively 100%, handled in affectWeight
            default -> 0.99f; // Should not happen, but handle gracefully
        };
    }
    private Map<String, Float> calculateTotalTypeProbability(ServerPlayerEntity player, ElementalType targetType) {
        PlayerSpawner playerSpawner = CobblemonWorldSpawnerManager.INSTANCE.getSpawnersForPlayers().get(player.getUuid());
        Map<String, Float> bucketProbabilities = new HashMap<>();

        if (playerSpawner == null) {
            return bucketProbabilities; // Return empty map
        }

        var buckets = Cobblemon.INSTANCE.getBestSpawner().getConfig().getBuckets();

        for (var bucket : buckets) {
            WorldSlice slice = playerSpawner.getProspector().prospect(playerSpawner, new SpawningArea(
                    new SpawnCause(playerSpawner, bucket, player),
                    player.getServerWorld(),
                    (int) (player.getX() - Cobblemon.config.getWorldSliceDiameter() / 2.0),
                    (int) (player.getY() - Cobblemon.config.getWorldSliceHeight() / 2.0),
                    (int) (player.getZ() - Cobblemon.config.getWorldSliceDiameter() / 2.0),
                    Cobblemon.config.getWorldSliceDiameter(),
                    Cobblemon.config.getWorldSliceHeight(),
                    Cobblemon.config.getWorldSliceDiameter()
            ));

            // Calculate total weights for normalization
            float totalWeightAll = 0f;
            float totalWeightMatching = 0f;

            var contexts = playerSpawner.getResolver().resolve(playerSpawner, playerSpawner.getContextCalculators(), slice);
            // Use getSpawnDetails to get the details *without* applying influences.
            var spawnDetails = playerSpawner.getSpawns().getDetails();

            for (SpawnDetail detail : spawnDetails) {
                if (detail instanceof PokemonSpawnDetail pokemonDetail) {
                    Species species = getSpeciesFromDetail(pokemonDetail);
                    if (species != null) {
                        float originalWeight = detail.getWeight();  // Directly use getWeight
                        totalWeightAll += originalWeight;

                        if (species.getPrimaryType() == targetType || species.getSecondaryType() == targetType) {
                            totalWeightMatching += originalWeight;
                        }
                    }
                }
            }
            // Calculate the probability for this bucket.  Handle edge cases.
            float probability = (totalWeightAll > 0) ? totalWeightMatching / totalWeightAll : 0f;
            bucketProbabilities.put(bucket.getName(), probability);

        }

        Wtmi.getLogger().debug("Total probabilities: {}", bucketProbabilities); //Log the result to check the probabilities.
        return bucketProbabilities;
    }


    private static Species getSpeciesFromDetail(PokemonSpawnDetail pDetail) {
        if (pDetail.getPokemon().getSpecies() == null) {
            Wtmi.getLogger().warn("No species found for " + pDetail.getPokemon());
            return null;
        }
        return PokemonSpecies.INSTANCE.getByName(pDetail.getPokemon().getSpecies());
    }


    // ===== Inner Classes for Spawning Influences =====

    private static abstract class BaseEncounterPowerWeightSpawningInfluence extends SpawningInfluences {
        private static final ThreadLocal<Boolean> isAffectingWeight = ThreadLocal.withInitial(() -> false);
        protected final ServerPlayerEntity player;
        private final String targetBucketName; // Store the target bucket name

        public BaseEncounterPowerWeightSpawningInfluence(ServerPlayerEntity player, String targetBucketName) {
            super(player);
            this.player = player;
            this.targetBucketName = targetBucketName; // Initialize the target bucket
        }

        @Override
        public float affectWeight(@NotNull SpawnDetail spawnDetail, @NotNull SpawningContext spawningContext, float originalWeight) {
            if (!(spawnDetail instanceof PokemonSpawnDetail pokemonDetail)) {
                return originalWeight;
            }

            // *** IMMEDIATE BUCKET CHECK ***
            if (!spawnDetail.getBucket().getName().equalsIgnoreCase(this.targetBucketName)) {
                return originalWeight; // Return original weight if the bucket doesn't match
            }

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
            Float totalTypeProbability = playerData.bucketProbabilities.getOrDefault(targetBucketName, 0f);

            isAffectingWeight.set(true);
            try {
                float modifiedWeight;

                if (playerData.amplifier >= 2) {
                    if (matchesType) {
                        modifiedWeight = originalWeight; //Keep it as is.
                    } else {
                        modifiedWeight = 0.0001f; //Near 0 if not the type we are looking for.
                    }
                } else { // amplifier 0 or 1
                    if (matchesType) {
                        if (totalTypeProbability > 0) {
                            modifiedWeight = originalWeight * (playerData.targetPercentage / totalTypeProbability);
                        } else {
                            modifiedWeight = originalWeight; // No change if no type probability
                        }
                    } else {
                        if (totalTypeProbability < 1.0f) {
                            modifiedWeight = originalWeight * ((1 - playerData.targetPercentage) / (1 - totalTypeProbability));
                        } else {
                            modifiedWeight = 0.0001f; //Almost zero if the total probability is already one.
                        }

                    }
                }

                if (Float.isNaN(modifiedWeight) || Float.isInfinite(modifiedWeight)) {
                    Wtmi.getLogger().error("Calculated weight is NaN or Infinite! originalWeight={}, typeProbability={}, targetPercentage={}, matchesType={}, bucket={}",
                            originalWeight, totalTypeProbability, playerData.targetPercentage, matchesType, targetBucketName);
                    modifiedWeight = originalWeight;
                }
                return modifiedWeight;

            } finally {
                isAffectingWeight.set(false);
            }
        }
    }


    private static class EncounterPowerWeightSpawningInfluenceCommon extends BaseEncounterPowerWeightSpawningInfluence {
        public EncounterPowerWeightSpawningInfluenceCommon(ServerPlayerEntity player) {
            super(player, "common");
        }
    }

    private static class EncounterPowerWeightSpawningInfluenceUncommon extends BaseEncounterPowerWeightSpawningInfluence {
        public EncounterPowerWeightSpawningInfluenceUncommon(ServerPlayerEntity player) {
            super(player, "uncommon");
        }
    }

    private static class EncounterPowerWeightSpawningInfluenceRare extends BaseEncounterPowerWeightSpawningInfluence {
        public EncounterPowerWeightSpawningInfluenceRare(ServerPlayerEntity player) {
            super(player, "rare");
        }
    }

    private static class EncounterPowerWeightSpawningInfluenceUltraRare extends BaseEncounterPowerWeightSpawningInfluence {
        public EncounterPowerWeightSpawningInfluenceUltraRare(ServerPlayerEntity player) {
            super(player, "ultra-rare");
        }
    }


    private static class PlayerEncounterData {
        final ElementalType targetType;
        final int amplifier;
        final float targetPercentage;
        final Map<String, Float> bucketProbabilities; // Store per-bucket probabilities
        final long lastUpdateTime;

        PlayerEncounterData(ElementalType targetType, int amplifier, float targetPercentage, Map<String, Float> bucketProbabilities, long lastUpdateTime) {
            this.targetType = targetType;
            this.amplifier = amplifier;
            this.targetPercentage = targetPercentage;
            this.bucketProbabilities = bucketProbabilities;
            this.lastUpdateTime = lastUpdateTime;
        }
    }
}