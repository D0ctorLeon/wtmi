package de.zeroskill.wtmi.util;

import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.enums.ElementType;
import de.zeroskill.wtmi.enums.FlavorType;
import de.zeroskill.wtmi.enums.PowerType;
import de.zeroskill.wtmi.item.BaseFoodItem;
import de.zeroskill.wtmi.item.CondimentItem;
import de.zeroskill.wtmi.item.IngredientItem;
import de.zeroskill.wtmi.misc.SandwichPower;
import de.zeroskill.wtmi.recipe.SandwichRecipe;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.stream.Collectors;

import static de.zeroskill.wtmi.Wtmi.MOD_ID;


public class SandwichUtil {
    // Flavor Combination Bonus (Precomputed)
    private static final Map<Set<FlavorType>, PowerType> FLAVOR_COMBINATION_BONUSES = new HashMap<>();

    static {
        FLAVOR_COMBINATION_BONUSES.put(Set.of(FlavorType.SWEET, FlavorType.HOT), PowerType.RAID_POWER);
        FLAVOR_COMBINATION_BONUSES.put(Set.of(FlavorType.SWEET, FlavorType.SALTY), PowerType.EGG_POWER);
        FLAVOR_COMBINATION_BONUSES.put(Set.of(FlavorType.SWEET, FlavorType.BITTER), PowerType.EGG_POWER);
        FLAVOR_COMBINATION_BONUSES.put(Set.of(FlavorType.SWEET, FlavorType.SOUR), PowerType.CATCHING_POWER);
        FLAVOR_COMBINATION_BONUSES.put(Set.of(FlavorType.SALTY, FlavorType.HOT), PowerType.ENCOUNTER_POWER);
        FLAVOR_COMBINATION_BONUSES.put(Set.of(FlavorType.SALTY, FlavorType.SWEET), PowerType.ENCOUNTER_POWER);
        FLAVOR_COMBINATION_BONUSES.put(Set.of(FlavorType.SALTY, FlavorType.BITTER), PowerType.EXP_POINT_POWER);
        FLAVOR_COMBINATION_BONUSES.put(Set.of(FlavorType.SALTY, FlavorType.SOUR), PowerType.ENCOUNTER_POWER);
        FLAVOR_COMBINATION_BONUSES.put(Set.of(FlavorType.BITTER, FlavorType.HOT), PowerType.ITEM_DROP_POWER);
        FLAVOR_COMBINATION_BONUSES.put(Set.of(FlavorType.BITTER, FlavorType.SALTY), PowerType.EXP_POINT_POWER);
        FLAVOR_COMBINATION_BONUSES.put(Set.of(FlavorType.BITTER, FlavorType.SWEET), PowerType.ITEM_DROP_POWER);
        FLAVOR_COMBINATION_BONUSES.put(Set.of(FlavorType.BITTER, FlavorType.SOUR), PowerType.ITEM_DROP_POWER);
        FLAVOR_COMBINATION_BONUSES.put(Set.of(FlavorType.SOUR, FlavorType.HOT), PowerType.TEENSY_POWER);
        FLAVOR_COMBINATION_BONUSES.put(Set.of(FlavorType.SOUR, FlavorType.SALTY), PowerType.TEENSY_POWER);
        FLAVOR_COMBINATION_BONUSES.put(Set.of(FlavorType.SOUR, FlavorType.SWEET), PowerType.CATCHING_POWER);
        FLAVOR_COMBINATION_BONUSES.put(Set.of(FlavorType.SOUR, FlavorType.BITTER), PowerType.TEENSY_POWER);
        FLAVOR_COMBINATION_BONUSES.put(Set.of(FlavorType.HOT, FlavorType.SALTY), PowerType.HUMUNGO_POWER);
        FLAVOR_COMBINATION_BONUSES.put(Set.of(FlavorType.HOT, FlavorType.SWEET), PowerType.RAID_POWER);
        FLAVOR_COMBINATION_BONUSES.put(Set.of(FlavorType.HOT, FlavorType.BITTER), PowerType.HUMUNGO_POWER);
        FLAVOR_COMBINATION_BONUSES.put(Set.of(FlavorType.HOT, FlavorType.SOUR), PowerType.HUMUNGO_POWER);
    }

    public static List<SandwichPower> calculateSandwichPowers(Map<FlavorType, Integer> totalFlavors, Map<PowerType, Integer> totalPowers, Map<ElementType, Integer> totalTypes, int herbaMysticaCount, boolean isPreset, List<PowerType> herbaPowerOrder) {
        if (isPreset) {
            return Collections.emptyList();
        }

        // 2. Herba Mystica Bonuses (APPLY BEFORE Flavor Combination)
        Set<PowerType> herbaBoostedPowers = new HashSet<>(); // Track boosted powers
        for (int i = 0; i < herbaMysticaCount; i++) {
            if (i == 0) {
                totalPowers.merge(PowerType.TITLE_POWER, 10000, Integer::sum);
                herbaBoostedPowers.add(PowerType.TITLE_POWER);
            }
            if (i == 1) {
                totalPowers.merge(PowerType.SPARKLING_POWER, 20000, Integer::sum);
                herbaBoostedPowers.add(PowerType.SPARKLING_POWER);
            }
            if (i < herbaPowerOrder.size()) {
                PowerType herbaPower = herbaPowerOrder.get(i);
                totalPowers.merge(herbaPower, 100, Integer::sum);
                herbaBoostedPowers.add(herbaPower); // Add to the set
            }
        }

        // 1. Flavor Combination Bonus (using precomputed map, AFTER Herba)
        applyFlavorCombinationBonus(totalFlavors, totalPowers);
        //Add to herbaBoostedPowers the power boosted by flavor
        for (PowerType powerType : PowerType.values()) {
            if (totalPowers.getOrDefault(powerType, 0) == 100)
                herbaBoostedPowers.add(powerType);
        }


        // 3. Determine 'Deliciousness' (Star Level - 1)
        int deliciousness = 1; // Default to 2 stars
        if (totalFlavors.values().stream().allMatch(value -> value >= 100)) {
            deliciousness = 3; // 4 stars
        }

        // 4. Type Adjustments (based on deliciousness)
        int typeAdjustment = switch (deliciousness) {
            case 0 -> -500;
            case 1 -> 0;
            case 2 -> 20;
            case 3 -> 100;
            default -> 0;
        };

        for (ElementType type : ElementType.values()) {
            totalTypes.merge(type, typeAdjustment, Integer::sum);
        }

        // 5. Sort Powers and Types
        List<Map.Entry<PowerType, Integer>> sortedPowers = new ArrayList<>(totalPowers.entrySet());
        sortedPowers.sort(Map.Entry.<PowerType, Integer>comparingByValue().reversed());

        List<Map.Entry<ElementType, Integer>> sortedTypes = new ArrayList<>(totalTypes.entrySet());
        sortedTypes.sort(Map.Entry.<ElementType, Integer>comparingByValue().reversed());


        // 6. Determine Final Types
        List<ElementType> finalTypes = determineFinalTypes(sortedTypes, deliciousness);

        // 7. Determine Levels and Create Sandwich Powers (Simplified)
        List<SandwichPower> sandwichPowers = new ArrayList<>();

        // Manually create the powers, forcing level 3 for Herba-boosted powers.
        for (int i = 0; i < finalTypes.size() && i < sortedPowers.size(); i++) {
            PowerType powerType = sortedPowers.get(i).getKey();
            ElementType elementType = finalTypes.get(i);
            int level = herbaBoostedPowers.contains(powerType) ? 3 : 1; // Force level 3 if Herba-boosted
            if (sortedPowers.get(i).getValue() > 0) { //Important, only add >0 powers
                sandwichPowers.add(new SandwichPower(powerType, elementType, level));
            }
        }

        return sandwichPowers;
    }

    private static void applyFlavorCombinationBonus(Map<FlavorType, Integer> totalFlavors, Map<PowerType, Integer> totalPowers) {
        List<Map.Entry<FlavorType, Integer>> sortedFlavors = new ArrayList<>(totalFlavors.entrySet());
        sortedFlavors.sort(Map.Entry.<FlavorType, Integer>comparingByValue().reversed());

        // Iterate through flavors to find the *first* matching combination.
        for (int i = 0; i < sortedFlavors.size() - 1; i++) {
            for (int j = i + 1; j < sortedFlavors.size(); j++) {
                FlavorType flavor1 = sortedFlavors.get(i).getKey();
                FlavorType flavor2 = sortedFlavors.get(j).getKey();
                Set<FlavorType> flavorSet = new HashSet<>(Arrays.asList(flavor1, flavor2));
                PowerType bonusPower = FLAVOR_COMBINATION_BONUSES.get(flavorSet);
                if (bonusPower != null) {
                    totalPowers.merge(bonusPower, 100, Integer::sum);
                    return; // Stop after the *first* match.
                }
            }
        }
    }

    private static List<ElementType> determineFinalTypes(List<Map.Entry<ElementType, Integer>> sortedTypes, int deliciousness) {
        List<ElementType> finalTypes = new ArrayList<>();

        if (sortedTypes.isEmpty()) {
            return finalTypes;
        }

        if (deliciousness == 0) {
            for (int i = 0; i < 3 && i < sortedTypes.size(); ++i) {
                finalTypes.add(sortedTypes.get(i).getKey());
            }
            return finalTypes;
        }

        finalTypes.add(sortedTypes.getFirst().getKey());
        int firstTypePower = sortedTypes.getFirst().getValue();

        if (firstTypePower > 300) {
            finalTypes.add(sortedTypes.getFirst().getKey()); // Add the first type again
        }
        if (firstTypePower > 500) {
            finalTypes.add(sortedTypes.getFirst().getKey()); // Add the first type a third time
        }

        // This part remains largely the same, but we ensure we don't add duplicates.
        if (finalTypes.size() < 3 && sortedTypes.size() > 1) {
            List<Map.Entry<ElementType, Integer>> top3Types = sortedTypes.subList(0, Math.min(3, sortedTypes.size()));
            List<Map.Entry<ElementType, Integer>> modifiedTypes = new ArrayList<>();

            for (int i = 0; i < top3Types.size(); i++) {
                int originalPower = top3Types.get(i).getValue();
                int modifiedPower;

                if (i == 0) {
                    modifiedPower = (originalPower / 3) - 20;
                } else if (i == 1) {
                    modifiedPower = originalPower / 2;
                } else {
                    modifiedPower = originalPower;
                }

                ElementType originalType = top3Types.get(i).getKey();
                modifiedTypes.add(new AbstractMap.SimpleEntry<>(originalType, modifiedPower));
            }

            modifiedTypes.sort(Map.Entry.<ElementType, Integer>comparingByValue().reversed());

            for (Map.Entry<ElementType, Integer> modifiedType : modifiedTypes) {
                if (finalTypes.size() < 3 && !finalTypes.contains(modifiedType.getKey())) { // Avoid duplicates
                    finalTypes.add(modifiedType.getKey());
                } else if (finalTypes.size() >= 3) {
                    break;
                }
            }
        }
        return finalTypes.subList(0, Math.min(3, finalTypes.size())); // Ensure we return at most 3 types.
    }


    public static void accumulateValues(IngredientItem foodItem, int pieces, Map<FlavorType, Integer> totalFlavors, Map<PowerType, Integer> totalPowers, Map<ElementType, Integer> totalTypes) {
        if (foodItem == null) {
            return;
        }

        for (FlavorType flavor : FlavorType.values()) {
            int value = foodItem.getFlavorValue(flavor) * pieces; // Corrected: Use *pieces*, not stack.getCount()
            totalFlavors.merge(flavor, value, Integer::sum);
        }

        for (PowerType power : PowerType.values()) {
            int value = foodItem.getPowerValue(power) * pieces; // Corrected
            totalPowers.merge(power, value, Integer::sum);
        }

        for (ElementType type : ElementType.values()) {
            int value = foodItem.getTypeValue(type) * pieces; // Corrected
            totalTypes.merge(type, value, Integer::sum);
        }
    }

    public static void accumulateCondimentValues(CondimentItem foodItem, Map<FlavorType, Integer> totalFlavors, Map<PowerType, Integer> totalPowers, Map<ElementType, Integer> totalTypes) {
        if (foodItem == null) {
            return;
        }

        for (FlavorType flavor : FlavorType.values()) {
            int value = foodItem.getFlavorValue(flavor);
            totalFlavors.merge(flavor, value, Integer::sum);
        }
        for (PowerType power : PowerType.values()) {
            int value = foodItem.getPowerValue(power);
            totalPowers.merge(power, value, Integer::sum);
        }
        for (ElementType type : ElementType.values()) {
            int value = foodItem.getTypeValue(type);
            totalTypes.merge(type, value, Integer::sum);
        }
    }

    public static boolean isBreadOrBaguette(ItemStack stack) {
        return stack.isOf(Items.BREAD) || stack.isOf(Registries.ITEM.get(Identifier.of(MOD_ID, "baguette")));
    }

    public static void createSandwichAndConsumeIngredients(Inventory inventory, int playerCount) {
        boolean hasBread = false;
        int ingredientCount = 0;
        int herbaMysticaCount = 0;
        boolean isPreset = false;

        ItemStack breadStack = inventory.getStack(10);
        if (!breadStack.isEmpty() && isBreadOrBaguette(breadStack)) {
            hasBread = true;
        }

        // Use a LinkedHashMap to preserve insertion order.  This is KEY.
        LinkedHashMap<Integer, BaseFoodItem> orderedIngredients = new LinkedHashMap<>();
        //NEW: Keep track of Herba Mystica order
        List<PowerType> herbaPowerOrder = new ArrayList<>();

        // Collect ingredients, count Herba Mystica, AND PRESERVE ORDER
        for (int i = 0; i < 10; i++) {
            ItemStack stack = inventory.getStack(i);
            if (!stack.isEmpty() && stack.getItem() instanceof BaseFoodItem foodItem) {
                ingredientCount++;
                if (foodItem instanceof CondimentItem condiment && ItemTagUtils.isHerbaMystica(stack)) {
                    herbaMysticaCount++;
                    // Determine power based on flavor.  This is a simplification;
                    // you might need a more robust way to map Herba flavors to powers.
                    if (condiment.getFlavorValue(FlavorType.SALTY) > 0) {
                        herbaPowerOrder.add(PowerType.ENCOUNTER_POWER);
                    } else if (condiment.getFlavorValue(FlavorType.SWEET) > 0) {
                        herbaPowerOrder.add(PowerType.EGG_POWER); // Example
                    } else if (condiment.getFlavorValue(FlavorType.SOUR) > 0) {
                        herbaPowerOrder.add(PowerType.CATCHING_POWER); // Example
                    } else if (condiment.getFlavorValue(FlavorType.BITTER) > 0) {
                        herbaPowerOrder.add(PowerType.ITEM_DROP_POWER); // Example
                    } else if (condiment.getFlavorValue(FlavorType.HOT) > 0) {
                        herbaPowerOrder.add(PowerType.HUMUNGO_POWER); // Example
                    }

                }
                // Add to the LinkedHashMap, using the slot index as the key.
                orderedIngredients.put(i, foodItem);
            }
        }

        if (!hasBread || ingredientCount < 1) {
            return;
        }

        Map<FlavorType, Integer> totalFlavors = new HashMap<>();
        Map<PowerType, Integer> totalPowers = new HashMap<>();
        Map<ElementType, Integer> totalTypes = new HashMap<>();

        // Accumulate values, respecting the original order.
        for (Map.Entry<Integer, BaseFoodItem> entry : orderedIngredients.entrySet()) {
            BaseFoodItem item = entry.getValue();
            ItemStack stack = inventory.getStack(entry.getKey()); // Get the ORIGINAL ItemStack

            if (item instanceof IngredientItem ingredientItem) {
                int pieces = ingredientItem.getPieces();  // Use the ingredient's piece count
                accumulateValues(ingredientItem, pieces, totalFlavors, totalPowers, totalTypes);
            } else if (item instanceof CondimentItem condimentItem) {
                accumulateCondimentValues(condimentItem, totalFlavors, totalPowers, totalTypes);
            }
        }

        // Recipe matching (still using ingredient IDs for matching)
        Optional<SandwichRecipe> matchingRecipe = SandwichRecipesUtil.findMatchingRecipe(
                orderedIngredients.values().stream()
                        .filter(item -> item instanceof IngredientItem || item instanceof CondimentItem)
                        .map(i -> Registries.ITEM.getId(i.asItem()))
                        .collect(Collectors.toList()),
                orderedIngredients.values().stream()
                        .filter(i -> i instanceof CondimentItem)
                        .map(i -> Registries.ITEM.getId(i.asItem()))
                        .collect(Collectors.toList())
        );

        List<SandwichPower> sandwichPowers;

        if (matchingRecipe.isPresent()) {
            isPreset = true;
            // DIRECTLY use the recipe's powers:
            sandwichPowers = matchingRecipe.get().getPowers();
        } else {
            // Calculate sandwich powers if no recipe is matched:
            sandwichPowers = calculateSandwichPowers(totalFlavors, totalPowers, totalTypes, herbaMysticaCount, isPreset, herbaPowerOrder);
        }
        // Consume ingredients *after* calculation
        for (int i = 0; i < 11; i++) {
            ItemStack stack = inventory.getStack(i);
            if (!stack.isEmpty()) {
                stack.decrement(1);
                // NO setStack here!  decrement() is sufficient.
            }
        }
        String sandwichName = matchingRecipe.map(SandwichRecipe::getName).orElse("Custom Sandwich");
        int modelData = matchingRecipe.map(SandwichRecipe::getModelData).orElse(0);

        // Create sandwich item
        Item sandwichItem = Registries.ITEM.get(Identifier.of(MOD_ID, "sandwich")).asItem();
        ItemStack sandwich = getSandwichStack(sandwichItem, sandwichPowers, sandwichName, modelData);
        int count = Math.min(playerCount, sandwich.getMaxCount());
        sandwich.setCount(count);
        inventory.setStack(11, sandwich);
        inventory.markDirty();
        //resultSlot.markDirty();
    }

    public static @NotNull ItemStack getSandwichStack(Item sandwichItem, List<SandwichPower> sandwichPowers, String sandwichName, int modelData) {
        ItemStack sandwichStack = new ItemStack(sandwichItem);
        sandwichStack.set(DataComponentTypes.CUSTOM_NAME, Text.of(sandwichName));
        sandwichStack.set(DataComponentTypes.CUSTOM_MODEL_DATA, new CustomModelDataComponent(modelData));

        List<Text> loreTexts = sandwichPowers.stream()
                .map(power -> {
                    int durationTicks = getDurationForPowerLevel(power.getLevel());
                    int durationSeconds = durationTicks / 20;
                    int minutes = durationSeconds / 60;
                    int seconds = durationSeconds % 60;
                    String durationFormatted = minutes + "m " + seconds + "s";

                    return Text.of("Power: " + power.getPowerType().name()
                            + ", Duration: " + durationFormatted
                            + ", Level: " + power.getLevel()
                            + ", Element: " + power.getElementType().name());
                })
                .collect(Collectors.toList());

        sandwichStack.set(DataComponentTypes.LORE, new LoreComponent(loreTexts));

        NbtCompound powerNbt = new NbtCompound();
        NbtList powersList = new NbtList();

        for (SandwichPower power : sandwichPowers) {
            NbtCompound powerData = new NbtCompound();
            powerData.putString("PowerType", power.getPowerType().name());
            powerData.putInt("Duration", getDurationForPowerLevel(power.getLevel()));
            powerData.putString("ElementType", power.getElementType().name());
            powerData.putInt("Level", power.getLevel());
            powersList.add(powerData);
        }

        powerNbt.put("Powers", powersList);
        sandwichStack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(powerNbt));

        return sandwichStack;
    }

    private static int getDurationForPowerLevel(int level) {
        return switch (level) {
            case 1 -> Wtmi.configData.sandwichEffectDurationLevel1;
            case 2 -> Wtmi.configData.sandwichEffectDurationLevel2;
            case 3 -> Wtmi.configData.sandwichEffectDurationLevel3;
            default -> 36000; // Default duration for levels higher than 3
        };
    }
}

