package de.zeroskill.wtmi.statuseffect;

import com.cobblemon.mod.common.api.types.ElementalType;
import de.zeroskill.wtmi.enums.ElementType;
import de.zeroskill.wtmi.enums.PowerType;
import de.zeroskill.wtmi.meal.ActiveMealManager;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.AttributeContainer;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.server.network.ServerPlayerEntity;

public class SandwichPowerEffect extends StatusEffect {
    private final PowerType powerType;
    private final ElementType elementType;

    // Constructor
    public SandwichPowerEffect(PowerType powerType, ElementType elementType) {
        super(StatusEffectCategory.BENEFICIAL, getColorForElementType(elementType));
        this.powerType = powerType;
        this.elementType = elementType;
    }

    // Getter for PowerType
    public PowerType getPowerType() {
        return this.powerType;
    }

    // Getter for ElementType
    public ElementType getElementType() {
        return this.elementType;
    }

    // Getter for ElementalType associated with the ElementType
    public ElementalType getElementalType() {
        return this.elementType.getElementalType();
    }

    @Override
    public void onApplied(LivingEntity entity, AttributeContainer attributes, int amplifier) {
        super.onApplied(entity, attributes, amplifier);
        if (entity instanceof ServerPlayerEntity player && !ActiveMealManager.isSyncingHud()) {
            ActiveMealManager.onExternalEffectApplied(player, this, amplifier);
        }
    }

    @Override
    public void onRemoved(LivingEntity entity, AttributeContainer attributes, int amplifier) {
        super.onRemoved(entity, attributes, amplifier);
        if (entity instanceof ServerPlayerEntity player && !ActiveMealManager.isSyncingHud()) {
            ActiveMealManager.onExternalEffectRemoved(player, this);
        }
    }

    @Override
    public void applyUpdateEffect(LivingEntity entity, int amplifier) {
        // Active meal effects are driven by ActiveMealManager & Cobblemon hooks.
    }

    @Override
    public boolean isInstant() {
        return false; // The effect is not instant.
    }

    @Override
    public boolean canApplyUpdateEffect(int duration, int amplifier) {
        // This determines if the effect should be applied every tick, if it's not instant.
        return true;
    }


    // Utility method to get color based on the ElementType
    private static int getColorForElementType(ElementType elementType) {
        return switch (elementType) {
            case FIRE -> 0xFF4500; // Orange-Red
            case WATER -> 0x1E90FF; // Dodger Blue
            case GRASS -> 0x32CD32; // Lime Green
            case ELECTRIC -> 0xFFD700; // Gold
            case ICE -> 0xADD8E6; // Light Blue
            case FIGHTING -> 0x8B4513; // Saddle Brown
            case POISON -> 0x800080; // Purple
            case GROUND -> 0xDEB887; // Burly Wood
            case FLYING -> 0x87CEEB; // Sky Blue
            case PSYCHIC -> 0xFF69B4; // Hot Pink
            case BUG -> 0x7FFF00; // Chartreuse
            case ROCK -> 0xA9A9A9; // Dark Gray
            case GHOST -> 0x4B0082; // Indigo
            case DRAGON -> 0x8A2BE2; // Blue Violet
            case DARK -> 0x000000; // Black
            case STEEL -> 0xC0C0C0; // Silver
            case FAIRY -> 0xFFB6C1; // Light Pink
            case NORMAL -> 0xF5F5F5; // White Smoke
            default -> 0xFFFFFF; // Default color (White)
        };
    }
}