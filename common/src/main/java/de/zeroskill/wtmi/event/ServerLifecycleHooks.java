package de.zeroskill.wtmi.event;

import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.cobblemon.event.WtmiExperienceCalculator;
import de.zeroskill.wtmi.cobblemon.spawning.WildSpawnContext;
import de.zeroskill.wtmi.cobblemon.spawning.WtmiSpawnTypeResolver;
import dev.architectury.event.events.common.LifecycleEvent;
import net.minecraft.server.MinecraftServer;

/**
 * Manages server lifecycle hooks for WTMI:
 * installs {@link WtmiExperienceCalculator} on server start and restores/clears caches cleanly on stop.
 */
public final class ServerLifecycleHooks {
    private static volatile boolean registered = false;

    private ServerLifecycleHooks() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        LifecycleEvent.SERVER_STARTED.register(ServerLifecycleHooks::onStarted);
        LifecycleEvent.SERVER_STOPPING.register(ServerLifecycleHooks::onStopping);
    }

    private static void onStarted(MinecraftServer server) {
        try {
            WtmiExperienceCalculator.install();
            WtmiSpawnTypeResolver.clearCache();
            Wtmi.LOGGER.info("[WTMI] Installed delegating ExperienceCalculator and initialized spawning caches.");
        } catch (Throwable t) {
            Wtmi.LOGGER.error("[WTMI] Failed to initialize server lifecycle hooks.", t);
        }
    }

    private static void onStopping(MinecraftServer server) {
        try {
            WtmiExperienceCalculator.restore();
        } catch (Throwable t) {
            Wtmi.LOGGER.warn("[WTMI] Failed to restore original ExperienceCalculator on server stop: {}", t.getMessage());
        }
        WtmiSpawnTypeResolver.clearCache();
        WildSpawnContext.clear();
    }
}
