package de.zeroskill.wtmi.cobblemon.event;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.drop.DropEntry;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.drops.LootDroppedEvent;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import de.zeroskill.wtmi.enums.PowerType;
import de.zeroskill.wtmi.util.SandwichPowerUtils;
import kotlin.Unit;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class ItemDropPowerEventHandler {

    private static final Random RANDOM = new Random();

    public static void register(Priority priority) {
        CobblemonEvents.LOOT_DROPPED.subscribe(priority, e -> {
            handleLoot(e);
            return Unit.INSTANCE;
        });
    }

    private static void handleLoot(LootDroppedEvent event) {
        if (!(event.getEntity() instanceof PokemonEntity pokemonEntity)) return;
        ServerPlayerEntity player = event.getPlayer();
        if (player == null) return;

        Pokemon pokemon = pokemonEntity.getPokemon();
        int level = SandwichPowerUtils.getPowerLevel(player, PowerType.ITEM_DROP_POWER, pokemon.getPrimaryType(), pokemon.getSecondaryType());

        if (level > 0) {
            // Level 1: 25%, Level 2: 50%, Level 3: 100% chance for +1 item
            float chance = switch (level) {
                case 1 -> 0.25f;
                case 2 -> 0.50f;
                case 3 -> 1.00f;
                default -> 0.0f;
            };

            List<DropEntry> originalDrops = event.getDrops();
            List<DropEntry> extraDrops = new ArrayList<>();

            for (DropEntry drop : originalDrops) {
                // Roll for each individual existing drop
                if (RANDOM.nextFloat() < chance) {
                    extraDrops.add(drop);
                }
            }

            if (!extraDrops.isEmpty()) {
                event.getDrops().addAll(extraDrops);
            }
        }
    }
}