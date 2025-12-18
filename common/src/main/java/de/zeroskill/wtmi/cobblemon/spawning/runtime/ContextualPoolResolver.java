package de.zeroskill.wtmi.cobblemon.spawning.runtime;

import com.cobblemon.mod.common.api.spawning.SpawnBucket;
import com.cobblemon.mod.common.api.spawning.detail.SpawnDetail;
import com.cobblemon.mod.common.api.spawning.position.SpawnablePosition;
import com.cobblemon.mod.common.api.spawning.position.SpawnablePositionType;
import com.cobblemon.mod.common.api.spawning.spawner.Spawner;
import de.zeroskill.wtmi.cobblemon.spawning.precalc.WtmiBasePools;
import net.minecraft.util.Identifier;

import java.util.*;

public final class ContextualPoolResolver {

    /**
     * Equivalent semantics to original matching:
     * - pick base list by biome/bucket/type
     * - then run isSatisfiedBy(position) for dynamic checks
     */
    public static List<SpawnDetail> resolveContextualPool(
            WtmiBasePools basePools,
            Spawner spawner,
            SpawnBucket bucket,
            List<? extends SpawnablePosition> contexts
    ) {
        if (contexts == null || contexts.isEmpty()) return List.of();

        List<SpawnDetail> out = new ArrayList<>();

        for (SpawnablePosition pos : contexts) {
            Identifier biome = pos.getBiomeHolder().getKey().map(k -> k.getValue()).orElse(null);
            if (biome == null) continue;

            SpawnablePositionType<?> type = SpawnablePosition.Companion.getByClass(pos);
            if (type == null) continue;

            List<SpawnDetail> base = basePools.get(biome, bucket, type);
            if (base.isEmpty()) continue;

            // Dynamic validity
            for (SpawnDetail d : base) {
                if (d.isSatisfiedBy(pos)) {
                    out.add(d);
                }
            }
        }

        return out;
    }
}
