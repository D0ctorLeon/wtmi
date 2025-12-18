package de.zeroskill.wtmi.cobblemon.spawning.selection;

import com.cobblemon.mod.common.api.spawning.SpawnBucket;
import com.cobblemon.mod.common.api.spawning.detail.SpawnAction;
import com.cobblemon.mod.common.api.spawning.detail.SpawnDetail;
import com.cobblemon.mod.common.api.spawning.position.SpawnablePosition;
import com.cobblemon.mod.common.api.spawning.selection.SpawnSelectionData;
import com.cobblemon.mod.common.api.spawning.selection.SpawningSelector;
import com.cobblemon.mod.common.api.spawning.spawner.Spawner;
import com.cobblemon.mod.common.api.types.ElementalType;
import de.zeroskill.wtmi.util.SpawnDetailMatcher;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TypeEncounterSelector implements SpawningSelector<SpawnSelectionData> {

    private final SpawningSelector<?> parentSelector;
    private final ElementalType targetType;

    public TypeEncounterSelector(SpawningSelector<?> parentSelector, ElementalType targetType) {
        this.parentSelector = parentSelector;
        this.targetType = targetType;
    }

    @Override
    @NotNull
    public SpawnSelectionData getSelectionData(@NotNull Spawner spawner, @NotNull SpawnBucket bucket, @NotNull List<? extends SpawnablePosition> spawnablePositions) {
        // 1. Originaldaten holen
        @SuppressWarnings("unchecked")
        SpawnSelectionData data = ((SpawningSelector<SpawnSelectionData>) parentSelector).getSelectionData(spawner, bucket, spawnablePositions);

        // 2. Tatsächliche Spawns filtern (für das eigentliche Spawning)
        data.removeSpawnDetails(detail -> {
            if (SpawnDetailMatcher.matchesType(detail, targetType)) {
                return false; // Behalten
            }
            return true; // Entfernen
        });

        return data;
    }

    @Override
    @Nullable
    public SpawnAction<?> selectSpawnAction(@NotNull Spawner spawner, @NotNull SpawnBucket bucket, @NotNull SpawnSelectionData selectionData) {
        return ((SpawningSelector<SpawnSelectionData>) parentSelector).selectSpawnAction(spawner, bucket, selectionData);
    }

    /**
     * WICHTIG: Diese Methode wird von /checkspawns aufgerufen.
     * Wir müssen auch hier filtern, damit der Befehl die Wahrheit anzeigt.
     */
    @Override
    @NotNull
    public Map<SpawnDetail, Float> getTotalWeights(@NotNull Spawner spawner, @NotNull SpawnBucket bucket, @NotNull List<? extends SpawnablePosition> spawnablePositions) {
        // 1. Die originalen Gewichte aller möglichen Spawns holen
        Map<SpawnDetail, Float> originalWeights = ((SpawningSelector<SpawnSelectionData>) parentSelector).getTotalWeights(spawner, bucket, spawnablePositions);

        // 2. Eine kopierbare Map erstellen (um ImmutableMap Fehler zu vermeiden)
        Map<SpawnDetail, Float> filteredWeights = new HashMap<>(originalWeights);

        // 3. Alles aus der Map entfernen, was nicht dem Typ entspricht
        filteredWeights.keySet().removeIf(detail -> !SpawnDetailMatcher.matchesType(detail, targetType));

        return filteredWeights;
    }

    public SpawningSelector<?> getParentSelector() {
        return parentSelector;
    }
}