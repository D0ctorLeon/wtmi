package de.zeroskill.wtmi.util;

import com.cobblemon.mod.common.api.types.ElementalType;
import com.cobblemon.mod.common.pokemon.Pokemon;
import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.config.ConfigManager;
import de.zeroskill.wtmi.enums.PowerType;
import de.zeroskill.wtmi.statuseffect.SandwichPowerEffect;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.entry.RegistryEntry;
import org.jetbrains.annotations.Nullable;

public class SandwichPowerHelper {

    /**
     * Checks if a player has a specific Sandwich Power effect active and matching the Pokémon's types.
     *
     * @param player      The player to check.
     * @param pokemon     The Pokémon to check types against.
     * @param powerType   The desired PowerType (e.g., PowerType.ENCOUNTER_POWER).
     * @return The matching StatusEffectInstance if found, null otherwise.
     */
    @Nullable
    public static StatusEffectInstance getMatchingSandwichPower(PlayerEntity player, Pokemon pokemon, PowerType powerType) {
        if (player == null || pokemon == null || powerType == null) {
            Wtmi.getLogger().error("Null parameters passed to getMatchingSandwichPower");
            return null; // Avoid NullPointerException
        }
        ElementalType primaryType = pokemon.getPrimaryType();
        ElementalType secondaryType = pokemon.getSecondaryType();

        for (StatusEffectInstance effectInstance : player.getStatusEffects()) {
            RegistryEntry<StatusEffect> effectEntry = effectInstance.getEffectType();
            StatusEffect effect = effectEntry.value();

            if (effect instanceof SandwichPowerEffect sandwichPowerEffect) {
                if (sandwichPowerEffect.getPowerType() == powerType &&
                        (sandwichPowerEffect.getElementalType() == primaryType ||
                                sandwichPowerEffect.getElementalType() == secondaryType)) {
                    return effectInstance;
                }
            }
        }
        return null;
    }
    /**
     * Checks if a living entity (likely a player) has a specific Sandwich Power effect active,
     * without checking against Pokémon types.  Useful for Item Drop Power.
     *
     * @param entity    The entity (usually a player) to check.
     * @param powerType The desired PowerType.
     * @return The matching StatusEffectInstance if found, null otherwise.
     */
    @Nullable
    public static StatusEffectInstance getSandwichPower(LivingEntity entity, PowerType powerType) {
        if (entity == null || powerType == null) {
            Wtmi.getLogger().error("Null parameters passed to getSandwichPower");
            return null;
        }

        for (StatusEffectInstance effectInstance : entity.getStatusEffects()) {
            RegistryEntry<StatusEffect> effectEntry = effectInstance.getEffectType();
            StatusEffect effect = effectEntry.value();
            if (effect instanceof SandwichPowerEffect sandwichPowerEffect) {
                if (sandwichPowerEffect.getPowerType() == powerType) {
                    return effectInstance;
                }
            }
        }
        return null;
    }



    /**
     * Calculates a multiplier based on the amplifier of a Sandwich Power effect, using configuration values.
     *
     * @param effectInstance The StatusEffectInstance of the Sandwich Power.
     * @param configData      The configuration data.
     * @param type           Type to determine which config should be loaded "encounter", "catch", "experience"
     * @return The calculated multiplier.  Returns 1.0f if any input is null or invalid.
     */
    public static float calculateMultiplier(StatusEffectInstance effectInstance, ConfigManager.ConfigData configData, String type) {
        if (effectInstance == null || configData == null) {
            Wtmi.getLogger().error("Null parameters passed to calculateMultiplier");
            return 1.0f; // Default to no effect
        }

        int amplifier = effectInstance.getAmplifier();
        float multiplier;
        switch (type.toLowerCase()){
            case "encounter":
                if (amplifier >= 0 && amplifier <= 2) {
                    multiplier = switch (amplifier) {
                        case 0 -> configData.encounterPower.amplifier0;
                        case 1 -> configData.encounterPower.amplifier1;
                        case 2 -> configData.encounterPower.amplifier2;
                        default -> configData.encounterPower.defaultMultiplier; // Should not happen
                    };
                } else {
                    multiplier = configData.encounterPower.defaultMultiplier + (amplifier - 2) * configData.encounterPower.increasePerLevel;
                }
                break;
            case "catch":
                multiplier = switch (amplifier) {
                    case 0 -> configData.catchRatePower.additionalCatchRateAmplifier0;
                    case 1 -> configData.catchRatePower.additionalCatchRateAmplifier1;
                    case 2 -> configData.catchRatePower.additionalCatchRateAmplifier2;
                    default -> configData.catchRatePower.baseAdditionalCatchRate + (amplifier - 2) * configData.catchRatePower.extraCatchRatePerAmplifier;
                };
                break;
            case "experience":
                multiplier = switch (amplifier) {
                    case 0 -> configData.experiencePower.additionalExpAmplifier0;
                    case 1 -> configData.experiencePower.additionalExpAmplifier1;
                    case 2 -> configData.experiencePower.additionalExpAmplifier2;
                    default -> configData.experiencePower.baseAdditionalExp + (amplifier - 2) * configData.experiencePower.extraExpPerAmplifier;
                };
                break;
            default:
                Wtmi.getLogger().warn("Invalid multiplier type requested: {}. Returning 1.0f", type);
                return 1.0f;
        }

        return multiplier;
    }



    /**
     *  Overload that directly uses Wtmi.configData
     */
    public static float calculateMultiplier(StatusEffectInstance effectInstance, String type) {
        return calculateMultiplier(effectInstance, Wtmi.configData, type);
    }

}
