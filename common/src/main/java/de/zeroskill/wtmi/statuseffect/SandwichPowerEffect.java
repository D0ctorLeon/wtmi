package de.zeroskill.wtmi.statuseffect;

import com.cobblemon.mod.common.api.types.ElementalType;
import de.zeroskill.wtmi.enums.ElementType;
import de.zeroskill.wtmi.enums.PowerType;
import de.zeroskill.wtmi.util.EncounterPowerManager;
import net.minecraft.entity.LivingEntity;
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
    public void onApplied(LivingEntity entity, int amplifier) {
        super.onApplied(entity, amplifier);
        if (entity instanceof ServerPlayerEntity player && this.powerType == PowerType.ENCOUNTER_POWER) {
            EncounterPowerManager.scheduleRefresh(player);
        }
    }

    @Override
    public boolean applyUpdateEffect(LivingEntity entity, int amplifier) {
        // Apply effect logic based on powerType, elementType, and amplifier (effect level).
        // Custom behavior goes here.
        return true;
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
        switch (elementType) {
            case FIRE:
                return 0xFF4500; // Orange-Red
            case WATER:
                return 0x1E90FF; // Dodger Blue
            case GRASS:
                return 0x32CD32; // Lime Green
            case ELECTRIC:
                return 0xFFD700; // Gold
            case ICE:
                return 0xADD8E6; // Light Blue
            case FIGHTING:
                return 0x8B4513; // Saddle Brown
            case POISON:
                return 0x800080; // Purple
            case GROUND:
                return 0xDEB887; // Burly Wood
            case FLYING:
                return 0x87CEEB; // Sky Blue
            case PSYCHIC:
                return 0xFF69B4; // Hot Pink
            case BUG:
                return 0x7FFF00; // Chartreuse
            case ROCK:
                return 0xA9A9A9; // Dark Gray
            case GHOST:
                return 0x4B0082; // Indigo
            case DRAGON:
                return 0x8A2BE2; // Blue Violet
            case DARK:
                return 0x000000; // Black
            case STEEL:
                return 0xC0C0C0; // Silver
            case FAIRY:
                return 0xFFB6C1; // Light Pink
            case NORMAL:
                return 0xF5F5F5; // White Smoke
            default:
                return 0xFFFFFF; // Default color (White)
        }
    }
}