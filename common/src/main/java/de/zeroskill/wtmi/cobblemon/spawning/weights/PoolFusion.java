package de.zeroskill.wtmi.cobblemon.spawning.weights;

import com.cobblemon.mod.common.api.spawning.detail.SpawnDetail;

import java.util.*;

public final class PoolFusion {

    /**
     * weighted mean fusion:
     * each pool is assumed normalized (sum=1).
     * result = sum_i (alpha_i * pool_i) then normalize.
     */
    public static Map<SpawnDetail, Double> fuseAdditionalEffects(
            Map<SpawnDetail, Double> baseWeightedPool,
            Map<Map<SpawnDetail, Double>, Double> additionalEffectPools
    ) {
        Map<SpawnDetail, Double> out = new HashMap<>();

        if (baseWeightedPool != null) {
            for (var e : baseWeightedPool.entrySet()) {
                out.merge(e.getKey(), e.getValue(), Double::sum);
            }
        }

        if (additionalEffectPools != null) {
            for (var entry : additionalEffectPools.entrySet()) {
                Map<SpawnDetail, Double> pool = entry.getKey();
                double alpha = entry.getValue() == null ? 0.0 : entry.getValue();
                if (pool == null || pool.isEmpty() || alpha <= 0) continue;

                for (var e : pool.entrySet()) {
                    out.merge(e.getKey(), e.getValue() * alpha, Double::sum);
                }
            }
        }

        // normalize
        double sum = out.values().stream().mapToDouble(Double::doubleValue).sum();
        if (sum <= 0) return Map.of();

        for (var k : new ArrayList<>(out.keySet())) out.put(k, out.get(k) / sum);
        return Collections.unmodifiableMap(out);
    }
}
