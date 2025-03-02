package de.zeroskill.wtmi.util;

import de.zeroskill.wtmi.enums.ElementType;
import de.zeroskill.wtmi.enums.PowerType;

import java.util.HashMap;
import java.util.Map;

public class SandwichRecipePower {
    private final Map<String, Integer> powerLevels;

    public SandwichRecipePower(Map<String, Integer> powerLevels) {
        this.powerLevels = powerLevels;
    }

    // Helper method to get a specific power level
    public int getPowerLevel(PowerType powerType, ElementType elementType) {
        String key = powerType.name().toLowerCase() + "_" + elementType.name().toLowerCase();
        return powerLevels.getOrDefault(key, 0); // Return 0 if not found
    }
    public Map<String, Integer> getPowerLevels() {
        return powerLevels; // Directly return the map
    }

}