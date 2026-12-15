package de.zeroskill.wtmi.meal;

import com.cobblemon.mod.common.api.types.ElementalType;
import de.zeroskill.wtmi.calculator.CalcElementType;
import de.zeroskill.wtmi.calculator.CalcPowerType;
import de.zeroskill.wtmi.enums.ElementType;
import de.zeroskill.wtmi.enums.PowerType;

import java.util.Locale;

/**
 * Conversion bridge between pure calculator enums ({@link CalcPowerType}, {@link CalcElementType}),
 * legacy WTMI enums ({@link PowerType}, {@link ElementType}), and Cobblemon's {@link ElementalType}.
 */
public final class ElementTypeBridge {

    private ElementTypeBridge() {
    }

    public static CalcElementType fromCobblemon(ElementalType type) {
        if (type == null) {
            return null;
        }
        String name = type.getName();
        if (name == null || name.isBlank()) {
            return null;
        }
        try {
            return CalcElementType.fromId(name.trim().toLowerCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    public static CalcElementType fromLegacy(ElementType elementType) {
        if (elementType == null) {
            return null;
        }
        return CalcElementType.fromId(elementType.name());
    }

    public static ElementType toLegacy(CalcElementType elementType) {
        if (elementType == null) {
            return null;
        }
        return ElementType.valueOf(elementType.name());
    }

    public static CalcPowerType fromLegacy(PowerType powerType) {
        if (powerType == null) {
            return null;
        }
        return CalcPowerType.fromId(powerType.name());
    }

    public static PowerType toLegacy(CalcPowerType powerType) {
        if (powerType == null) {
            return null;
        }
        return PowerType.valueOf(powerType.name());
    }
}
