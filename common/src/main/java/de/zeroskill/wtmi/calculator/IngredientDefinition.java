package de.zeroskill.wtmi.calculator;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable definition of a sandwich filling (ingredient).
 * All flavor, power, and type values are PER PIECE (matching Scarlet/Violet).
 */
public final class IngredientDefinition {
    private final String id;
    private final String itemId;
    private final String itemTag;
    private final int defaultPieces;
    private final Map<CalcFlavor, Integer> flavors;
    private final Map<CalcPowerType, Integer> powers;
    private final Map<CalcElementType, Integer> types;

    public IngredientDefinition(
            String id,
            String itemId,
            String itemTag,
            int defaultPieces,
            Map<CalcFlavor, Integer> flavors,
            Map<CalcPowerType, Integer> powers,
            Map<CalcElementType, Integer> types
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.itemId = itemId;
        this.itemTag = itemTag;
        if ((itemId == null || itemId.isBlank()) && (itemTag == null || itemTag.isBlank())) {
            throw new IllegalArgumentException("Ingredient " + id + " must specify itemId or itemTag");
        }
        if (defaultPieces <= 0) {
            throw new IllegalArgumentException("Ingredient " + id + " defaultPieces must be > 0, got " + defaultPieces);
        }
        this.defaultPieces = defaultPieces;
        this.flavors = copyEnumMap(CalcFlavor.class, flavors);
        this.powers = copyEnumMap(CalcPowerType.class, powers);
        this.types = copyEnumMap(CalcElementType.class, types);
    }

    public String id() {
        return id;
    }

    public String itemId() {
        return itemId;
    }

    public String itemTag() {
        return itemTag;
    }

    public int defaultPieces() {
        return defaultPieces;
    }

    public Map<CalcFlavor, Integer> flavors() {
        return flavors;
    }

    public Map<CalcPowerType, Integer> powers() {
        return powers;
    }

    public Map<CalcElementType, Integer> types() {
        return types;
    }

    public int flavorValue(CalcFlavor flavor) {
        return flavors.getOrDefault(flavor, 0);
    }

    public int powerValue(CalcPowerType power) {
        return powers.getOrDefault(power, 0);
    }

    public int typeValue(CalcElementType type) {
        return types.getOrDefault(type, 0);
    }

    private static <K extends Enum<K>> Map<K, Integer> copyEnumMap(Class<K> enumClass, Map<K, Integer> source) {
        EnumMap<K, Integer> copy = new EnumMap<>(enumClass);
        if (source != null) {
            for (Map.Entry<K, Integer> entry : source.entrySet()) {
                if (entry.getKey() != null && entry.getValue() != null) {
                    copy.put(entry.getKey(), entry.getValue());
                }
            }
        }
        return Collections.unmodifiableMap(copy);
    }
}
