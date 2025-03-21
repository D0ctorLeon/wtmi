package de.zeroskill.wtmi.item;

import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.enums.ElementType;
import de.zeroskill.wtmi.enums.PowerType;
import de.zeroskill.wtmi.misc.SandwichPower;
import de.zeroskill.wtmi.statuseffect.SandwichPowerEffect;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

import static de.zeroskill.wtmi.Wtmi.MOD_ID;


public class SandwichItem extends Item {
    private final List<SandwichPower> sandwichPowers;

    public SandwichItem(Settings settings, List<SandwichPower> sandwichPowers) {
        super(settings);
        this.sandwichPowers = sandwichPowers;
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        if (!world.isClient && user instanceof PlayerEntity player) {
            applySandwichEffects(stack, player);
        }

        if (user instanceof PlayerEntity player) {
            if (!player.getAbilities().creativeMode) {
                stack.decrement(1);
            }
        }

        return super.finishUsing(stack, world, user);
    }

    private void applySandwichEffects(ItemStack stack, PlayerEntity player) {
        NbtComponent component = stack.get(DataComponentTypes.CUSTOM_DATA);
        if (component == null || !component.contains("Powers")) {
            return;
        }

        NbtList powersList = component.getNbt().getList("Powers", 10);
        List<StatusEffectInstance> newEffects = new ArrayList<>();

        for (int i = 0; i < powersList.size(); i++) {
            NbtCompound powerData = powersList.getCompound(i);
            PowerType powerType = PowerType.valueOf(powerData.getString("PowerType"));
            ElementType elementType = ElementType.valueOf(powerData.getString("ElementType"));
            int level = powerData.getInt("Level");

            Identifier statusEffectId = Identifier.of(MOD_ID, powerType.name().toLowerCase() + "_" + elementType.name().toLowerCase());
            StatusEffect statusEffect = Registries.STATUS_EFFECT.get(statusEffectId);
            RegistryEntry<StatusEffect> effectEntry = Registries.STATUS_EFFECT.getEntry(statusEffect);

            if (effectEntry != null && effectEntry.value() instanceof SandwichPowerEffect) {
                int amplifier = level - 1;
                int duration = getDurationForAmplifier(amplifier);
                StatusEffectInstance instance = new StatusEffectInstance(effectEntry, duration, amplifier);
                newEffects.add(instance);
            }
        }

        int maxConcurrentEffects = Wtmi.configData.maxConcurrentSandwichEffects;
        boolean preventEating = Wtmi.configData.preventEatingWithMaxEffects;

        if (preventEating && player.getStatusEffects().size() >= maxConcurrentEffects) {
            player.sendMessage(Text.translatable("message.wtmi.too_many_effects"), true);
            return; // Stop processing if the player has too many effects and should be prevented
        }

        if (player.getStatusEffects().size() < maxConcurrentEffects || !preventEating)
        {
            for (StatusEffectInstance newEffect : newEffects) {
                addOrReplaceEffect(player, newEffect);
            }
        }

    }


    private int getDurationForAmplifier(int amplifier) {
        return switch (amplifier) {
            case 0 -> Wtmi.configData.sandwichEffectDurationLevel1;
            case 1 -> Wtmi.configData.sandwichEffectDurationLevel2;
            case 2 -> Wtmi.configData.sandwichEffectDurationLevel3;
            default -> 36000; // Default duration
        };
    }


    private void addOrReplaceEffect(PlayerEntity player, StatusEffectInstance newEffect)
    {
        StatusEffectInstance existingEffect = player.getStatusEffect(newEffect.getEffectType());

        if (existingEffect != null) {
            if(newEffect.getDuration() > existingEffect.getDuration())
            {
                player.removeStatusEffect(newEffect.getEffectType());
                player.addStatusEffect(newEffect);
            }
        }
        else {
            player.addStatusEffect(newEffect);
        }

    }


    @Override
    public UseAction getUseAction(ItemStack stack) {
        return UseAction.EAT;
    }

    @Override
    public int getMaxUseTime(ItemStack stack, LivingEntity user) {
        FoodComponent foodComponent = (FoodComponent) stack.get(DataComponentTypes.FOOD);
        return foodComponent != null ? foodComponent.getEatTicks() : 0;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        user.setCurrentHand(hand);
        return TypedActionResult.consume(user.getStackInHand(hand));
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        for (SandwichPower sandwichPower : sandwichPowers) {
            int amplifier = sandwichPower.getLevel() - 1;
            int duration = getDurationForAmplifier(amplifier) / 20; // Convert ticks to seconds
            int minutes = duration / 60;
            int seconds = duration % 60;

            tooltip.add(Text.translatable("tooltip.wtmi.power." + sandwichPower.getPowerType().name().toLowerCase())
                    .append(" " + (amplifier + 1)) // Display level (amplifier + 1)
                    .append(" (" + sandwichPower.getElementType().name() + ")")
                    .append(Text.translatable("tooltip.wtmi.duration", minutes, seconds).getString())
                    .formatted(Formatting.RED));
        }
    }
}
