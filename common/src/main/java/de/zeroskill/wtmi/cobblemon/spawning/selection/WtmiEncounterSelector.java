package de.zeroskill.wtmi.cobblemon.spawning.selection;

import com.cobblemon.mod.common.api.spawning.SpawnBucket;
import com.cobblemon.mod.common.api.spawning.detail.SpawnAction;
import com.cobblemon.mod.common.api.spawning.detail.SpawnDetail;
import com.cobblemon.mod.common.api.spawning.position.SpawnablePosition;
import com.cobblemon.mod.common.api.spawning.selection.SpawnSelectionData;
import com.cobblemon.mod.common.api.spawning.selection.SpawningSelector;
import com.cobblemon.mod.common.api.spawning.spawner.Spawner;
import de.zeroskill.wtmi.cobblemon.spawning.precalc.WtmiBasePools;
import de.zeroskill.wtmi.cobblemon.spawning.runtime.ContextualPoolResolver;
import de.zeroskill.wtmi.cobblemon.spawning.runtime.WeightedPoolSelection;
import de.zeroskill.wtmi.cobblemon.spawning.weights.EncounterTypeWeightState;
import de.zeroskill.wtmi.cobblemon.spawning.weights.EncounterWeigher;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public final class WtmiEncounterSelector implements SpawningSelector<SpawnSelectionData> {

    private final WtmiBasePools basePools;
    private final EncounterTypeWeightState weightState;

    public WtmiEncounterSelector(WtmiBasePools basePools, EncounterTypeWeightState weightState) {
        this.basePools = basePools;
        this.weightState = weightState;
    }

    @Override
    public @NotNull List<SpawnAction<?>> select(@NotNull Spawner spawner, @NotNull SpawnBucket bucket, @NotNull List<? extends SpawnablePosition> spawnablePositions, int maxSpawns) {
        return SpawnSelectionData.Companion.getEMPTY().getSpawnActions();
    }

    @Override
    public SpawnAction<?> selectSpawnAction(Spawner spawner, SpawnBucket bucket, SpawnSelectionData selectionData) {
        // Cobblemon calls this repeatedly, but we need a position context.
        // Therefore, we rely on getTotalWeights/getProbabilities for checkspawn,
        // and selection for real spawns should be used via selector.select(...) where positions are known.
        return null;
    }

    @Override
    public @NotNull Map<SpawnDetail, Float> getProbabilities(@NotNull Spawner spawner, @NotNull SpawnBucket bucket, @NotNull List<? extends SpawnablePosition> spawnablePositions) {
        List<SpawnDetail> contextual = ContextualPoolResolver.resolveContextualPool(basePools, spawner, bucket, spawnablePositions);
        Map<SpawnDetail, Double> weighted = EncounterWeigher.applyEncounterWeights(contextual, weightState);

        Map<SpawnDetail, Float> out = new HashMap<>();
        for (var e : weighted.entrySet()) out.put(e.getKey(), e.getValue().floatValue());
        return out;
    }

    /**
     * Helper for real spawn selection at a single position (used by your spawner-run integration if needed).
     */
    public SpawnAction<?> selectOne(Spawner spawner, SpawnBucket bucket, SpawnablePosition position, SpawnSelectionData selectionData) {
        List<SpawnDetail> contextual = ContextualPoolResolver.resolveContextualPool(basePools, spawner, bucket, List.of(position));
        Map<SpawnDetail, Double> weighted = EncounterWeigher.applyEncounterWeights(contextual, weightState);
        return WeightedPoolSelection.selectSpawnActionFromPool(weighted, spawner, bucket, position, selectionData);
    }

}
