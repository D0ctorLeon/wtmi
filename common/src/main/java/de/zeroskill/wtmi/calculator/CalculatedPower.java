package de.zeroskill.wtmi.calculator;

import java.util.Objects;

/**
 * Immutable calculated meal power.
 * {@code elementType} is always {@code null} for {@link CalcPowerType#EGG_POWER}
 * and non-null for all other powers.
 */
public final class CalculatedPower {
    private final CalcPowerType powerType;
    private final CalcElementType elementType;
    private final int level;

    public CalculatedPower(CalcPowerType powerType, CalcElementType elementType, int level) {
        this.powerType = Objects.requireNonNull(powerType, "powerType");
        if (level < 1 || level > 3) {
            throw new IllegalArgumentException("Power level must be between 1 and 3, got " + level);
        }
        if (powerType.isTypeless()) {
            this.elementType = null;
        } else {
            this.elementType = Objects.requireNonNull(elementType, "elementType required for " + powerType);
        }
        this.level = level;
    }

    public CalcPowerType powerType() {
        return powerType;
    }

    public CalcElementType elementType() {
        return elementType;
    }

    public int level() {
        return level;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CalculatedPower that)) return false;
        return level == that.level && powerType == that.powerType && elementType == that.elementType;
    }

    @Override
    public int hashCode() {
        return Objects.hash(powerType, elementType, level);
    }

    @Override
    public String toString() {
        if (elementType == null) {
            return powerType.id() + " Lv." + level;
        }
        return powerType.id() + ":" + elementType.id() + " Lv." + level;
    }
}
