package de.zeroskill.wtmi.cobblemon.event;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.drop.DropEntry;
import com.cobblemon.mod.common.api.drop.DropTable;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.drops.LootDroppedEvent;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import de.zeroskill.wtmi.calculator.CalcPowerType;
import de.zeroskill.wtmi.data.PowerSettings;
import de.zeroskill.wtmi.data.WtmiDataManager;
import de.zeroskill.wtmi.meal.ActiveMealManager;
import kotlin.Unit;
import kotlin.ranges.IntRange;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Handles Item Drop Power via {@link CobblemonEvents#LOOT_DROPPED}.
 * Rolls 1 extra drop from the Pokémon's {@link DropTable} at the datapack-configured probability
 * (25% / 50% / 100% by default) without mutating shared {@link DropTable} definitions.
 */
public final class ItemDropPowerEventHandler {
    private static volatile boolean registered = false;

    private ItemDropPowerEventHandler() {
    }

    public static void register(Priority priority) {
        if (registered) {
            return;
        }
        registered = true;

        CobblemonEvents.LOOT_DROPPED.subscribe(priority, event -> {
            handleLoot(event);
            return Unit.INSTANCE;
        });
    }

    private static void handleLoot(LootDroppedEvent event) {
        ServerPlayerEntity player = event.getPlayer();
        if (player == null) {
            return;
        }
        if (!(event.getEntity() instanceof PokemonEntity pokemonEntity)) {
            return;
        }
        Pokemon pokemon = pokemonEntity.getPokemon();
        if (!pokemon.isWild()) {
            return;
        }

        PowerSettings settings = WtmiDataManager.getEffectivePowerSettings();
        int level = ActiveMealManager.getPowerLevel(
                player.getUuid(),
                CalcPowerType.ITEM_DROP_POWER,
                pokemon.getPrimaryType(),
                pokemon.getSecondaryType(),
                settings
        );
        if (level <= 0) {
            return;
        }

        double extraChance = settings.itemDropExtraChance(level);
        if (extraChance <= 0.0) {
            return;
        }
        if (extraChance < 1.0 && ThreadLocalRandom.current().nextDouble() >= extraChance) {
            return;
        }

        DropTable table = event.getTable();
        if (table == null || table.getEntries().isEmpty()) {
            return;
        }

        List<DropEntry> extra = table.getDrops(new IntRange(1, 1), pokemon);
        if (extra.isEmpty()) {
            // Fallback when all entries in the DropTable have quantity > 1
            List<DropEntry> fallback = table.getDrops(table.getAmount(), pokemon);
            if (!fallback.isEmpty()) {
                event.getDrops().add(fallback.get(0));
            }
            return;
        }
        event.getDrops().addAll(extra);
    }
}