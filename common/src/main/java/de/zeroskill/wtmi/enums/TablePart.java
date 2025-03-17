package de.zeroskill.wtmi.enums;

import net.minecraft.util.StringIdentifiable;
import net.minecraft.util.math.Direction;

public enum TablePart implements StringIdentifiable {
    LEFT,
    RIGHT;

    @Override
    public String asString() {
        return this.name().toLowerCase();
    }

    public Direction getDirection(Direction facing) {
        return switch (this) {
            case LEFT -> facing.rotateYCounterclockwise();
            case RIGHT -> facing.rotateYClockwise();
        };
    }
}