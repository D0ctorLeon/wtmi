package de.zeroskill.wtmi.cobblemon.spawning.influence;

import com.cobblemon.mod.common.api.spawning.detail.SpawnDetail;
import com.cobblemon.mod.common.api.spawning.influence.SpawningInfluence;
import com.cobblemon.mod.common.api.spawning.position.SpawnablePosition;
import com.cobblemon.mod.common.api.types.ElementalType;
import de.zeroskill.wtmi.util.SpawnDetailMatcher;
import org.jetbrains.annotations.NotNull;

public class EncounterStateInfluence implements SpawningInfluence {

    private final ElementalType targetType;
    private final float multiplier;

    public EncounterStateInfluence(ElementalType targetType, int level) {
        this.targetType = targetType;
        // Deine Logik für die Multiplikatoren:
        if (level == 1) {
            this.multiplier = 1.5f; // Level 1 (Sandwich Logik)
        } else if (level == 2) {
            this.multiplier = 2.0f; // Level 2
        } else {
            // Fallback oder höhere Level
            this.multiplier = 2.0f + (level - 2) * 0.5f;
        }
    }

    @Override
    public boolean isExpired() {
        // Wird extern vom Manager entfernt, wenn der Effekt abläuft
        return false;
    }

    @Override
    public float affectWeight(@NotNull SpawnDetail detail, @NotNull SpawnablePosition spawnablePosition, float weight) {
        // Nutzung der Helper-Klasse für sauberen Code
        if (SpawnDetailMatcher.matchesType(detail, targetType)) {
            return weight * multiplier;
        }
        return weight;
    }

    // Für Identifikationszwecke im Manager
    public ElementalType getTargetType() {
        return targetType;
    }
}