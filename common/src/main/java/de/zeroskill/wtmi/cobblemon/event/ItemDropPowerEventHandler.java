package de.zeroskill.wtmi.cobblemon.event;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.drop.DropEntry;
import com.cobblemon.mod.common.api.drop.DropTable;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.drops.LootDroppedEvent;
import com.cobblemon.mod.common.api.types.ElementalType;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.enums.PowerType;
import de.zeroskill.wtmi.statuseffect.SandwichPowerEffect;
import kotlin.Unit;
import kotlin.random.Random;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class ItemDropPowerEventHandler {
    public static void registerDroppedLootEvent(Priority priority) {
        CobblemonEvents.LOOT_DROPPED.subscribe(
                priority,
                event -> {
                    onDroppedLootEvent(event);
                    return Unit.INSTANCE; // Explicitly return Unit.INSTANCE for Kotlin's Unit type
                }
        );
        //Wtmi.getLogger().info("Registered DroppedLootEvent with priority: {}", priority);
    }

    public static void onDroppedLootEvent(LootDroppedEvent event) {
        ServerPlayerEntity player = event.getPlayer();
        List<DropEntry> dropEntryList = event.getDrops();
        DropTable dropTable = event.getTable();
        Entity eventEntity = event.getEntity();

        if (eventEntity instanceof PokemonEntity pokemonEntity) {
            //Wtmi.getLogger().debug("Loot dropped from PokemonEntity: {}", Objects.requireNonNull(pokemonEntity.getDisplayName()).getString());
            ElementalType primaryType = pokemonEntity.getPokemon().getPrimaryType();
            ElementalType secondaryType = pokemonEntity.getPokemon().getSecondaryType();

            // Check if the player is not null and has status effects
            if (player != null) {
                //Wtmi.getLogger().debug("Checking status effects for player: {}", Objects.requireNonNull(player.getDisplayName()).getString());
                for (StatusEffectInstance effectInstance : player.getStatusEffects()) {
                    RegistryEntry<StatusEffect> effectEntry = effectInstance.getEffectType();
                    StatusEffect effect = effectEntry.value();


                    if (effect instanceof SandwichPowerEffect sandwichPowerEffect) {
                        //Wtmi.getLogger().debug("Found SandwichPowerEffect: {}", effect.getName().getString());
                        // Check if the effect is Item Drop Power and matches either the primary or secondary type
                        if (sandwichPowerEffect.getPowerType() == PowerType.ITEM_DROP_POWER &&
                                (sandwichPowerEffect.getElementalType() == primaryType ||
                                        sandwichPowerEffect.getElementalType() == secondaryType)) {

                            //Wtmi.getLogger().info("Applying Item Drop Power to loot drops.");

                            // Calculate the multiplier based on the amplifier level
                            int amplifier = effectInstance.getAmplifier();
                            float multiplier = calculateMultiplier(amplifier);

                            //Wtmi.getLogger().debug("Item Drop Power multiplier: {}, amplifier: {}", multiplier, amplifier);

                            // Create a new list to hold the modified drops with potential duplicates
                            List<DropEntry> modifiedDrops = calculateModifiedDrops(dropEntryList, amplifier, multiplier);

                            // Use the modified drops list as needed in your drop logic
                            dropEntryList.clear(); // Clear the existing drops
                            dropEntryList.addAll(modifiedDrops); // Add the modified drops

                            //Wtmi.getLogger().debug("Original drops: {}, Modified drops: {}", dropEntryList.size(), modifiedDrops.size());

                            // Exit the loop as we've applied the effect
                            break;
                        }
                    }
                }
            } else {
                //Wtmi.getLogger().debug("Player is null, no status effects to check.");
            }
        } else {
            assert eventEntity != null;
            //Wtmi.getLogger().debug("Loot dropped from non-PokemonEntity: {}", Objects.requireNonNull(eventEntity.getDisplayName()).getString());
        }
    }

    /**
     * Calculates the multiplier based on the amplifier level of the status effect.
     */
    private static float calculateMultiplier(int amplifier) {
        float multiplier = switch (amplifier) {
            case 0 -> Wtmi.configData.itemDropPower.additionalItemDropAmplifier0;
            case 1 -> Wtmi.configData.itemDropPower.additionalItemDropAmplifier1;
            case 2 -> Wtmi.configData.itemDropPower.additionalItemDropAmplifier2;
            default ->
                    Wtmi.configData.itemDropPower.baseAdditionalItemDrop + (amplifier * Wtmi.configData.itemDropPower.extraItemDropPerAmplifier);
        };
        //Wtmi.getLogger().debug("Calculated multiplier: {} for amplifier: {}", multiplier, amplifier);
        return multiplier;
    }

    /**
     * Creates a modified list of drops based on the amplifier level and multiplier.
     */
    private static List<DropEntry> calculateModifiedDrops(List<DropEntry> originalDrops, int amplifier, float multiplier) {
        List<DropEntry> modifiedDrops = new ArrayList<>(originalDrops); // Start with a copy of the original drops
        //Wtmi.getLogger().debug("Calculating modified drops. Original size: {}", originalDrops.size());

        // Iterate over original drops to potentially double or more based on amplifier
        for (DropEntry dropEntry : originalDrops) {
            float originalPercentage = dropEntry.getPercentage();
            float newPercentage = originalPercentage * multiplier;
            //Wtmi.getLogger().debug("Original drop percentage: {}, New percentage: {}", originalPercentage, newPercentage);

            // Check if we should add duplicates based on amplifier
            if (amplifier >= 0 && amplifier <= 2) {
                // Apply chance to double entries based on the new percentage
                if (Random.Default.nextFloat() * 100F < newPercentage) {
                    modifiedDrops.add(dropEntry); // Add a duplicate
                    //Wtmi.getLogger().debug("Added duplicate drop entry based on percentage chance.");
                }
            } else {
                // Amplifier greater than 2 guarantees more drops (triples, quadruples, etc.)
                int guaranteedDuplicates = amplifier - 1; // Number of guaranteed additional drops
                for (int i = 0; i < guaranteedDuplicates; i++) {
                    modifiedDrops.add(dropEntry); // Add guaranteed duplicates
                }
                //Wtmi.getLogger().debug("Added {} guaranteed duplicate drop entries.", guaranteedDuplicates);
            }
        }
        //Wtmi.getLogger().debug("Modified drops calculated. New size: {}", modifiedDrops.size());
        return modifiedDrops;
    }
}

