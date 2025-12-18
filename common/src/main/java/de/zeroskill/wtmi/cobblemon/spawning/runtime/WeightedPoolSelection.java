package de.zeroskill.wtmi.cobblemon.spawning.runtime;

import com.cobblemon.mod.common.api.spawning.SpawnBucket;
import com.cobblemon.mod.common.api.spawning.detail.SpawnAction;
import com.cobblemon.mod.common.api.spawning.detail.SpawnDetail;
import com.cobblemon.mod.common.api.spawning.position.SpawnablePosition;
import com.cobblemon.mod.common.api.spawning.selection.SpawnSelectionData;
import com.cobblemon.mod.common.api.spawning.spawner.Spawner;

import java.util.*;

public final class WeightedPoolSelection {

    public static SpawnAction<?> selectSpawnActionFromPool(
            Map<SpawnDetail, Double> weightedPool,
            Spawner spawner,
            SpawnBucket bucket,
            SpawnablePosition position,
            SpawnSelectionData selectionData
    ) {
        if (weightedPool == null || weightedPool.isEmpty()) return null;

        double r = spawner.getRandom().nextDouble(); // Cobblemon spawner random
        double acc = 0.0;

        for (var e : weightedPool.entrySet()) {
            acc += e.getValue();
            if (acc >= r) {
                return e.getKey().choose(position, bucket, selectionData);
            }
        }

        // fallback: last entry
        SpawnDetail last = weightedPool.keySet().iterator().next();
        return last.choose(position, bucket, selectionData);
    }
}
