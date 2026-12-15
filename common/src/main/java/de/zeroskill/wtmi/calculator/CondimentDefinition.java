package de.zeroskill.wtmi.calculator;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable definition of a sandwich condiment.
 * All flavor, power, and type values are PER SERVING (matching Scarlet/Violet).
 */
public final class CondimentDefinition {
    private final String id;
    private final String itemId;
    private final String itemTag;
    private final boolean herba;
    private final Map<CalcFlavor, Integer> flavors;
    private final Map<CalcPowerType, Integer> powers;
    private final Map<CalcElementType, Integer> types;

    public CondimentDefinition(
            String id,
            String itemId,
            String itemTag,
            boolean herba,
            Map<CalcFlavor, Integer> flavors,
            Map<CalcPowerType, Integer> powers,
            Map<CalcElementType, Integer> types
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.itemId = itemId;
        this.itemTag = itemTag;
        if ((itemId == null || itemId.isBlank()) && (itemTag == null || itemTag.isBlank())) {
            throw new IllegalArgumentException("Condiment " + id + " must specify itemId or itemTag");
        }
        this.herba = herba;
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

    public boolean isHerba() {
        return herba;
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
