package de.zeroskill.wtmi.meal;

import de.zeroskill.wtmi.calculator.CalcElementType;
import de.zeroskill.wtmi.calculator.CalcPowerType;
import de.zeroskill.wtmi.calculator.CalculatedPower;
import de.zeroskill.wtmi.data.PowerSettings;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Player-scoped active meal state holding up to 3 {@link CalculatedPower}s and a server-tick countdown.
 * Stored purely by player UUID in {@link ActiveMealManager}; never holds entity references.
 */
public final class ActiveMeal {
    public static final int MAX_POWERS = 3;

    private final List<CalculatedPower> powers;
    private final int initialDurationTicks;
    private int remainingTicks;

    public ActiveMeal(List<CalculatedPower> powers, int durationTicks) {
        Objects.requireNonNull(powers, "powers");
        if (durationTicks <= 0) {
            throw new IllegalArgumentException("durationTicks must be > 0, got " + durationTicks);
        }
        int limit = Math.min(powers.size(), MAX_POWERS);
        List<CalculatedPower> copy = new ArrayList<>(limit);
        for (int i = 0; i < limit; i++) {
            CalculatedPower p = powers.get(i);
            if (p != null) {
                copy.add(p);
            }
        }
        this.powers = Collections.unmodifiableList(copy);
        this.initialDurationTicks = durationTicks;
        this.remainingTicks = durationTicks;
    }

    public List<CalculatedPower> powers() {
        return powers;
    }

    public int initialDurationTicks() {
        return initialDurationTicks;
    }

    public int remainingTicks() {
        return remainingTicks;
    }

    /**
     * Decrements remaining duration by 1 tick.
     *
     * @return {@code true} if the meal has expired (remainingTicks <= 0).
     */
    public boolean tick() {
        if (remainingTicks > 0) {
            remainingTicks--;
        }
        return remainingTicks <= 0;
    }

    public boolean isExpired() {
        return remainingTicks <= 0;
    }

    /**
     * Returns the active level (1..3) for a typeless power such as {@link CalcPowerType#EGG_POWER},
     * or {@code 0} if not active or disabled in {@code settings}.
     */
    public int getPowerLevel(CalcPowerType powerType, PowerSettings settings) {
        if (powerType == null || isExpired()) {
            return 0;
        }
        if (settings != null && !settings.isPowerEnabled(powerType)) {
            return 0;
        }
        int best = 0;
        for (CalculatedPower p : powers) {
            if (p.powerType() == powerType && p.level() > best) {
                best = p.level();
            }
        }
        return best;
    }

    /**
     * Returns the highest matching level (1..3) for a typed power against a Pokémon's primary and optional secondary type,
     * or {@code 0} if no power matches or the power is disabled in {@code settings}.
     */
    public int getPowerLevel(
            CalcPowerType powerType,
            CalcElementType primaryType,
            CalcElementType secondaryType,
            PowerSettings settings
    ) {
        if (powerType == null || isExpired()) {
            return 0;
        }
        if (settings != null && !settings.isPowerEnabled(powerType)) {
            return 0;
        }
        if (powerType.isTypeless()) {
            return getPowerLevel(powerType, settings);
        }
        if (primaryType == null && secondaryType == null) {
            return 0;
        }
        int best = 0;
        for (CalculatedPower p : powers) {
            if (p.powerType() == powerType) {
                CalcElementType target = p.elementType();
                if (target != null && (target == primaryType || target == secondaryType)) {
                    if (p.level() > best) {
                        best = p.level();
                    }
                }
            }
        }
        return best;
    }

    /**
     * Returns the active {@link CalcPowerType#ENCOUNTER_POWER} if present and enabled.
     */
    public Optional<CalculatedPower> getEncounterPower(PowerSettings settings) {
        if (isExpired()) {
            return Optional.empty();
        }
        if (settings != null && !settings.isPowerEnabled(CalcPowerType.ENCOUNTER_POWER)) {
            return Optional.empty();
        }
        CalculatedPower best = null;
        for (CalculatedPower p : powers) {
            if (p.powerType() == CalcPowerType.ENCOUNTER_POWER && p.elementType() != null) {
                if (best == null || p.level() > best.level()) {
                    best = p;
                }
            }
        }
        return Optional.ofNullable(best);
    }

    public static String formatDuration(int ticks) {
        int totalSeconds = Math.max(0, ticks / 20);
        int minutes = totalSeconds / 60;
        int seconds = totalSeconds % 60;
        return String.format("%d:%02d", minutes, seconds);
    }
}
