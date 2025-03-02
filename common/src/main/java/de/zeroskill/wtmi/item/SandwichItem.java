package de.zeroskill.wtmi.item;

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
        if (!world.isClient) {
            NbtComponent component = stack.get(DataComponentTypes.CUSTOM_DATA);

            if (component != null && component.contains("Powers")) {
                NbtList powersList = component.getNbt().getList("Powers", 10);

                for (int i = 0; i < powersList.size(); i++) {
                    NbtCompound powerData = powersList.getCompound(i);
                    PowerType powerType = PowerType.valueOf(powerData.getString("PowerType"));
                    ElementType elementType = ElementType.valueOf(powerData.getString("ElementType"));
                    int level = powerData.getInt("Level");

                    // Correctly create the Identifier
                    Identifier satusEffectId = Identifier.of(MOD_ID, powerType.name().toLowerCase() + "_" + elementType.name().toLowerCase());
                    StatusEffect satusEffect = Registries.STATUS_EFFECT.get(satusEffectId);
                    // Retrieve the correct RegistryEntry<StatusEffect>
                    RegistryEntry<StatusEffect> effectEntry = Registries.STATUS_EFFECT.getEntry(satusEffect);

                    if (effectEntry != null && effectEntry.value() instanceof SandwichPowerEffect) {
                        // Create StatusEffectInstance with RegistryEntry<StatusEffect>
                        StatusEffectInstance instance = new StatusEffectInstance(effectEntry, 36000, level - 1);
                        user.addStatusEffect(instance);
                    }
                }
            }
        }

        if (user instanceof PlayerEntity player) {
            if (!player.getAbilities().creativeMode) {
                stack.decrement(1);
            }
        }

        return super.finishUsing(stack, world, user);
    }

    @Override
    public UseAction getUseAction(ItemStack stack) {
        return UseAction.EAT; // Makes the item use the eating animation
    }

    @Override
    public int getMaxUseTime(ItemStack stack, LivingEntity user) {
        FoodComponent foodComponent = (FoodComponent)stack.get(DataComponentTypes.FOOD);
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
            tooltip.add(Text.translatable("tooltip.wtmi.power." + sandwichPower.getPowerType().name().toLowerCase())
                    .append(" " + sandwichPower.getLevel())
                    .append(" (" + sandwichPower.getElementType().name() + ")")
                    .formatted(Formatting.RED));
        }
    }
}

