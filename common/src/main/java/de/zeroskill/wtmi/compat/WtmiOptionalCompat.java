package de.zeroskill.wtmi.compat;

import de.zeroskill.wtmi.Wtmi;
import dev.architectury.platform.Platform;

/**
 * Zero-mandatory-dependency optional addon compatibility registry.
 * Checks {@link Platform#isModLoaded(String)} and wraps every integration in defensive error handling
 * so missing mods or addon API changes never crash WTMI.
 */
public final class WtmiOptionalCompat {
    public static final String MOD_RAID_DENS = "cobblemonraiddens";
    public static final String MOD_COBBREEDING = "cobbreeding";

    private static volatile boolean initialized = false;
    private static volatile boolean raidDensActive = false;
    private static volatile boolean cobbreedingActive = false;

    private WtmiOptionalCompat() {
    }

    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;

        if (Platform.isModLoaded(MOD_RAID_DENS)) {
            try {
                raidDensActive = CobblemonRaidDensCompat.tryRegister();
                if (raidDensActive) {
                    Wtmi.LOGGER.info("[WTMI] Enabled optional Raid Power integration for Cobblemon Raid Dens.");
                }
            } catch (Throwable t) {
                raidDensActive = false;
                Wtmi.LOGGER.warn("[WTMI] Could not initialize optional Cobblemon Raid Dens compat (Raid Power will remain inactive): {}", t.getMessage());
            }
        }

        if (Platform.isModLoaded(MOD_COBBREEDING)) {
            try {
                cobbreedingActive = CobbreedingCompat.tryInit();
                if (cobbreedingActive) {
                    Wtmi.LOGGER.info("[WTMI] Enabled optional Egg Power hatch-speed and pasture egg-rate integration for Cobbreeding.");
                }
            } catch (Throwable t) {
                cobbreedingActive = false;
                Wtmi.LOGGER.warn("[WTMI] Could not initialize optional Cobbreeding compat (Egg Power will remain inactive): {}", t.getMessage());
            }
        }
    }

    public static boolean isRaidDensActive() {
        return raidDensActive;
    }

    public static boolean isCobbreedingActive() {
        return cobbreedingActive;
    }
}
