package de.zeroskill.wtmi.cobblemon.spawning.selection;

import com.cobblemon.mod.common.api.spawning.SpawnBucket;
import com.cobblemon.mod.common.api.spawning.detail.SpawnAction;
import com.cobblemon.mod.common.api.spawning.detail.SpawnDetail;
import com.cobblemon.mod.common.api.spawning.position.SpawnablePosition;
import com.cobblemon.mod.common.api.spawning.selection.FlatSpawnablePositionWeightedSelector;
import com.cobblemon.mod.common.api.spawning.spawner.Spawner;
import com.cobblemon.mod.common.api.types.ElementalType;
import de.zeroskill.wtmi.util.SpawnDetailMatcher;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;

public class EncounterPowerSelector extends FlatSpawnablePositionWeightedSelector {

    private final ElementalType boostedType;
    private final int level; // 1 = +50%, 2 = +75%, 3 = 100%

    public EncounterPowerSelector(ElementalType boostedType, int level) {
        this.boostedType = boostedType;
        this.level = level;
    }

    @Override
    public @NotNull SeparatedSelectionData getSelectionData(
            @NotNull Spawner spawner,
            @NotNull SpawnBucket bucket,
            @NotNull List<? extends SpawnablePosition> spawnablePositions
    ) {
        SeparatedSelectionData data = super.getSelectionData(spawner, bucket, spawnablePositions);

        // LEVEL 3 → 100% Filter
        if (level == 3) {
            data.removeSpawnDetails(detail -> !SpawnDetailMatcher.matchesType(detail, boostedType));
        }

        return data;
    }

    @Override
    public @NotNull Map<SpawnDetail, Float> getTotalWeights(
            @NotNull Spawner spawner,
            @NotNull SpawnBucket bucket,
            @NotNull List<? extends SpawnablePosition> spawnablePositions
    ) {
        Map<SpawnDetail, Float> weights = super.getTotalWeights(spawner, bucket, spawnablePositions);

        if (weights.isEmpty()) return weights;

        // -------- LEVEL 3: Hard Filter --------
        if (level == 3) {
            weights.entrySet().removeIf(e -> !SpawnDetailMatcher.matchesType(e.getKey(), boostedType));
            return weights;
        }

        // -------- LEVEL 1 & 2: SV Style Multipliers --------
        float target = (level == 1 ? 0.50f : 0.75f);

        float sumTarget = 0;
        float sumOther = 0;
        for (var e : weights.entrySet()) {
            if (SpawnDetailMatcher.matchesType(e.getKey(), boostedType))
                sumTarget += e.getValue();
            else
                sumOther += e.getValue();
        }

        if (sumTarget <= 0) return weights; // nothing to boost

        float currentRatio = sumTarget / (sumTarget + sumOther);
        if (currentRatio >= target) return weights;

        float multiplier = (sumOther * target) / (sumTarget * (1f - target));

        for (var e : weights.entrySet()) {
            if (SpawnDetailMatcher.matchesType(e.getKey(), boostedType)) {
                e.setValue(e.getValue() * multiplier);
            }
        }

        return weights;
    }

    @Override
    public SpawnAction<?> selectSpawnAction(
            @NotNull Spawner spawner,
            @NotNull SpawnBucket bucket,
            @NotNull SeparatedSelectionData selectionData
    ) {

        // LEVEL 3 → Already filtered → default select
        if (level == 3) {
            return super.selectSpawnAction(spawner, bucket, selectionData);
        }

        // LEVEL 1 & 2 → boost position weights before selection
        float boostFactor = (level == 1 ? 1.50f : 1.75f);

        for (var entry : selectionData.getSpawnablePositionTypeToSpawns().entrySet()) {

            var posData = entry.getValue();

            for (var infoEntry : posData.getSpawnToSpawnablePosition().entrySet()) {

                SpawnDetail detail = infoEntry.getKey();
                SelectingSpawnInformation info = infoEntry.getValue();

                if (!SpawnDetailMatcher.matchesType(detail, boostedType)) continue;

                for (var w : info.getSpawnablePositionWeights().entrySet()) {
                    w.setValue(w.getValue() * boostFactor);
                }

                info.setHighestWeight(
                        info.getSpawnablePositionWeights().values().stream()
                                .max(Float::compare)
                                .orElse(0f)
                );
            }
        }

        return super.selectSpawnAction(spawner, bucket, selectionData);
    }
}
