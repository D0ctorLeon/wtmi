package de.zeroskill.wtmi.util;

import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.cobblemon.spawning.precalc.WtmiBasePools;
import dev.architectury.event.events.common.LifecycleEvent;

public class WtmiSpawnInit {
    public static volatile WtmiBasePools BASE_POOLS;

    public static void init() {
        LifecycleEvent.SERVER_STARTED.register(server -> {
            // CobblemonSpawnPools.onServerLoad(server) läuft in Cobblemon selbst.
            // Wir müssen danach laufen (SERVER_STARTED passt).
            BASE_POOLS = WtmiBasePools.precalculateBaseSpawnPools(
                    com.cobblemon.mod.common.api.spawning.CobblemonSpawnPools.INSTANCE.getWORLD_SPAWN_POOL(),
                    server
            );
            Wtmi.getLogger().info("[WTMI] Base spawn pools precalculated.");
        });
    }
}

