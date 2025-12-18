package de.zeroskill.wtmi.cobblemon.spawning.weights;

import com.cobblemon.mod.common.api.spawning.detail.SpawnDetail;
import com.cobblemon.mod.common.api.types.ElementalType;

import java.util.*;

public final class EncounterWeigher {

    /**
     * Groups by ElementalType using SpawnDetail.labels (showdownId strings).
     * Then distributes target shares exactly.
     *
     * Returns normalized weights map (sum=1.0).
     */
    public static Map<SpawnDetail, Double> applyEncounterWeights(
            List<SpawnDetail> contextualPool,
            EncounterTypeWeightState typeWeightState
    ) {
        if (contextualPool == null || contextualPool.isEmpty()) return Map.of();
        if (typeWeightState == null || typeWeightState.weights().isEmpty()) {
            return normalizeByOriginalWeight(contextualPool);
        }

        // 1) group by type signature (labels)
        // A detail can have multiple labels (dual types) -> we treat it as belonging to multiple groups by SV-style "matches any".
        // To keep distribution exact, we split that spawn's base weight evenly across its matched groups for aggregation,
        // then later rebuild per-detail weights by the same split rule.
        Map<ElementalType, List<SpawnDetail>> group = new EnumMap<>(ElementalType.class);

        for (SpawnDetail d : contextualPool) {
            Set<ElementalType> matched = matchTypesFromLabels(d.getLabels());
            if (matched.isEmpty()) continue;

            for (ElementalType t : matched) {
                group.computeIfAbsent(t, k -> new ArrayList<>()).add(d);
            }
        }

        // If none matched, fallback
        if (group.isEmpty()) return normalizeByOriginalWeight(contextualPool);

        // 2) compute base sums per group (using original weight, split across matched groups)
        Map<ElementalType, Double> baseSum = new EnumMap<>(ElementalType.class);
        Map<SpawnDetail, Set<ElementalType>> detailTypes = new HashMap<>();

        for (SpawnDetail d : contextualPool) {
            Set<ElementalType> matched = matchTypesFromLabels(d.getLabels());
            if (matched.isEmpty()) continue;
            detailTypes.put(d, matched);

            double share = 1.0 / matched.size();
            double w = Math.max(0.0, d.getWeight());
            for (ElementalType t : matched) {
                baseSum.put(t, baseSum.getOrDefault(t, 0.0) + w * share);
            }
        }

        // 3) compute target shares only for types that exist in current pool
        // exact SV behavior: if requested type not present, we redistribute its share proportionally to existing boosted types? (or drop)
        // We'll "drop missing types" and renormalize remaining targets.
        Map<ElementalType, Double> target = new EnumMap<>(ElementalType.class);
        for (var e : typeWeightState.weights().entrySet()) {
            if (baseSum.getOrDefault(e.getKey(), 0.0) > 0.0) {
                target.put(e.getKey(), e.getValue());
            }
        }
        if (target.isEmpty()) return normalizeByOriginalWeight(contextualPool);

        double tSum = target.values().stream().mapToDouble(Double::doubleValue).sum();
        for (var k : new ArrayList<>(target.keySet())) target.put(k, target.get(k) / tSum);

        // 4) scale each group to hit exact target
        Map<ElementalType, Double> multiplier = new EnumMap<>(ElementalType.class);
        for (var e : target.entrySet()) {
            double base = baseSum.getOrDefault(e.getKey(), 0.0);
            if (base <= 0) continue;
            multiplier.put(e.getKey(), e.getValue() / base);
        }

        // 5) rebuild per-detail weights (sum=1.0)
        Map<SpawnDetail, Double> out = new HashMap<>();
        double total = 0.0;

        for (SpawnDetail d : contextualPool) {
            Set<ElementalType> types = detailTypes.get(d);
            if (types == null || types.isEmpty()) continue;

            double baseW = Math.max(0.0, d.getWeight());
            double split = 1.0 / types.size();

            double newW = 0.0;
            for (ElementalType t : types) {
                Double m = multiplier.get(t);
                if (m != null) newW += baseW * split * m;
            }

            if (newW > 0) {
                out.put(d, newW);
                total += newW;
            }
        }

        if (total <= 0) return Map.of();

        // normalize to sum=1
        for (var e : new ArrayList<>(out.entrySet())) {
            out.put(e.getKey(), e.getValue() / total);
        }

        return Collections.unmodifiableMap(out);
    }

    private static Map<SpawnDetail, Double> normalizeByOriginalWeight(List<SpawnDetail> pool) {
        Map<SpawnDetail, Double> out = new HashMap<>();
        double sum = 0.0;
        for (SpawnDetail d : pool) {
            double w = Math.max(0.0, d.getWeight());
            if (w <= 0) continue;
            out.put(d, w);
            sum += w;
        }
        if (sum <= 0) return Map.of();
        for (var e : new ArrayList<>(out.entrySet())) out.put(e.getKey(), e.getValue() / sum);
        return Collections.unmodifiableMap(out);
    }

    /**
     * labels contain showdown type ids from PokemonSpawnDetail.autoLabel: e.g. "dragon", "water"
     */
    private static Set<ElementalType> matchTypesFromLabels(List<String> labels) {
        if (labels == null || labels.isEmpty()) return Set.of();
        Set<ElementalType> out = EnumSet.noneOf(ElementalType.class);

        for (String l : labels) {
            ElementalType t = ElementalType.get(l); // Cobblemon registry helper (exists in API)
            if (t != null) out.add(t);
        }
        return out;
    }
}
