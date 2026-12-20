package de.zeroskill.wtmi.item;

import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.calculator.CalcElementType;
import de.zeroskill.wtmi.calculator.CalcPowerType;
import de.zeroskill.wtmi.calculator.CalculatedPower;
import de.zeroskill.wtmi.data.WtmiDataManager;
import de.zeroskill.wtmi.meal.ActiveMeal;
import de.zeroskill.wtmi.meal.ActiveMealManager;
import de.zeroskill.wtmi.meal.ElementTypeBridge;
import de.zeroskill.wtmi.misc.SandwichPower;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

public class SandwichItem extends Item {
    private final List<SandwichPower> defaultPowers;

    public SandwichItem(Settings settings, List<SandwichPower> sandwichPowers) {
        super(settings);
        this.defaultPowers = sandwichPowers != null ? List.copyOf(sandwichPowers) : List.of();
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        if (!world.isClient && user instanceof ServerPlayerEntity serverPlayer) {
            List<CalculatedPower> powers = parsePowers(stack);
            if (!powers.isEmpty()) {
                ActiveMealManager.applyMeal(serverPlayer, powers);
            }
        }
        // super.finishUsing delegates to LivingEntity.eatFood which handles nutrition, sound, and decrementUnlessCreative
        return super.finishUsing(stack, world, user);
    }

    /**
     * Parses {@link CalculatedPower} entries from the item's {@link DataComponentTypes#CUSTOM_DATA}
     * {@code Powers} NBT list, falling back to {@code defaultPowers} if none are stored.
     */
    public List<CalculatedPower> parsePowers(ItemStack stack) {
        List<CalculatedPower> result = new ArrayList<>(ActiveMeal.MAX_POWERS);
        NbtComponent component = stack.get(DataComponentTypes.CUSTOM_DATA);
        if (component != null && component.contains("Powers")) {
            NbtCompound root = component.copyNbt();
            NbtList powersList = root.getList("Powers", NbtElement.COMPOUND_TYPE);
            for (int i = 0; i < powersList.size() && result.size() < ActiveMeal.MAX_POWERS; i++) {
                NbtCompound powerData = powersList.getCompound(i);
                try {
                    String rawPower = powerData.getString("PowerType");
                    if (rawPower == null || rawPower.isBlank()) {
                        continue;
                    }
                    CalcPowerType powerType = CalcPowerType.fromId(rawPower);
                    CalcElementType elementType = null;
                    if (!powerType.isTypeless() && powerData.contains("ElementType", NbtElement.STRING_TYPE)) {
                        String rawElement = powerData.getString("ElementType");
                        if (rawElement != null && !rawElement.isBlank()) {
                            elementType = CalcElementType.fromId(rawElement);
                        }
                    }
                    if (!powerType.isTypeless() && elementType == null) {
                        continue;
                    }
                    int level = Math.max(1, Math.min(3, powerData.getInt("Level")));
                    result.add(new CalculatedPower(powerType, elementType, level));
                } catch (IllegalArgumentException e) {
                    Wtmi.LOGGER.warn("[WTMI] Skipping invalid sandwich power NBT entry: {}", e.getMessage());
                }
            }
            return result;
        }

        for (SandwichPower sp : defaultPowers) {
            if (result.size() >= ActiveMeal.MAX_POWERS) {
                break;
            }
            CalcPowerType pt = ElementTypeBridge.fromLegacy(sp.getPowerType());
            CalcElementType et = pt.isTypeless() ? null : ElementTypeBridge.fromLegacy(sp.getElementType());
            if (!pt.isTypeless() && et == null) {
                continue;
            }
            int level = Math.max(1, Math.min(3, sp.getLevel()));
            result.add(new CalculatedPower(pt, et, level));
        }
        return result;
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        List<CalculatedPower> powers = parsePowers(stack);
        if (powers.isEmpty()) {
            super.appendTooltip(stack, context, tooltip, type);
            return;
        }

        int durationTicks = WtmiDataManager.getEffectivePowerSettings().defaultDurationTicks();
        NbtComponent component = stack.get(DataComponentTypes.CUSTOM_DATA);
        if (component != null && component.contains("Powers")) {
            NbtList list = component.copyNbt().getList("Powers", NbtElement.COMPOUND_TYPE);
            if (!list.isEmpty()) {
                int storedDuration = list.getCompound(0).getInt("Duration");
                if (storedDuration > 0) {
                    durationTicks = storedDuration;
                }
            }
        }

        var settings = WtmiDataManager.getEffectivePowerSettings();
        for (CalculatedPower power : powers) {
            boolean enabled = settings.isPowerEnabled(power.powerType());
            MutableText line = Text.translatable("tooltip.wtmi.power." + power.powerType().id())
                    .formatted(enabled ? Formatting.AQUA : Formatting.DARK_GRAY);
            if (power.elementType() != null) {
                line.append(Text.literal(": ").formatted(Formatting.GRAY))
                        .append(Text.translatable("tooltip.wtmi.element." + power.elementType().id())
                                .formatted(enabled ? Formatting.YELLOW : Formatting.DARK_GRAY));
            }
            line.append(Text.literal(" Lv. " + power.level()).formatted(enabled ? Formatting.GREEN : Formatting.DARK_GRAY));
            if (!enabled) {
                line.append(Text.literal(" ").append(Text.translatable("tooltip.wtmi.disabled")).formatted(Formatting.RED));
            }
            tooltip.add(line);
        }

        tooltip.add(Text.translatable("tooltip.wtmi.duration", ActiveMeal.formatDuration(durationTicks)).formatted(Formatting.GRAY));
        super.appendTooltip(stack, context, tooltip, type);
    }

    @Override
    public UseAction getUseAction(ItemStack stack) {
        return UseAction.EAT;
    }

    @Override
    public int getMaxUseTime(ItemStack stack, LivingEntity user) {
        FoodComponent foodComponent = stack.get(DataComponentTypes.FOOD);
        return foodComponent != null ? foodComponent.getEatTicks() : 32;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        user.setCurrentHand(hand);
        return TypedActionResult.consume(user.getStackInHand(hand));
    }
}