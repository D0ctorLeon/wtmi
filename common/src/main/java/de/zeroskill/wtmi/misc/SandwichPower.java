package de.zeroskill.wtmi.misc;


import de.zeroskill.wtmi.enums.ElementType;
import de.zeroskill.wtmi.enums.PowerType;

public class SandwichPower {
    private final PowerType powerType;
    private final ElementType elementType;
    private final int level;

    public SandwichPower(PowerType powerType, ElementType elementType, int level) {
        this.powerType = powerType;
        this.elementType = elementType;
        this.level = level;
    }

    public PowerType getPowerType() {
        return powerType;
    }

    public ElementType getElementType() {
        return elementType;
    }

    public int getLevel() {
        return level;
    }

    @Override
    public String toString() {
        return powerType.name() + " Level " + level + " (" + elementType.name() + ")";
    }
}
