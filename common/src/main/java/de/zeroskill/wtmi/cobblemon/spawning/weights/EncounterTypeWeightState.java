package de.zeroskill.wtmi.cobblemon.spawning.weights;

import com.cobblemon.mod.common.api.types.ElementalType;

import java.util.*;

public final class EncounterTypeWeightState {

    // normalized to sum=1.0
    private final EnumMap<ElementalType, Double> weights;

    public EncounterTypeWeightState(EnumMap<ElementalType, Double> weights) {
        this.weights = weights;
    }

    public Map<ElementalType, Double> weights() {
        return Collections.unmodifiableMap(weights);
    }

    public double get(ElementalType type) {
        return weights.getOrDefault(type, 0.0);
    }

    /**
     * activeEncounterEffects: type -> level (1..3)
     * target share: 0.5 / 0.75 / 1.0
     *
     * Deterministic multi-type combination:
     * - convert each effect to a "priority demand" p
     * - allocate demanded mass first, then distribute remaining equally over involved types.
     */
    public static EncounterTypeWeightState buildTypeWeightState(Map<ElementalType, Integer> activeEncounterEffects) {
        if (activeEncounterEffects == null || activeEncounterEffects.isEmpty()) {
            return new EncounterTypeWeightState(new EnumMap<>(ElementalType.class));
        }

        // Convert to demands
        record Demand(ElementalType type, double p) {}
        List<Demand> demands = new ArrayList<>();

        for (var e : activeEncounterEffects.entrySet()) {
            int lvl = Math.max(1, Math.min(3, e.getValue()));
            double p = (lvl == 1) ? 0.50 : (lvl == 2) ? 0.75 : 1.0;
            demands.add(new Demand(e.getKey(), p));
        }

        // Deterministic order (stable)
        demands.sort(Comparator.comparing(d -> d.type.getName())); // ElementalType name is stable in Cobblemon

        // If any 100% exists: split among all level-3 types equally (SV-like: hard override)
        List<Demand> lvl3 = demands.stream().filter(d -> d.p >= 0.999).toList();
        EnumMap<ElementalType, Double> out = new EnumMap<>(ElementalType.class);

        if (!lvl3.isEmpty()) {
            double share = 1.0 / lvl3.size();
            for (Demand d : lvl3) out.put(d.type, share);
            return new EncounterTypeWeightState(out);
        }

        // Combine level1/2 deterministically:
        // 1) compute demanded mass = sum(p_i)
        // 2) if sum <= 1, allocate exact p_i then distribute leftover equally among involved types
        // 3) if sum > 1, normalize demands proportionally (still deterministic)
        double sum = demands.stream().mapToDouble(Demand::p).sum();

        if (sum <= 1.0) {
            double leftover = 1.0 - sum;
            double extraEach = leftover / demands.size();
            for (Demand d : demands) out.put(d.type, d.p + extraEach);
        } else {
            for (Demand d : demands) out.put(d.type, d.p / sum);
        }

        // normalize again to avoid floating drift
        double norm = out.values().stream().mapToDouble(Double::doubleValue).sum();
        if (norm > 0) {
            for (var k : new ArrayList<>(out.keySet())) out.put(k, out.get(k) / norm);
        }

        return new EncounterTypeWeightState(out);
    }
}
