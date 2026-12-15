package de.zeroskill.wtmi.compat;

import de.zeroskill.wtmi.Wtmi;

/**
 * Cobblemon Raid Dens is MC 1.21.1+ only; Raid Power is honestly unsupported on MC 1.20.1 / Cobblemon 1.5.2.
 */
public final class CobblemonRaidDensCompat {

    private CobblemonRaidDensCompat() {
    }

    static boolean tryRegister() {
        Wtmi.LOGGER.info("[WTMI] Raid Power is unsupported on Minecraft 1.20.1 / Cobblemon 1.5.2 (Cobblemon Raid Dens is 1.21.1+ only).");
        return false;
    }
}
