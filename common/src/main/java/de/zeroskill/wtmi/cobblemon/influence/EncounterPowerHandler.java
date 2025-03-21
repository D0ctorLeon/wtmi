package de.zeroskill.wtmi.cobblemon.influence;

import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.api.spawning.CobblemonWorldSpawnerManager;

import com.cobblemon.mod.common.api.spawning.SpawnBucket;
import com.cobblemon.mod.common.api.spawning.context.SpawningContext;
import com.cobblemon.mod.common.api.spawning.detail.PokemonSpawnDetail;
import com.cobblemon.mod.common.api.spawning.detail.SpawnDetail;
import com.cobblemon.mod.common.api.spawning.detail.SpawnPool;
import com.cobblemon.mod.common.api.spawning.spawner.PlayerSpawner;
import com.cobblemon.mod.common.api.spawning.spawner.PlayerSpawnerFactory;
import com.cobblemon.mod.common.api.types.ElementalType;
import com.cobblemon.mod.common.pokemon.Species;

import de.zeroskill.wtmi.enums.PowerType;
import de.zeroskill.wtmi.statuseffect.SandwichPowerEffect;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static dev.architectury.event.events.common.TickEvent.SERVER_POST;

public class EncounterPowerHandler {
    private static final Logger LOGGER = LogManager.getLogger("Wtmi-EncounterPower");
    private static EncounterPowerHandler instance;
    private final Map<UUID, PlayerEncounterData> playerDataMap = new HashMap<>();

    public EncounterPowerHandler()  {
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
        PlayerSpawnerFactory.INSTANCE.getInfluenceBuilders().add(EncounterPowerInfluence::new);
        LOGGER.info("Registered Encounter Power SpawningInfluence.");
    }


    public void serverTick(MinecraftServer minecraftServer) {
        LOGGER.info("Starting server tick for EncounterPowerHandler.");
        for (ServerPlayerEntity player : minecraftServer.getPlayerManager().getPlayerList()) {
            LOGGER.info("Processing player: {}", player.getName().getString());
            updatePlayerData(player);
        }
        LOGGER.info("Finished server tick for EncounterPowerHandler.");
    }

    private void updatePlayerData(ServerPlayerEntity player) {
        LOGGER.info("Updating player data for: {}", player.getName().getString());
        PlayerEncounterData playerData = calculateEncounterData(player);
        if (playerData != null) {
            LOGGER.info("Adding player data for {}: Type={}, Amplifier={}, Multiplier={}", player.getName().getString(), playerData.targetType.getName(), playerData.amplifier, playerData.multiplier);
            playerDataMap.put(player.getUuid(), playerData);
        } else {
            LOGGER.info("Removing player data for: {}", player.getName().getString());
            // If no encounter power is active, remove the player's data.  This is important!
            playerDataMap.remove(player.getUuid());
        }
        LOGGER.info("Player data map size: {}", playerDataMap.size());
    }

    private PlayerEncounterData calculateEncounterData(ServerPlayerEntity player) {
        LOGGER.info("Calculating encounter data for player: {}", player.getName().getString());
        PlayerSpawner playerSpawner = CobblemonWorldSpawnerManager.INSTANCE.getSpawnersForPlayers().get(player.getUuid());
        if (playerSpawner == null) {
            LOGGER.info("Player {} does not have a spawner.", player.getName().getString());
            return null; // Player doesn't have a spawner (shouldn't happen in normal gameplay).
        }

        SpawnPool spawnPool = playerSpawner.getSpawnPool();
        if (spawnPool.getDetails().isEmpty()) {
            LOGGER.info("Spawn pool for player {} is empty.", player.getName().getString());
            return null; // Nothing to do, no spawns possible
        }

        LOGGER.info("Checking status effects for player: {}", player.getName().getString());
        for (StatusEffectInstance effectInstance : player.getStatusEffects()) {
            StatusEffect effect = effectInstance.getEffectType().value();

            if (effect instanceof SandwichPowerEffect sandwichPowerEffect &&
                    sandwichPowerEffect.getPowerType() == PowerType.ENCOUNTER_POWER) {

                ElementalType targetType = sandwichPowerEffect.getElementalType();
                int amplifier = effectInstance.getAmplifier();
                LOGGER.info("Found Encounter Power effect for player: {}, Type: {}, Amplifier: {}", player.getName().getString(), targetType.getName(), amplifier);

                float targetPercentage = calculateTargetPercentage(amplifier);
                if (targetPercentage == -1f) {
                    LOGGER.info("Invalid amplifier level: {} for player: {}", amplifier, player.getName().getString());
                    continue; // Invalid Amplifier
                }

                LOGGER.info("Calculated target percentage: {} for player: {}", targetPercentage, player.getName().getString());

                // Calculate total weights *before* any modification.
                float totalMatchingWeight = 0f;
                float totalNonMatchingWeight = 0f;

                LOGGER.info("Iterating through spawn details for player: {}", player.getName().getString());
                for (SpawnDetail detail : spawnPool.getDetails()) {
                    if (detail instanceof PokemonSpawnDetail pDetail) {
                        Species species = getSpeciesFromDetail(pDetail);
                        if (species != null) {
                            LOGGER.info("Checking species: {} for player: {}", species.getName(), player.getName().getString());
                            if (species.getSecondaryType() == targetType || species.getPrimaryType() == targetType) {
                                totalMatchingWeight += pDetail.getWeight();
                                LOGGER.info("Species {} matches target type. Adding weight: {}. Total matching weight: {}", species.getName(), pDetail.getWeight(), totalMatchingWeight);
                            } else {
                                totalNonMatchingWeight += pDetail.getWeight();
                                LOGGER.info("Species {} does not match target type. Adding weight: {}. Total non-matching weight: {}", species.getName(), pDetail.getWeight(), totalNonMatchingWeight);
                            }
                        } else {
                            LOGGER.info("Species for detail ID {} not found.", pDetail.getId());
                        }
                    }
                }

                float totalWeight = totalMatchingWeight + totalNonMatchingWeight;
                LOGGER.info("Total weight for player {}: {}, Matching weight: {}, Non-matching weight: {}", player.getName().getString(), totalWeight, totalMatchingWeight, totalNonMatchingWeight);
                if (totalMatchingWeight == 0) {
                    LOGGER.info("No matching types found for player: {} and type: {}. Skipping this effect.", player.getName().getString(), targetType.getName());
                    continue;  // No matching types, skip this effect.
                }
                //calculate the multiplier
                float desiredMatchingTotal = totalWeight * targetPercentage;
                float multiplier = desiredMatchingTotal / totalMatchingWeight;

                LOGGER.info("Calculated multiplier: {} for player: {}", multiplier, player.getName().getString());
                LOGGER.debug("Player: {}, Type: {}, Amplifier: {}, Multiplier: {}", player.getName().getString(), targetType.getName(), amplifier, multiplier);
                return new PlayerEncounterData(targetType, amplifier, multiplier, totalWeight, totalMatchingWeight); // Store all necessary data
            }
        }
        LOGGER.info("No relevant Encounter Power found for player: {}", player.getName().getString());
        return null; // No relevant Encounter Power found.
    }

    private Species getSpeciesFromDetail(PokemonSpawnDetail pDetail) {
        //LOGGER.info("Getting species from detail ID: {}", pDetail.getId());
        assert pDetail.getPokemon().getSpecies() != null;
        Species species = PokemonSpecies.INSTANCE.getByName(pDetail.getPokemon().getSpecies());
        if (species != null) {
            //LOGGER.info("Found species: {} for detail ID: {}", species.getName(), pDetail.getId());
        } else {
            LOGGER.info("Species not found for detail ID: {}", pDetail.getId());
        }
        return species;

    }

    private float calculateTargetPercentage(int amplifier) {
        //LOGGER.info("Calculating target percentage for amplifier: {}", amplifier);
        float percentage = switch (amplifier) {
            case 0 -> 0.33f;
            case 1 -> 0.66f;
            case 2 -> 1f;
            default -> -1f; // Invalid
        };
        LOGGER.info("Calculated target percentage: {} for amplifier: {}", percentage, amplifier);
        return percentage;
    }

    // Inner class to hold pre-calculated data for each player.
    private static class PlayerEncounterData {
        final ElementalType targetType;
        final int amplifier;
        final float multiplier;
        final float totalWeight;
        final float totalMatchingWeight;


        PlayerEncounterData(ElementalType targetType, int amplifier, float multiplier, float totalWeight, float totalMatchingWeight) {
            LOGGER.info("Creating PlayerEncounterData: Type={}, Amplifier={}, Multiplier={}, TotalWeight={}, TotalMatchingWeight={}", targetType.getName(), amplifier, multiplier, totalWeight, totalMatchingWeight);
            this.targetType = targetType;
            this.amplifier = amplifier;
            this.multiplier = multiplier;
            this.totalWeight = totalWeight;
            this.totalMatchingWeight = totalMatchingWeight;
        }
    }

    // The SpawningInfluence class, kept separate for clarity.
    private static class EncounterPowerInfluence extends SpawningInfluences {
        private final EncounterPowerHandler handler;


        public EncounterPowerInfluence(ServerPlayerEntity serverPlayerEntity) {
            super(serverPlayerEntity);
            this.handler = EncounterPowerHandler.getInstance();
            LOGGER.info("Created EncounterPowerInfluence for player: {}", serverPlayerEntity.getName().getString());

        }

        @Override
        public float affectWeight(@NotNull SpawnDetail spawnDetail, @NotNull SpawningContext spawningContext, float weight) {
            LOGGER.info("Affecting weight for spawn detail: {}", spawnDetail.toString());
            if (!(spawnDetail instanceof PokemonSpawnDetail pDetail)) {
                LOGGER.info("Spawn detail is not a PokemonSpawnDetail. Returning 0.");
                return 0f; // Only affect PokemonSpawnDetails
            }

            if (!(spawningContext.getWorld().isClient())) { // Check that it is not the client side to reduce errors
                LOGGER.info("Spawning context is server-side.");
                ServerPlayerEntity player = spawningContext.getWorld().getServer().getPlayerManager().getPlayer(pDetail.getId()); //get the player from the detail and the context

                if (player != null) { //if player is not offline
                    LOGGER.info("Retrieving PlayerEncounterData for player: {}", player.getName().getString());
                    PlayerEncounterData playerData = handler.playerDataMap.get(player.getUuid()); //use the player map to get the data calculated.

                    if (playerData == null) {
                        LOGGER.info("No Encounter Power active for player: {}. Returning 0.", player.getName().getString());
                        return 0f; // No Encounter Power active for this player
                    }

                    Species species = handler.getSpeciesFromDetail(pDetail);

                    if (species == null) {
                        LOGGER.info("Species for spawn detail not found. Returning 0.");
                        return 0f;
                    }

                    boolean matchesType = species.getSecondaryType() == playerData.targetType || species.getPrimaryType() == playerData.targetType;
                    LOGGER.info("Species: {}, Matches target type: {}: {}", species.getName(), playerData.targetType.getName(), matchesType);

                    float newWeight;
                    if (playerData.amplifier >= 2 && !matchesType) {
                        LOGGER.info("Amplifier is >= 2 and species does not match type. Setting weight to 0.");
                        newWeight = 0;
                    } else if (matchesType) {
                        newWeight = weight * playerData.multiplier;
                        LOGGER.info("Species matches type. New weight: {}", newWeight);
                        if (Float.isNaN(newWeight) || Float.isInfinite(newWeight)) {
                            LOGGER.error("Calculated weight is NaN or Infinite! originalWeight={}, multiplier={}, totalWeight={}, totalMatchingWeight={}", weight, playerData.multiplier, playerData.totalWeight, playerData.totalMatchingWeight);
                            newWeight = weight;
                        }
                    } else {
                        LOGGER.info("Keeping original weight: {}", weight);
                        newWeight = weight; //keep same weight if conditions are not met
                    }

                    LOGGER.info("Returning weight difference: {}", newWeight - weight);
                    return newWeight - weight; // IMPORTANT: Return the *difference*
                } else{
                    LOGGER.info("The player is not online");
                }

            }
            LOGGER.info("Spawning context is client-side or player is null. Returning original weight {}.", weight);
            return weight; //if player is null or world is client, do nothing
        }
    }
}