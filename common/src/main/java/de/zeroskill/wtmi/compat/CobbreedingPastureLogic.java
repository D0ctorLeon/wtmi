package de.zeroskill.wtmi.compat;

import de.zeroskill.wtmi.calculator.CalcPowerType;
import de.zeroskill.wtmi.data.PowerSettings;

import java.util.Collection;
import java.util.UUID;
import java.util.function.ToIntFunction;

/**
 * Pure, deterministic pasture egg-generation math and player attribution logic for the optional
 * Cobbreeding integration. Has zero Minecraft/Cobblemon/Cobbreeding runtime dependencies so it
 * can be exhaustively verified in unit tests.
 */
public final class CobbreedingPastureLogic {
    /**
     * Sentinel timestamp used by Cobbreeding's {@code PastureBreedingData.time} when a pasture
     * is paused, empty, or not yet initialized.
     */
    public static final long COBBREEDING_UNINITIALIZED_TIME = -1L;

    private CobbreedingPastureLogic() {
    }

    /**
     * Computes how many additional breeding progress ticks should be credited during one
     * {@code updateIntervalTicks} pasture update cycle to achieve the configured
     * {@code basketRateMultiplier}.
     * <p>
     * Because Cobbreeding naturally advances elapsed time by {@code updateIntervalTicks} per cycle,
     * crediting {@code round(updateIntervalTicks * (multiplier - 1.0))} extra ticks yields a total
     * progress of {@code updateIntervalTicks * multiplier} per cycle.
     */
    public static long computeExtraBreedingTicks(int updateIntervalTicks, double basketRateMultiplier) {
        if (updateIntervalTicks <= 0
                || Double.isNaN(basketRateMultiplier)
                || Double.isInfinite(basketRateMultiplier)
                || basketRateMultiplier <= 1.0) {
            return 0L;
        }
        return Math.round(updateIntervalTicks * (basketRateMultiplier - 1.0));
    }

    /**
     * Shifts Cobbreeding's pasture breeding start timestamp backward by {@code extraTicks} so that
     * {@code worldTime - startTime} advances faster without mutating {@code requiredTicks}.
     * <p>
     * Never modifies {@link #COBBREEDING_UNINITIALIZED_TIME} ({@code -1L}) and never produces
     * {@code -1L} as a shifted result (skipping to {@code -2L} if an exact collision would occur
     * on a freshly created world).
     */
    public static long advanceStartTime(long currentStartTime, long extraTicks) {
        if (currentStartTime == COBBREEDING_UNINITIALIZED_TIME || extraTicks <= 0L) {
            return currentStartTime;
        }
        long shifted = currentStartTime - extraTicks;
        if (shifted == COBBREEDING_UNINITIALIZED_TIME) {
            return -2L;
        }
        return shifted;
    }

    /**
     * Reduces Cobbreeding 1.7.x's positive {@code int} tick countdown by {@code extraTicks} while
     * clamping the result to at least {@code 1} so Cobbreeding's own tick decrement triggers the
     * egg roll cleanly. Countdowns {@code <= 1} or non-positive {@code extraTicks} are untouched.
     */
    public static int reduceCountdown(int currentTime, long extraTicks) {
        if (currentTime <= 1 || extraTicks <= 0L) {
            return currentTime;
        }
        return Math.max(1, (int) Math.max(1L, (long) currentTime - extraTicks));
    }

    /**
     * Checks whether a player offset {@code (dx, dy, dz)} from a pasture block center falls within
     * the configured {@code rangeBlocks}. A {@code rangeBlocks <= 0} disables proximity attribution
     * (tethered-owner attribution only).
     */
    public static boolean isWithinPastureRange(double dx, double dy, double dz, int rangeBlocks) {
        if (rangeBlocks <= 0) {
            return false;
        }
        double distSq = dx * dx + dy * dy + dz * dz;
        double maxDistSq = (double) rangeBlocks * (double) rangeBlocks;
        return distSq <= maxDistSq;
    }

    /**
     * Resolves the highest active Egg Power level (0–3) applicable to a pasture from:
     * <ol>
     *   <li>Online owners of Pokémon tethered to the pasture.</li>
     *   <li>Online players within {@link PowerSettings#eggPastureRangeBlocks()} of the pasture.</li>
     * </ol>
     * Returns {@code 0} when Egg Power is disabled in {@code settings} or no eligible player has
     * an active Egg Power.
     */
    public static int resolveEffectiveEggPowerLevel(
            Collection<UUID> onlineTetheredOwnerIds,
            Collection<UUID> nearbyActivePlayerIds,
            PowerSettings settings,
            ToIntFunction<UUID> eggLevelLookup
    ) {
        if (settings == null || eggLevelLookup == null || !settings.isPowerEnabled(CalcPowerType.EGG_POWER)) {
            return 0;
        }

        int best = 0;
        if (onlineTetheredOwnerIds != null) {
            for (UUID ownerId : onlineTetheredOwnerIds) {
                if (ownerId == null) {
                    continue;
                }
                int level = clampLevel(eggLevelLookup.applyAsInt(ownerId));
                if (level > best) {
                    best = level;
                    if (best == 3) {
                        return 3;
                    }
                }
            }
        }
        if (nearbyActivePlayerIds != null) {
            for (UUID playerId : nearbyActivePlayerIds) {
                if (playerId == null) {
                    continue;
                }
                int level = clampLevel(eggLevelLookup.applyAsInt(playerId));
                if (level > best) {
                    best = level;
                    if (best == 3) {
                        return 3;
                    }
                }
            }
        }
        return best;
    }

    private static int clampLevel(int rawLevel) {
        if (rawLevel <= 0) {
            return 0;
        }
        return Math.min(3, rawLevel);
    }
}
