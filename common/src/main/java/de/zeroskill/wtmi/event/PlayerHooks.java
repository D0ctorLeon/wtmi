package de.zeroskill.wtmi.event;

import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.cobblemon.spawning.WtmiSpawning;
import de.zeroskill.wtmi.meal.ActiveMealManager;
import dev.architectury.event.events.common.PlayerEvent;
import net.minecraft.entity.Entity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.World;

/**
 * Registers player lifecycle events for WTMI:
 * <ul>
 *   <li>{@link PlayerEvent#PLAYER_JOIN}: attaches spawning hooks and enforces {@code persistAcrossRestart}</li>
 *   <li>{@link PlayerEvent#PLAYER_CLONE} / {@link PlayerEvent#PLAYER_RESPAWN}: re-attaches spawning hooks
 *       and enforces {@code persistAcrossDeath}</li>
 *   <li>{@link PlayerEvent#CHANGE_DIMENSION}: preserves active meals and re-syncs HUD effects</li>
 * </ul>
 */
public final class PlayerHooks {
    private static volatile boolean registered = false;

    private PlayerHooks() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        PlayerEvent.PLAYER_JOIN.register(PlayerHooks::onPlayerJoin);
        PlayerEvent.PLAYER_CLONE.register(PlayerHooks::onPlayerClone);
        PlayerEvent.PLAYER_RESPAWN.register(PlayerHooks::onPlayerRespawn);
        PlayerEvent.CHANGE_DIMENSION.register(PlayerHooks::onChangeDimension);
    }

    private static void onPlayerJoin(ServerPlayerEntity player) {
        ActiveMealManager.onPlayerJoin(player);
        attachSpawning(player);
    }

    private static void onPlayerClone(ServerPlayerEntity oldPlayer, ServerPlayerEntity newPlayer, boolean alive) {
        ActiveMealManager.onPlayerClone(oldPlayer, newPlayer, alive);
        attachSpawning(newPlayer);
    }

    private static void onPlayerRespawn(ServerPlayerEntity player, boolean conqueredEnd, Entity.RemovalReason removalReason) {
        ActiveMealManager.onPlayerRespawn(player);
        attachSpawning(player);
    }

    private static void onChangeDimension(ServerPlayerEntity player, RegistryKey<World> oldLevel, RegistryKey<World> newLevel) {
        ActiveMealManager.onPlayerChangeDimension(player);
        attachSpawning(player);
    }

    private static void attachSpawning(ServerPlayerEntity player) {
        try {
            WtmiSpawning.attachToPlayer(player);
        } catch (Throwable t) {
            Wtmi.LOGGER.error("[WTMI] Failed to attach WTMI spawning hooks to player {}.",
                    player != null ? player.getName().getString() : "null", t);
        }
    }
}
