package de.zeroskill.wtmi.calculator;

import java.util.Locale;

/**
 * Pure Java-17 flavor enum in canonical Scarlet/Violet tie-break order:
 * Sweet > Salty > Sour > Bitter > Hot.
 */
public enum CalcFlavor {
    SWEET("sweet"),
    SALTY("salty"),
    SOUR("sour"),
    BITTER("bitter"),
    HOT("hot");

    private final String id;

    CalcFlavor(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static CalcFlavor fromId(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Flavor id must not be blank");
        }
        String normalized = raw.trim().toLowerCase(Locale.ROOT);
        if ("spicy".equals(normalized)) {
            return HOT;
        }
        for (CalcFlavor flavor : values()) {
            if (flavor.id.equals(normalized) || flavor.name().equalsIgnoreCase(normalized)) {
                return flavor;
            }
        }
        throw new IllegalArgumentException("Unknown flavor: " + raw);
    }
}
