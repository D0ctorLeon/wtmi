package de.zeroskill.wtmi.event;

import com.cobblemon.mod.common.api.spawning.CobblemonSpawnPools;
import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.cobblemon.spawning.BasePools;
import dev.architectury.event.events.common.LifecycleEvent;
import net.minecraft.server.MinecraftServer;

public final class ServerLifecycleHooks {
    public static volatile BasePools BASE_POOLS;

    private static boolean registered = false;

    private ServerLifecycleHooks() {}

    public static void register() {
        if (registered) return;
        registered = true;
        LifecycleEvent.SERVER_STARTED.register(ServerLifecycleHooks::onStarted);
    }

    private static void onStarted(MinecraftServer server) {
        try {
            BASE_POOLS = BasePools.precalculate(CobblemonSpawnPools.INSTANCE.getWORLD_SPAWN_POOL(), server);
            Wtmi.getLogger().info("[WTMI] BasePools precalculated.");
        } catch (Throwable t) {
            Wtmi.getLogger().error("[WTMI] BasePools precalc failed.", t);
            BASE_POOLS = null;
        }
    }
}
