package de.zeroskill.wtmi.cobblemon.event;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.entity.SpawnEvent;
import com.cobblemon.mod.common.api.spawning.spawner.PlayerSpawner;
import com.cobblemon.mod.common.api.spawning.spawner.Spawner;
import com.cobblemon.mod.common.api.types.ElementalType;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.cobblemon.mod.common.util.PlayerExtensionsKt;
import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.enums.PowerType;
import de.zeroskill.wtmi.statuseffect.SandwichPowerEffect;
import kotlin.Unit;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.Objects;
import java.util.Random;

public class PokemonSpawnEventHandler {

    // Define the minimum and maximum scale modifiers (80% and 120% of normal size)
    private static float MIN_SCALE; // Now loaded from Wtmi.configData
    private static float MAX_SCALE; // Now loaded from Wtmi.configData
    // Define the minimum and maximum integer scale values (0 and 255)
    private static final int MIN_SCALE_INT = 0;
    private static final int MAX_SCALE_INT = 255;



    // Register the Pokemon spawn event listener
    public static void registerPokemonSpawnEvent(Priority priority) {
        //Wtmi.getLogger().info("Registering PokemonSpawnEvent with priority: {}", priority); //INFO - Major step in initialization
        CobblemonEvents.POKEMON_ENTITY_SPAWN.subscribe(
                priority,
                event -> {
                    onPokemonSpawn(event); // Call the onPokemonSpawn method when a Pokemon spawns
                    return Unit.INSTANCE; // Return a Unit instance (Kotlin equivalent of void)
                }
        );
        MAX_SCALE = Wtmi.configData.pokemonSizesMAX_SCALE;
        MIN_SCALE  = Wtmi.configData.pokemonSizesMIN_SCALE;
        //Wtmi.getLogger().debug("Applied {} MAX_SCALE SETTING |  Result : {}", Wtmi.configData.pokemonSizesMAX_SCALE, MAX_SCALE); //INFO
        //Wtmi.getLogger().debug("Applied {} MIN_SCALE SETTING |  Result : {}", Wtmi.configData.pokemonSizesMIN_SCALE, MIN_SCALE);
        printSizePercentages();
    }

    // Method called when a Pokemon spawns
    public static void onPokemonSpawn(SpawnEvent<PokemonEntity> event) {
        if (!Wtmi.configData.enableDynamicPokemonSizes) {
            //Wtmi.getLogger().debug("Dynamic Pokemon sizes are disabled.  No size modification will occur.");
            return; // Exit if dynamic sizes are disabled
        }

        //Wtmi.getLogger().debug("PokemonSpawnEvent triggered for: {}", Objects.requireNonNull(event.getEntity().getDisplayName()).getString()); //DEBUG - Log that the event fired.  Includes name for easy debugging.

        PokemonEntity pokemonEntity = event.getEntity(); // Get the Pokemon entity
        Pokemon pokemon = pokemonEntity.getPokemon(); // Get the Pokemon data

        ElementalType primaryType = pokemon.getPrimaryType(); // Get the Pokemon's primary type
        ElementalType secondaryType = pokemon.getSecondaryType(); // Get the Pokemon's secondary type
        int scale = floatToScale(pokemon.getScaleModifier()); // Get existing scale, default to 1.0f if none, then convert to int.

        //Wtmi.getLogger().debug("Initial Pokemon scale (int): {}", scale); //DEBUG - Show the initial scale.

        Spawner spawner = event.getSpawnablePosition().getSpawner() ; // Get the spawner that caused the Pokemon to spawn
        // Check if the spawner is a PlayerSpawner (meaning the Pokemon spawned near a player)
        boolean effectApplied = false;
        if (spawner instanceof PlayerSpawner playerSpawner) {
            //Wtmi.getLogger().debug("Pokemon spawned by PlayerSpawner"); //DEBUG - Note that a PlayerSpawner was used.
            ServerPlayerEntity serverPlayerEntity = PlayerExtensionsKt.getPlayer(playerSpawner.getUuid()); // Get the player entity

            // Iterate through the player's status effects
            assert serverPlayerEntity != null;
            for (StatusEffectInstance effectInstance : serverPlayerEntity.getStatusEffects()) {
                RegistryEntry<StatusEffect> effectEntry = effectInstance.getEffectType(); // Get the status effect type
                StatusEffect effect = effectEntry.value(); // Get the actual status effect

                // Check if the effect is a SandwichPowerEffect
                if (effect instanceof SandwichPowerEffect sandwichPowerEffect) {
                    PowerType powerType = sandwichPowerEffect.getPowerType(); // Get the type of power (Teensy or Humungo)
                    ElementalType effectType = sandwichPowerEffect.getElementalType(); // Get the elemental type the power affects
                    int amplifier = effectInstance.getAmplifier(); // Get the power level (0, 1, or 2)

                    //Wtmi.getLogger().debug("Player has SandwichPowerEffect: {}, PowerType: {}, ElementalType: {}, Amplifier: {}", effect.getName().getString(), powerType, effectType, amplifier); //DEBUG - Log detailed sandwich power information


                    // Check if the power's type matches the Pokemon's type
                    if (effectType == primaryType || effectType == secondaryType) {
                        // Apply Teensy or Humungo Power based on the power type
                        if (powerType == PowerType.TEENSY_POWER) {
                            scale = getTeensyScale(amplifier); // Get the scale based on Teensy Power
                            //Wtmi.getLogger().debug("Applying Teensy Power. New scale (int): {}", scale); //DEBUG - Scale after Teensy.
                            effectApplied = true; // Set the flag to true
                        } else if (powerType == PowerType.HUMUNGO_POWER) {
                            scale = getHumungoScale(amplifier); // Get the scale based on Humungo Power
                            //Wtmi.getLogger().debug("Applying Humungo Power. New scale (int): {}", scale); //DEBUG - Scale after Humungo.
                            effectApplied = true; // Set the flag to true
                        }
                        // If an effect was applied, update the Pokemon's scale and break the loop
                        if (effectApplied) {
                            pokemon.setScaleModifier(scaleToFloat(scale)); // Set the scale modifier (converted to float)
                            pokemon.updateAspects();  //needed to update
                            pokemon.updateForm(); //needed to update
                            //Wtmi.getLogger().debug("Pokemon scale updated and form refreshed."); //DEBUG - Confirm update.
                            break; // Exit the loop since we've applied the effect
                        }
                    }
                }
            }
        }
        // If no sandwich power effect was applied, use the default scale distribution
        if (spawner instanceof PlayerSpawner && !effectApplied) {
            //Wtmi.getLogger().debug("No SandwichPowerEffect applied, calculating default scale."); //DEBUG - Note that default is being used.
            scale = getDefaultScale(); // Recalculate only if spawned by player and no sandwich effect.
            //Wtmi.getLogger().debug("Default scale calculated (int): {}", scale); //DEBUG - Show calculated default scale.
            pokemon.setScaleModifier(scaleToFloat(scale)); // Set the scale modifier (converted to float)
        }
        //If it's not a player spawner, the scale is already set to the default value at the beginning.

    }

    // Calculate the default scale based on the specified probabilities
    private static int getDefaultScale() {
        float randomValue = new Random().nextFloat() * 100; // Generate a random number between 0 and 100
        //Wtmi.getLogger().debug("Generated random value for default scale: {}", randomValue); //DEBUG - Log the random value

        // Use values from the Wtmi.configData
        float xxxsMax = Wtmi.configData.defaultScale.XXXS;
        float xxsMax = xxxsMax + Wtmi.configData.defaultScale.XXS;
        float xsMax = xxsMax + Wtmi.configData.defaultScale.XS;
        float sMax = xsMax + Wtmi.configData.defaultScale.S;
        float mMax = sMax + Wtmi.configData.defaultScale.M;
        float lMax = mMax + Wtmi.configData.defaultScale.L;
        float xlMax = lMax + Wtmi.configData.defaultScale.XL;
        float xxlMax = xlMax + Wtmi.configData.defaultScale.XXL;

        //Wtmi.getLogger().debug("Default scale thresholds - XXXS: {}, XXS: {}, XS: {}, S: {}, M: {}, L: {}, XL: {}, XXL: {}", xxxsMax, xxsMax, xsMax, sMax, mMax, lMax, xlMax, xxlMax); //DEBUG - Show thresholds

        // Determine the size category based on the random value and return the corresponding scale
        if (randomValue <= xxxsMax) return MIN_SCALE_INT;        // XXXS (0)
        else if (randomValue <= xxsMax) return randomIntFromRange(1, 24);     // XXS (1-24)
        else if (randomValue <= xsMax) return randomIntFromRange(25, 59);    // XS (25-59)
        else if (randomValue <= sMax) return randomIntFromRange(60, 99);   // S (60-99)
        else if (randomValue <= mMax) return randomIntFromRange(100, 155);  // M (100-155)
        else if (randomValue <= lMax) return randomIntFromRange(156, 195); // L (156-195)
        else if (randomValue <= xlMax) return randomIntFromRange(196, 230);// XL (196-230)
        else if (randomValue <= xxlMax) return randomIntFromRange(231, 254);  // XXL (231-254)
        else return MAX_SCALE_INT; // XXXL (255)
    }

    // Calculate the scale based on Teensy Power and its level
    private static int getTeensyScale(int amplifier) {
        float randomValue = new Random().nextFloat() * 100; // Generate a random number between 0 and 100
        //Wtmi.getLogger().debug("Generated random value for Teensy scale: {} with amplifier: {}", randomValue, amplifier); //DEBUG

        // Use values from the Wtmi.configData
        float xxxsMax, xxsMax, xsMax;

        switch (amplifier) {
            case 0 -> { // Teensy Lv. 1
                xxxsMax = Wtmi.configData.teensyScale.amplifier0.XXXS;
                xxsMax = xxxsMax + Wtmi.configData.teensyScale.amplifier0.XXS;
                xsMax = xxsMax + Wtmi.configData.teensyScale.amplifier0.XS;
                //Wtmi.getLogger().debug("Teensy scale thresholds (Lv. 1) - XXXS: {}, XXS: {}, XS: {}", xxxsMax, xxsMax, xsMax); //DEBUG
                if (randomValue <= xxxsMax) return MIN_SCALE_INT;
                else if (randomValue <= xxsMax) return randomIntFromRange(1, 24);
                else if (randomValue <= xsMax) return randomIntFromRange(25, 59);
                else return randomIntFromRange(60, 99);
            }
            case 1 -> { // Teensy Lv. 2
                xxxsMax = Wtmi.configData.teensyScale.amplifier1.XXXS;
                xxsMax = xxxsMax + Wtmi.configData.teensyScale.amplifier1.XXS;
                xsMax = xxsMax + Wtmi.configData.teensyScale.amplifier1.XS;
                //Wtmi.getLogger().debug("Teensy scale thresholds (Lv. 2) - XXXS: {}, XXS: {}, XS: {}", xxxsMax, xxsMax, xsMax); //DEBUG
                if (randomValue <= xxxsMax) return MIN_SCALE_INT;
                else if (randomValue <= xxsMax) return randomIntFromRange(1, 24);
                else if (randomValue <= xsMax) return randomIntFromRange(25, 59);
                else return randomIntFromRange(60, 99);
            }
            case 2 -> { // Teensy Lv. 3
                xxxsMax = Wtmi.configData.teensyScale.amplifier2.XXXS;
                xxsMax = xxxsMax + Wtmi.configData.teensyScale.amplifier2.XXS;
                xsMax = xxsMax + Wtmi.configData.teensyScale.amplifier2.XS;
                //Wtmi.getLogger().debug("Teensy scale thresholds (Lv. 3) - XXXS: {}, XXS: {}, XS: {}", xxxsMax, xxsMax, xsMax); //DEBUG
                if (randomValue <= xxxsMax) return MIN_SCALE_INT;
                else if (randomValue <= xxsMax) return randomIntFromRange(1, 24);
                else if (randomValue <= xsMax) return randomIntFromRange(25, 59);
                else return randomIntFromRange(60, 99);
            }
            default -> {
                //Wtmi.getLogger().warn("Invalid amplifier for Teensy Power: {}.  Using default M scale.", amplifier); //WARN - Invalid amplifier.
                return MAX_SCALE_INT / 2;
            } // Default to M (127) if the amplifier is invalid
        }
    }

    private static int getHumungoScale(int amplifier) {
        float randomValue = new Random().nextFloat() * 100;  // Generate a random number between 0 and 100
        //Wtmi.getLogger().debug("Generated random value for Humungo scale: {} with amplifier: {}", randomValue, amplifier); //DEBUG

        //Use values from the Wtmi.configData
        float lMax, xlMax, xxlMax, xxxlMax;

        switch (amplifier) {
            case 0 -> { // Humungo Lv. 1
                lMax = Wtmi.configData.humungoScale.amplifier0.L;
                xlMax = lMax + Wtmi.configData.humungoScale.amplifier0.XL;
                xxlMax = xlMax + Wtmi.configData.humungoScale.amplifier0.XXL;
                //Wtmi.getLogger().debug("Humungo scale thresholds (Lv. 1) - L: {}, XL: {}, XXL: {}", lMax, xlMax, xxlMax); //DEBUG
                if (randomValue <= lMax) return randomIntFromRange(156, 195);
                else if (randomValue <= xlMax) return randomIntFromRange(196, 230);
                else if (randomValue <= xxlMax) return randomIntFromRange(231, 254);
                else return MAX_SCALE_INT; // XXXL
            }
            case 1 -> { // Humungo Lv. 2
                lMax = Wtmi.configData.humungoScale.amplifier1.L;
                xlMax = lMax + Wtmi.configData.humungoScale.amplifier1.XL;
                xxlMax = xlMax + Wtmi.configData.humungoScale.amplifier1.XXL;
                //Wtmi.getLogger().debug("Humungo scale thresholds (Lv. 2) - L: {}, XL: {}, XXL: {}", lMax, xlMax, xxlMax); //DEBUG
                if (randomValue <= lMax) return randomIntFromRange(156, 195);
                else if (randomValue <= xlMax) return randomIntFromRange(196, 230);
                else if (randomValue <= xxlMax) return randomIntFromRange(231, 254);
                else return MAX_SCALE_INT; // XXXL

            }
            case 2 -> { // Humungo Lv. 3
                xlMax = Wtmi.configData.humungoScale.amplifier2.XL;
                xxlMax = xlMax + Wtmi.configData.humungoScale.amplifier2.XXL;
                //Wtmi.getLogger().debug("Humungo scale thresholds (Lv. 3) - XL: {}, XXL: {}", xlMax, xxlMax); //DEBUG
                if (randomValue <= xlMax) return randomIntFromRange(196, 230);
                else if (randomValue <= xxlMax) return randomIntFromRange(231, 254);
                else return MAX_SCALE_INT;  // XXXL
            }
            default -> {
                //Wtmi.getLogger().warn("Invalid amplifier for Humungo Power: {}. Using default M scale.", amplifier);  //WARN - Invalid amplifier.
                return MAX_SCALE_INT / 2;
            }  // Default to M (127) if the amplifier is invalid
        }
    }


    // Generate a random integer within an inclusive range [min, max]
    private static int randomIntFromRange(int min, int max) {
        if (min >= max) {
            //Wtmi.getLogger().debug("randomIntFromRange: min >= max. Returning min. Min: {}, Max: {}", min, max); //DEBUG - Edge case handling
            return min; // Return min if min is greater or equal to max, to prevent errors.
        }
        int result =  min + new Random().nextInt(max - min + 1); // Generate a random integer within the range
        //Wtmi.getLogger().debug("randomIntFromRange: Generated {} from range [{}, {}]", result, min, max); //DEBUG - Log generated value.
        return result;
    }

    // Convert an integer scale (0-255) to a float scale modifier (0.8-1.2)
    private static float scaleToFloat(int scale) {
        //Wtmi.getLogger().debug("Converting integer scale to float. Input: {}", scale); //DEBUG
        float converted =  MIN_SCALE + (MAX_SCALE - MIN_SCALE) * (scale / (float)MAX_SCALE_INT);
        //Wtmi.getLogger().debug("scaleToFloat result: {}", converted); //DEBUG
        return converted;
    }

    // Convert a float scale modifier (0.8-1.2) to an integer scale (0-255)
    private static int floatToScale(float scale) {
        //Wtmi.getLogger().debug("Converting float scale to integer. Input: {}", scale); //DEBUG
        // Clamp the float value to be within the valid range [0.8, 1.2]
        scale = Math.max(MIN_SCALE, Math.min(MAX_SCALE, scale));
        // Convert the clamped float to an integer scale
        int converted = (int) Math.round(((scale - MIN_SCALE) / (MAX_SCALE - MIN_SCALE)) * MAX_SCALE_INT);
        //Wtmi.getLogger().debug("floatToScale result: {}", converted); //DEBUG
        return converted;
    }

    private static void printSizePercentages() {
        StringBuilder builder = new StringBuilder();
        builder.append("\nPokemon Size Percentages:\n");
        builder.append("----------------------------------------\n");
        builder.append(String.format("%-8s (  %d) | %6.3f%%\n", "XXXS", MIN_SCALE_INT, Wtmi.configData.defaultScale.XXXS));
        builder.append(String.format("%-8s (%d-%d) | %6.3f%%\n", "XXS", 1, 24, Wtmi.configData.defaultScale.XXS));
        builder.append(String.format("%-8s (%d-%d) | %6.3f%%\n", "XS", 25, 59, Wtmi.configData.defaultScale.XS));
        builder.append(String.format("%-8s (%d-%d) | %6.3f%%\n", "S", 60, 99, Wtmi.configData.defaultScale.S));
        builder.append(String.format("%-8s (%d-%d) | %6.3f%%\n", "M", 100, 155, Wtmi.configData.defaultScale.M));
        builder.append(String.format("%-8s (%d-%d) | %6.3f%%\n", "L", 156, 195, Wtmi.configData.defaultScale.L));
        builder.append(String.format("%-8s (%d-%d) | %6.3f%%\n", "XL", 196, 230, Wtmi.configData.defaultScale.XL));
        builder.append(String.format("%-8s (%d-%d) | %6.3f%%\n", "XXL", 231, 254, Wtmi.configData.defaultScale.XXL));
        builder.append(String.format("%-8s ( %d) | %6.3f%%\n", "XXXL", MAX_SCALE_INT, 100 - (Wtmi.configData.defaultScale.XXXS + Wtmi.configData.defaultScale.XXS + Wtmi.configData.defaultScale.XS + Wtmi.configData.defaultScale.S + Wtmi.configData.defaultScale.M + Wtmi.configData.defaultScale.L+ Wtmi.configData.defaultScale.XL + Wtmi.configData.defaultScale.XXL )));
        builder.append("----------------------------------------\n");

        builder.append("Teensy Power:\n");
        builder.append("  Lv. 1:\n");
        builder.append(String.format("    %-8s (  %d) | %6.3f%%\n", "XXXS", MIN_SCALE_INT, Wtmi.configData.teensyScale.amplifier0.XXXS));
        builder.append(String.format("    %-8s (%d-%d) | %6.3f%%\n", "XXS", 1, 24, Wtmi.configData.teensyScale.amplifier0.XXS));
        builder.append(String.format("    %-8s (%d-%d) | %6.3f%%\n", "XS", 25, 59, Wtmi.configData.teensyScale.amplifier0.XS));
        builder.append(String.format("    %-8s (%d-%d) | %6.3f%%\n", "S", 60, 99, 100 - (Wtmi.configData.teensyScale.amplifier0.XXXS + Wtmi.configData.teensyScale.amplifier0.XXS + Wtmi.configData.teensyScale.amplifier0.XS)));
        builder.append("  Lv. 2:\n");
        builder.append(String.format("    %-8s (  %d) | %6.3f%%\n", "XXXS", MIN_SCALE_INT, Wtmi.configData.teensyScale.amplifier1.XXXS));
        builder.append(String.format("    %-8s (%d-%d) | %6.3f%%\n", "XXS", 1, 24, Wtmi.configData.teensyScale.amplifier1.XXS));
        builder.append(String.format("    %-8s (%d-%d) | %6.3f%%\n", "XS", 25, 59, Wtmi.configData.teensyScale.amplifier1.XS));
        builder.append(String.format("    %-8s (%d-%d) | %6.3f%%\n", "S", 60, 99, 100 - (Wtmi.configData.teensyScale.amplifier1.XXXS + Wtmi.configData.teensyScale.amplifier1.XXS + Wtmi.configData.teensyScale.amplifier1.XS)));
        builder.append("  Lv. 3:\n");
        builder.append(String.format("    %-8s (  %d) | %6.3f%%\n", "XXXS", MIN_SCALE_INT, Wtmi.configData.teensyScale.amplifier2.XXXS));
        builder.append(String.format("    %-8s (%d-%d) | %6.3f%%\n", "XXS", 1, 24, Wtmi.configData.teensyScale.amplifier2.XXS));
        builder.append(String.format("    %-8s (%d-%d) | %6.3f%%\n", "XS", 25, 59, Wtmi.configData.teensyScale.amplifier2.XS));
        builder.append(String.format("    %-8s (%d-%d) | %6.3f%%\n", "S", 60, 99, 100 - (Wtmi.configData.teensyScale.amplifier2.XXXS + Wtmi.configData.teensyScale.amplifier2.XXS + Wtmi.configData.teensyScale.amplifier2.XS)));
        builder.append("----------------------------------------\n");

        builder.append("Humungo Power:\n");
        builder.append("  Lv. 1:\n");
        builder.append(String.format("    %-8s (%d-%d) | %6.3f%%\n", "L", 156, 195, Wtmi.configData.humungoScale.amplifier0.L));
        builder.append(String.format("    %-8s (%d-%d) | %6.3f%%\n", "XL", 196, 230, Wtmi.configData.humungoScale.amplifier0.XL));
        builder.append(String.format("    %-8s (%d-%d) | %6.3f%%\n", "XXL", 231, 254, Wtmi.configData.humungoScale.amplifier0.XXL));
        builder.append(String.format("    %-8s ( %d) | %6.3f%%\n", "XXXL", MAX_SCALE_INT, 100-(Wtmi.configData.humungoScale.amplifier0.L + Wtmi.configData.humungoScale.amplifier0.XL + Wtmi.configData.humungoScale.amplifier0.XXL)));
        builder.append("  Lv. 2:\n");
        builder.append(String.format("    %-8s (%d-%d) | %6.3f%%\n", "L", 156, 195, Wtmi.configData.humungoScale.amplifier1.L));
        builder.append(String.format("    %-8s (%d-%d) | %6.3f%%\n", "XL", 196, 230, Wtmi.configData.humungoScale.amplifier1.XL));
        builder.append(String.format("    %-8s (%d-%d) | %6.3f%%\n", "XXL", 231, 254, Wtmi.configData.humungoScale.amplifier1.XXL));
        builder.append(String.format("    %-8s ( %d) | %6.3f%%\n", "XXXL", MAX_SCALE_INT, 100-(Wtmi.configData.humungoScale.amplifier1.L + Wtmi.configData.humungoScale.amplifier1.XL + Wtmi.configData.humungoScale.amplifier1.XXL)));
        builder.append("  Lv. 3:\n");
        builder.append(String.format("    %-8s (%d-%d) | %6.3f%%\n", "XL", 196, 230, Wtmi.configData.humungoScale.amplifier2.XL));
        builder.append(String.format("    %-8s (%d-%d) | %6.3f%%\n", "XXL", 231, 254, Wtmi.configData.humungoScale.amplifier2.XXL));
        builder.append(String.format("    %-8s ( %d) | %6.3f%%\n", "XXXL", MAX_SCALE_INT, 100 - (Wtmi.configData.humungoScale.amplifier2.XL + Wtmi.configData.humungoScale.amplifier2.XXL)));
        builder.append("----------------------------------------\n");


        //Wtmi.getLogger().info(builder.toString());
    }

}
