package de.zeroskill.wtmi.cobblemon.spawning;

import com.cobblemon.mod.common.api.spawning.CobblemonWorldSpawnerManager;
import com.cobblemon.mod.common.api.spawning.influence.SpawningInfluence;
import com.cobblemon.mod.common.api.spawning.selection.SpawningSelector;
import com.cobblemon.mod.common.api.spawning.spawner.PlayerSpawner;
import com.cobblemon.mod.common.api.spawning.spawner.PlayerSpawnerFactory;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.UUID;

/**
 * Registers WTMI's player-scoped {@link WtmiSpawningInfluence} on Cobblemon 1.5.2's
 * {@link PlayerSpawnerFactory} and idempotently wraps each player's {@link SpawningSelector}
 * with {@link WtmiEncounterSelector} without duplicating influences or losing third-party selectors.
 */
public final class WtmiSpawning {
    private static volatile boolean registered = false;

    private WtmiSpawning() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        PlayerSpawnerFactory.INSTANCE.getInfluenceBuilders().add(player -> new WtmiSpawningInfluence(player.getUuid()));
    }

    public static void attachToPlayer(ServerPlayerEntity player) {
        if (player == null) {
            return;
        }
        UUID playerId = player.getUuid();
        PlayerSpawner spawner = CobblemonWorldSpawnerManager.INSTANCE.getSpawnersForPlayers().get(playerId);
        if (spawner == null) {
            return;
        }

        WtmiSpawningInfluence influence = findOrAddInfluence(spawner, playerId);

        SpawningSelector current = spawner.getSpawningSelector();
        if (current instanceof WtmiEncounterSelector) {
            return;
        }
        spawner.setSpawningSelector(new WtmiEncounterSelector(current, playerId, influence));
    }

    private static WtmiSpawningInfluence findOrAddInfluence(PlayerSpawner spawner, UUID playerId) {
        for (SpawningInfluence existing : spawner.getInfluences()) {
            if (existing instanceof WtmiSpawningInfluence wtmi && playerId.equals(wtmi.getPlayerId())) {
                return wtmi;
            }
        }
        WtmiSpawningInfluence created = new WtmiSpawningInfluence(playerId);
        spawner.getInfluences().add(created);
        return created;
    }
}
