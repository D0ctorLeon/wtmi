package de.zeroskill.wtmi.misc;

import de.zeroskill.wtmi.enums.ElementType;
import de.zeroskill.wtmi.enums.PowerType;
import org.jetbrains.annotations.Nullable;

public class SandwichPower {
    private final PowerType powerType;
    @Nullable
    private final ElementType elementType;
    private final int level;

    public SandwichPower(PowerType powerType, @Nullable ElementType elementType, int level) {
        this.powerType = powerType;
        this.elementType = powerType == PowerType.EGG_POWER ? null : elementType;
        this.level = level;
    }

    public PowerType getPowerType() {
        return powerType;
    }

    @Nullable
    public ElementType getElementType() {
        return elementType;
    }

    public int getLevel() {
        return level;
    }

    @Override
    public String toString() {
        if (elementType == null) {
            return powerType.name() + " Level " + level;
        }
        return powerType.name() + " Level " + level + " (" + elementType.name() + ")";
    }
}
