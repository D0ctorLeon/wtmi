package de.zeroskill.wtmi.util;

import de.zeroskill.wtmi.calculator.CalculatedPower;
import de.zeroskill.wtmi.calculator.CalculatorInput;
import de.zeroskill.wtmi.calculator.CalculatorResult;
import de.zeroskill.wtmi.calculator.IngredientDefinition;
import de.zeroskill.wtmi.calculator.SandwichCalculator;
import de.zeroskill.wtmi.calculator.SandwichCatalog;
import de.zeroskill.wtmi.data.WtmiDataManager;
import de.zeroskill.wtmi.misc.SandwichPower;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static de.zeroskill.wtmi.Wtmi.MOD_ID;

/**
 * Sandwich crafting and preview facade delegating all calculations to {@link SandwichCalculator}
 * and {@link WtmiDataManager}.
 */
public class SandwichUtil {

    public static boolean isBreadOrBaguette(ItemStack stack) {
        return stack.isOf(Items.BREAD) || stack.isOf(Registries.ITEM.get(new Identifier(MOD_ID, "baguette")));
    }

    /**
     * Pure preview/calculation helper using the same verified {@link SandwichCalculator}
     * as actual sandwich crafting.
     */
    public static CalculatorResult calculateFromInventory(Inventory inventory, int playerCount) {
        SandwichCatalog catalog = WtmiDataManager.getCatalog();
        ItemStack breadStack = inventory.getStack(10);
        boolean hasBread = !breadStack.isEmpty() && isBreadOrBaguette(breadStack);

        List<CalculatorInput.FillingEntry> fillings = new ArrayList<>();
        List<String> condiments = new ArrayList<>();

        for (int i = 0; i < 10; i++) {
            ItemStack stack = inventory.getStack(i);
            if (stack.isEmpty()) {
                continue;
            }
            String itemId = Registries.ITEM.getId(stack.getItem()).toString();
            Optional<IngredientDefinition> ing = catalog.findIngredient(itemId);
            if (ing.isPresent()) {
                fillings.add(new CalculatorInput.FillingEntry(ing.get().id(), ing.get().defaultPieces()));
                continue;
            }
            if (catalog.findCondiment(itemId).isPresent()) {
                condiments.add(catalog.findCondiment(itemId).get().id());
            }
        }

        if (!hasBread || fillings.isEmpty() || condiments.isEmpty()) {
            return CalculatorResult.invalid();
        }

        CalculatorInput input = new CalculatorInput(fillings, condiments, true, Math.max(1, playerCount));
        return SandwichCalculator.calculate(input, catalog);
    }

    public static void createSandwichAndConsumeIngredients(Inventory inventory, int playerCount) {
        CalculatorResult result = calculateFromInventory(inventory, playerCount);
        if (!result.isValid()) {
            return;
        }

        List<SandwichPower> sandwichPowers = new ArrayList<>(result.powers().size());
        for (CalculatedPower cp : result.powers()) {
            sandwichPowers.add(SandwichRecipesUtil.toSandwichPower(cp));
        }

        // Consume ingredients *after* calculation succeeds
        for (int i = 0; i < 11; i++) {
            ItemStack stack = inventory.getStack(i);
            if (!stack.isEmpty()) {
                stack.decrement(1);
            }
        }

        String sandwichName = result.matchedPresetName().orElse("Custom Sandwich");
        int modelData = result.modelData();

        Item sandwichItem = Registries.ITEM.get(new Identifier(MOD_ID, "sandwich")).asItem();
        ItemStack sandwich = getSandwichStack(sandwichItem, sandwichPowers, sandwichName, modelData);
        NbtCompound nbt = sandwich.getOrCreateNbt();
        nbt.putInt("Stars", result.stars());
        if (result.matchedPresetName().isPresent()) {
            nbt.putString("PresetName", result.matchedPresetName().get());
        }
        if (result.matchedPresetNumber() > 0) {
            nbt.putInt("PresetNumber", result.matchedPresetNumber());
        }
        int count = Math.min(Math.max(1, playerCount), sandwich.getMaxCount());
        sandwich.setCount(count);
        inventory.setStack(11, sandwich);
        inventory.markDirty();
    }

    public static @NotNull ItemStack getSandwichStack(Item sandwichItem, List<SandwichPower> sandwichPowers, String sandwichName, int modelData) {
        ItemStack sandwichStack = new ItemStack(sandwichItem);
        sandwichStack.setCustomName(Text.of(sandwichName));

        NbtCompound nbt = sandwichStack.getOrCreateNbt();
        nbt.putInt("CustomModelData", modelData);

        int durationTicks = WtmiDataManager.getEffectivePowerSettings().defaultDurationTicks();
        int durationSeconds = durationTicks / 20;
        int minutes = durationSeconds / 60;
        int seconds = durationSeconds % 60;
        String durationFormatted = minutes + "m " + seconds + "s";

        NbtList loreList = new NbtList();
        for (SandwichPower power : sandwichPowers) {
            String elementPart = power.getElementType() != null
                    ? ", Element: " + power.getElementType().name()
                    : "";
            Text loreLine = Text.of("Power: " + power.getPowerType().name()
                    + ", Duration: " + durationFormatted
                    + ", Level: " + power.getLevel()
                    + elementPart);
            loreList.add(NbtString.of(Text.Serializer.toJson(loreLine)));
        }
        NbtCompound display = sandwichStack.getOrCreateSubNbt("display");
        display.put("Lore", loreList);

        NbtList powersList = new NbtList();
        for (SandwichPower power : sandwichPowers) {
            NbtCompound powerData = new NbtCompound();
            powerData.putString("PowerType", power.getPowerType().name());
            powerData.putInt("Duration", durationTicks);
            if (power.getElementType() != null) {
                powerData.putString("ElementType", power.getElementType().name());
            }
            powerData.putInt("Level", power.getLevel());
            powersList.add(powerData);
        }

        nbt.put("Powers", powersList);

        return sandwichStack;
    }
}
