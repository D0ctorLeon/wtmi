package de.zeroskill.wtmi.util;

import com.cobblemon.mod.common.api.types.ElementalType;
import de.zeroskill.wtmi.enums.PowerType;
import de.zeroskill.wtmi.statuseffect.SandwichPowerEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;

public class SandwichPowerUtils {

    /**
     * Checks if a player has a specific Sandwich Power active for the given Pokemon types.
     * @return The Power Level (1-3), or 0 if inactive.
     */
    public static int getPowerLevel(PlayerEntity player, PowerType powerType, ElementalType primary, ElementalType secondary) {
        if (player == null) return 0;

        for (StatusEffectInstance instance : player.getStatusEffects()) {
            // Check if the effect is our custom SandwichPowerEffect
            if (instance.getEffectType().value() instanceof SandwichPowerEffect effect) {
                if (effect.getPowerType() == powerType) {
                    ElementalType effectType = effect.getElementalType();
                    // Check type match (Primary OR Secondary)
                    if (effectType == primary || (secondary != null && effectType == secondary)) {
                        // Level is Amplifier + 1 (Amplifier 0 = Level 1)
                        return instance.getAmplifier() + 1;
                    }
                }
            }
        }
        return 0;
    }
}