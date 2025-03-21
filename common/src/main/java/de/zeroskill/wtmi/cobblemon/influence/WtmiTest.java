package de.zeroskill.wtmi.cobblemon.influence;

import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.api.spawning.CobblemonWorldSpawnerManager;
import com.cobblemon.mod.common.api.spawning.detail.PokemonSpawnDetail;
import com.cobblemon.mod.common.api.spawning.detail.SpawnDetail;
import com.cobblemon.mod.common.api.spawning.detail.SpawnPool;
import com.cobblemon.mod.common.api.spawning.spawner.PlayerSpawner;
import com.cobblemon.mod.common.api.types.ElementalType;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.cobblemon.mod.common.pokemon.Species;
import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.enums.PowerType;
import de.zeroskill.wtmi.statuseffect.SandwichPowerEffect;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.*;

import static dev.architectury.event.events.common.TickEvent.*;

public class WtmiTest {
    private static int nextInventoryCheckTick = 0;
    private static final Random random = new Random();
    private static final int CHECK_INTERVAL = 600; // Check every 30 seconds (20 ticks/second * 30)


    public WtmiTest() {
        SERVER_POST.register(this::onServerPostTick);
    }

    public static void applyEncounterPower(ServerPlayerEntity player) {
        PlayerSpawner playerSpawner = CobblemonWorldSpawnerManager.INSTANCE.getSpawnersForPlayers().get(player.getUuid());
        if (playerSpawner == null) {
            return; // Player doesn't have a spawner (shouldn't happen in normal gameplay).
        }

        SpawnPool originalSpawnPool = playerSpawner.getSpawnPool();
        if (originalSpawnPool.getDetails().isEmpty()) {
            return; //Nothing to do, no spawns possible
        }

        SpawnPool modifiedSpawnPool = calculateModifiedSpawnPool(player, originalSpawnPool, playerSpawner);


        // Compare and potentially replace the spawn pool.  Important for performance:  Only replace if different.
        assert modifiedSpawnPool != null;
        if (!spawnPoolsAreEqual(originalSpawnPool, modifiedSpawnPool)) {
            playerSpawner.setSpawnPool(modifiedSpawnPool);
        }

    }


    private static SpawnPool calculateModifiedSpawnPool(ServerPlayerEntity player, SpawnPool originalSpawnPool, PlayerSpawner spawner) {
        SpawnPool modifiedSpawnPool = originalSpawnPool.copy(player.getUuid().toString()); // Use the copy() method!
        boolean skipModification = false;

        for (StatusEffectInstance effectInstance : player.getStatusEffects()) {
            StatusEffect effect = effectInstance.getEffectType().value();

            if (effect instanceof SandwichPowerEffect sandwichPowerEffect &&
                    sandwichPowerEffect.getPowerType() == PowerType.ENCOUNTER_POWER) {

                ElementalType targetType = sandwichPowerEffect.getElementalType();
                int amplifier = effectInstance.getAmplifier();

                // Calculate total weights for matching and non-matching Pokemon *before* modification.
                float totalMatchingWeight = 0f;
                float totalNonMatchingWeight = 0f;

                for (SpawnDetail detail : originalSpawnPool.getDetails()) {
                    if (detail instanceof PokemonSpawnDetail pDetail) {
                        Species species = getSpeciesFromDetail(pDetail);
                        if (species != null) {
                            // Check secondary type first, then primary
                            if (species.getSecondaryType() == targetType || species.getPrimaryType() == targetType) {
                                totalMatchingWeight += pDetail.getWeight();
                            } else {
                                totalNonMatchingWeight += pDetail.getWeight();
                            }
                        }
                    }
                }

                float totalWeight = totalMatchingWeight + totalNonMatchingWeight;
                if (totalMatchingWeight == 0) {
                    continue; // Skip this power if no matching Pokémon exist.
                }

                float targetPercentage = calculateTargetPercentage(amplifier);
                if (targetPercentage == -1) continue; //Invalid Amplifier
                float desiredMatchingTotal = totalWeight * targetPercentage;
                float multiplier = desiredMatchingTotal / totalMatchingWeight;

                // Check if we would remove all spawns. If so, skip the modification.
                if (amplifier >= 2 && totalNonMatchingWeight > 0 && totalMatchingWeight * multiplier >= totalWeight ) {
                    skipModification = true;
                    break;
                }
                // Modify weights in the *copied* spawn pool.  Iterate using index.
                for (int i = 0; i < modifiedSpawnPool.getDetails().size(); i++) {
                    SpawnDetail detail = modifiedSpawnPool.getDetails().get(i);

                    if (detail instanceof PokemonSpawnDetail pDetail) {
                        Species species = getSpeciesFromDetail(pDetail);
                        if (species == null) continue;

                        // Check secondary type first, then primary
                        boolean matchesType = species.getSecondaryType() == targetType || species.getPrimaryType() == targetType;
                        float newWeight;

                        if (amplifier >= 2 && !matchesType) {
                            newWeight = 0; // Set non-matching weight to 0 for amplifier 2+
                        } else if (matchesType) {
                            newWeight = pDetail.getWeight() * multiplier; // Apply the pre-calculated multiplier

                            // Check for NaN or Infinite. Prevent crashes if calculations go wrong
                            if (Float.isNaN(newWeight) || Float.isInfinite(newWeight)) {
                                Wtmi.getLogger().error("Calculated weight is NaN or Infinite! originalWeight={}, multiplier={}, totalWeight={}, totalMatchingWeight={}", pDetail.getWeight(), multiplier, totalWeight, totalMatchingWeight);
                                newWeight = pDetail.getWeight(); // Fallback to original
                            }
                        } else {
                            // Leave non-matching weights as they are, except for the amplifier >= 2 case handled above.
                            newWeight = pDetail.getWeight();
                        }

                        // Use the setter on the *copied* PokemonSpawnDetail. We're already iterating
                        // over the copied pool, so this is safe and correct.
                        detail.setWeight(newWeight);
                    }
                }
            }
        }
        if(skipModification) {
            return null; // Indicate no modification was made
        }
        return modifiedSpawnPool;
    }

    private static Species getSpeciesFromDetail(PokemonSpawnDetail pDetail) {
        Pokemon pokemon = pDetail.getPokemon().create(); //get the pokemon object
        Species species = pokemon.getSpecies();  // Get the species name from the Pokemon
        return PokemonSpecies.INSTANCE.getByName(species.toString());
    }
    private static float calculateTargetPercentage(int amplifier) {
        if (amplifier == 0) {
            return 0.33f; // 33%
        } else if (amplifier == 1) {
            return 0.66f; // 66%
        } else if (amplifier >= 2) {
            return 1f; // 100%
        } else {
            return -1f; // Should not happen, indicate an error
        }
    }

    // Helper method to compare SpawnPools.  Important to avoid unnecessary updates.
    private static boolean spawnPoolsAreEqual(SpawnPool pool1, SpawnPool pool2) {
        if (pool1.getDetails().size() != pool2.getDetails().size()) {
            return false; // Different number of details
        }

        // Compare each detail and its weight
        for (int i = 0; i < pool1.getDetails().size(); i++) {
            SpawnDetail detail1 = pool1.getDetails().get(i);
            SpawnDetail detail2 = pool2.getDetails().get(i);


            if (detail1.getClass() != detail2.getClass()) { //check if they are the same class type
                return false;
            }

            if (detail1 instanceof PokemonSpawnDetail pDetail1 && detail2 instanceof PokemonSpawnDetail pDetail2) { //if they are the same, check if they are PokemonSpawnDetails
                if(!Objects.equals(pDetail1.getPokemon().getSpecies(), pDetail2.getPokemon().getSpecies())) { //compare species to check if they are the same Pokemon
                    return false;
                }
                if (Float.compare(pDetail1.getWeight(), pDetail2.getWeight()) != 0) { //if the Pokemon are the same, compare their weights. Use Float.compare!
                    return false;
                }
            } else { //if they are not PokemonSpawnDetails, just compare weights, since we only modified the spawns of pokemon
                if (Float.compare(detail1.getWeight(), detail2.getWeight()) != 0) {
                    return false;
                }
            }
        }

        return true; // All details and weights are equal
    }



    public void onServerPostTick(MinecraftServer server) {
        // Initialize the next inventory check tick if it hasn't been set
        if (nextInventoryCheckTick == 0) {
            scheduleNextSandwichPowerCheck(server.getTicks());
        }

        // Perform inventory check when the current tick reaches the scheduled tick
        if (server.getTicks() >= nextInventoryCheckTick) {
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                applyEncounterPower(player);
            }

            // Schedule the next inventory check after performing the current one
            scheduleNextSandwichPowerCheck(server.getTicks());
        }

    }
    private static void scheduleNextSandwichPowerCheck(int currentTick) {
        // Calculate a random offset within the interval range
        int offset = random.nextInt(WtmiTest.CHECK_INTERVAL);

        // Schedule the next check at a random tick within the interval range
        nextInventoryCheckTick = currentTick + offset;
    }
}