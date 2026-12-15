package de.zeroskill.wtmi.calculator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Immutable output of {@link SandwichCalculator}.
 */
public final class CalculatorResult {
    private final boolean valid;
    private final int stars;
    private final String matchedPresetId;
    private final String matchedPresetName;
    private final int matchedPresetNumber;
    private final int modelData;
    private final List<CalculatedPower> powers;
    private final Map<CalcFlavor, Integer> totalFlavors;
    private final Map<CalcPowerType, Integer> totalPowers;
    private final Map<CalcElementType, Integer> totalTypes;

    public CalculatorResult(
            boolean valid,
            int stars,
            String matchedPresetId,
            String matchedPresetName,
            int matchedPresetNumber,
            int modelData,
            List<CalculatedPower> powers,
            Map<CalcFlavor, Integer> totalFlavors,
            Map<CalcPowerType, Integer> totalPowers,
            Map<CalcElementType, Integer> totalTypes
    ) {
        this.valid = valid;
        this.stars = stars;
        this.matchedPresetId = matchedPresetId;
        this.matchedPresetName = matchedPresetName;
        this.matchedPresetNumber = matchedPresetNumber;
        this.modelData = modelData;
        this.powers = Collections.unmodifiableList(new ArrayList<>(powers));
        this.totalFlavors = Collections.unmodifiableMap(new EnumMap<>(totalFlavors));
        this.totalPowers = Collections.unmodifiableMap(new EnumMap<>(totalPowers));
        this.totalTypes = Collections.unmodifiableMap(new EnumMap<>(totalTypes));
    }

    public static CalculatorResult invalid() {
        EnumMap<CalcFlavor, Integer> f = new EnumMap<>(CalcFlavor.class);
        for (CalcFlavor fl : CalcFlavor.values()) f.put(fl, 0);
        EnumMap<CalcPowerType, Integer> p = new EnumMap<>(CalcPowerType.class);
        for (CalcPowerType pt : CalcPowerType.values()) p.put(pt, 0);
        EnumMap<CalcElementType, Integer> t = new EnumMap<>(CalcElementType.class);
        for (CalcElementType et : CalcElementType.values()) t.put(et, 0);
        return new CalculatorResult(false, 0, null, null, 0, 0, Collections.emptyList(), f, p, t);
    }

    public boolean isValid() {
        return valid;
    }

    public int stars() {
        return stars;
    }

    public Optional<String> matchedPresetId() {
        return Optional.ofNullable(matchedPresetId);
    }

    public Optional<String> matchedPresetName() {
        return Optional.ofNullable(matchedPresetName);
    }

    public int matchedPresetNumber() {
        return matchedPresetNumber;
    }

    public int modelData() {
        return modelData;
    }

    public List<CalculatedPower> powers() {
        return powers;
    }

    public Map<CalcFlavor, Integer> totalFlavors() {
        return totalFlavors;
    }

    public Map<CalcPowerType, Integer> totalPowers() {
        return totalPowers;
    }

    public Map<CalcElementType, Integer> totalTypes() {
        return totalTypes;
    }
}
