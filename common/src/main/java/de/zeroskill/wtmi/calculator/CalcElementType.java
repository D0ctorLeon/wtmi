package de.zeroskill.wtmi.calculator;

import java.util.Locale;

/**
 * Pure Java-17 elemental type enum in canonical Scarlet/Violet tie-break order:
 * Normal > Fighting > Flying > Poison > Ground > Rock > Bug > Ghost > Steel >
 * Fire > Water > Grass > Electric > Psychic > Ice > Dragon > Dark > Fairy.
 */
public enum CalcElementType {
    NORMAL("normal"),
    FIGHTING("fighting"),
    FLYING("flying"),
    POISON("poison"),
    GROUND("ground"),
    ROCK("rock"),
    BUG("bug"),
    GHOST("ghost"),
    STEEL("steel"),
    FIRE("fire"),
    WATER("water"),
    GRASS("grass"),
    ELECTRIC("electric"),
    PSYCHIC("psychic"),
    ICE("ice"),
    DRAGON("dragon"),
    DARK("dark"),
    FAIRY("fairy");

    private final String id;

    CalcElementType(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static CalcElementType fromId(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Element type id must not be blank");
        }
        String normalized = raw.trim().toLowerCase(Locale.ROOT);
        for (CalcElementType type : values()) {
            if (type.id.equals(normalized) || type.name().equalsIgnoreCase(normalized)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown element type: " + raw);
    }
}
