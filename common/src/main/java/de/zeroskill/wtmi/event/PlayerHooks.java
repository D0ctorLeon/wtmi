package de.zeroskill.wtmi.event;

import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.cobblemon.spawning.WtmiSpawning;
import dev.architectury.event.events.common.PlayerEvent;
import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayerEntity;

public final class PlayerHooks {
    private static boolean registered = false;

    private PlayerHooks() {}

    public static void register() {
        if (registered) return;
        registered = true;

        PlayerEvent.PLAYER_JOIN.register(PlayerHooks::onPlayerJoin);
        PlayerEvent.PLAYER_CLONE.register(PlayerHooks::onPlayerClone);
        PlayerEvent.PLAYER_RESPAWN.register(PlayerHooks::onPlayerRespawn);
    }

    private static void onPlayerJoin(ServerPlayerEntity player) {
        install(player);
    }

    private static void onPlayerClone(ServerPlayerEntity oldPlayer, ServerPlayerEntity newPlayer, boolean alive) {
        install(newPlayer);
    }

    private static void onPlayerRespawn(ServerPlayerEntity player, boolean conqueredEnd, Entity.RemovalReason removalReason) {
        install(player);
    }

    private static void install(ServerPlayerEntity player) {
        try {
            WtmiSpawning.attachToPlayer(player);
        } catch (Throwable t) {
            Wtmi.getLogger().error("[WTMI] Failed to attach EncounterPowerSelector.", t);
        }
    }
}
