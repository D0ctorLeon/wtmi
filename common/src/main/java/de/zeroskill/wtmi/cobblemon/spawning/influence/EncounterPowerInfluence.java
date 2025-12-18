package de.zeroskill.wtmi.cobblemon.spawning.influence;

import com.cobblemon.mod.common.api.spawning.detail.SpawnDetail;
import com.cobblemon.mod.common.api.spawning.influence.SpawningInfluence;
import com.cobblemon.mod.common.api.spawning.position.SpawnablePosition;
import com.cobblemon.mod.common.api.types.ElementalType;
import de.zeroskill.wtmi.enums.PowerType;
import de.zeroskill.wtmi.statuseffect.SandwichPowerEffect;
import de.zeroskill.wtmi.util.SpawnDetailMatcher;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.server.network.ServerPlayerEntity;
import org.jetbrains.annotations.NotNull;

public class EncounterPowerInfluence implements SpawningInfluence {

    private final ServerPlayerEntity player;

    public EncounterPowerInfluence(ServerPlayerEntity player) {
        this.player = player;
    }

    @Override
    public boolean affectSpawnable(@NotNull SpawnDetail detail, @NotNull SpawnablePosition pos) {
        StatusEffectInstance instance = player.getStatusEffects().stream()
                .filter(e -> e.getEffectType() instanceof SandwichPowerEffect)
                .filter(e -> ((SandwichPowerEffect) e.getEffectType()).getPowerType() == PowerType.ENCOUNTER_POWER)
                .findFirst()
                .orElse(null);

        if (instance == null) return true;

        SandwichPowerEffect effect = (SandwichPowerEffect) instance.getEffectType();
        ElementalType boostedType = effect.getElementalType();
        int level = instance.getAmplifier() + 1;

        if (level == 3) {
            // HARD FILTER
            return SpawnDetailMatcher.matchesType(detail, boostedType);
        }

        return true;
    }

    @Override
    public float affectWeight(@NotNull SpawnDetail detail, @NotNull SpawnablePosition pos, float weight) {
        StatusEffectInstance instance = player.getStatusEffects().stream()
                .filter(e -> e.getEffectType() instanceof SandwichPowerEffect)
                .filter(e -> ((SandwichPowerEffect) e.getEffectType()).getPowerType() == PowerType.ENCOUNTER_POWER)
                .findFirst()
                .orElse(null);

        if (instance == null) return weight;

        SandwichPowerEffect effect = (SandwichPowerEffect) instance.getEffectType();
        ElementalType boostedType = effect.getElementalType();
        int level = instance.getAmplifier() + 1;

        if (!SpawnDetailMatcher.matchesType(detail, boostedType))
            return weight;

        return switch (level) {
            case 1 -> weight * 1.5f;  // 50%
            case 2 -> weight * 2.5f;  // 150%
            default -> weight;
        };
    }
}
