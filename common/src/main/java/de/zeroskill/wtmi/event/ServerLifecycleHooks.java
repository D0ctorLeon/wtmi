package de.zeroskill.wtmi.event;

import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.cobblemon.spawning.precalc.WtmiSpawnBootstrap;
import dev.architectury.event.events.common.LifecycleEvent;
import net.minecraft.server.MinecraftServer;

public final class ServerLifecycleHooks {

    private static boolean registered = false;

    public static void register() {
        if (registered) return;
        registered = true;

        LifecycleEvent.SERVER_STARTED.register(ServerLifecycleHooks::onStarted);
    }

    private static void onStarted(MinecraftServer server) {
        try {
            // Cobblemon already did onServerLoad at this point, but if not, you can call it before precalc.
            // We only do our precompute.
            WtmiSpawnBootstrap.precalculateBaseSpawnPools(server);
            Wtmi.getLogger().info("[WTMI] Precalculated base spawn pools.");
        } catch (Throwable t) {
            Wtmi.getLogger().error("[WTMI] Failed to precalculate spawn pools!", t);
        }
    }
}

