package de.zeroskill.wtmi.calculator;

import java.util.Locale;

/**
 * Pure Java-17 meal power enum in canonical Scarlet/Violet tie-break order:
 * Egg > Catching > Exp. Point > Item Drop > Raid > Sparkling > Title > Humungo > Teensy > Encounter.
 */
public enum CalcPowerType {
    EGG_POWER("egg_power", true),
    CATCHING_POWER("catching_power", false),
    EXP_POINT_POWER("exp_point_power", false),
    ITEM_DROP_POWER("item_drop_power", false),
    RAID_POWER("raid_power", false),
    SPARKLING_POWER("sparkling_power", false),
    TITLE_POWER("title_power", false),
    HUMUNGO_POWER("humungo_power", false),
    TEENSY_POWER("teensy_power", false),
    ENCOUNTER_POWER("encounter_power", false);

    private final String id;
    private final boolean typeless;

    CalcPowerType(String id, boolean typeless) {
        this.id = id;
        this.typeless = typeless;
    }

    public String id() {
        return id;
    }

    public boolean isTypeless() {
        return typeless;
    }

    public static CalcPowerType fromId(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Power type id must not be blank");
        }
        String normalized = raw.trim().toLowerCase(Locale.ROOT);
        switch (normalized) {
            case "egg":
            case "egg_power":
                return EGG_POWER;
            case "catch":
            case "catching":
            case "catching_power":
                return CATCHING_POWER;
            case "exp":
            case "exp_point":
            case "exp_point_power":
                return EXP_POINT_POWER;
            case "item":
            case "item_drop":
            case "item_drop_power":
                return ITEM_DROP_POWER;
            case "raid":
            case "raid_power":
                return RAID_POWER;
            case "sparkling":
            case "sparkling_power":
                return SPARKLING_POWER;
            case "title":
            case "title_power":
                return TITLE_POWER;
            case "humungo":
            case "humungo_power":
                return HUMUNGO_POWER;
            case "teensy":
            case "teensy_power":
                return TEENSY_POWER;
            case "encounter":
            case "encounter_power":
                return ENCOUNTER_POWER;
            default:
                throw new IllegalArgumentException("Unknown power type: " + raw);
        }
    }
}
