package de.zeroskill.wtmi.cobblemon.spawning;

import com.cobblemon.mod.common.util.PlayerExtensionsKt;
import net.minecraft.server.network.ServerPlayerEntity;

public final class WtmiSpawning {
    private WtmiSpawning() {}

    public static void attachToPlayer(ServerPlayerEntity player) {
        if (player == null) return;

        var spawner = PlayerExtensionsKt.getSpawner(player);
        if (spawner == null) return;

        var current = spawner.getSelector();
        if (current instanceof EncounterPowerSelector) return;

        spawner.setSelector(new EncounterPowerSelector(player.getUuid()));
    }
}
