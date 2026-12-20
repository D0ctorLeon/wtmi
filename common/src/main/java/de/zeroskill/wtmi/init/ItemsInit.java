package de.zeroskill.wtmi.init;

import de.zeroskill.wtmi.enums.ElementType;
import de.zeroskill.wtmi.enums.FlavorType;
import de.zeroskill.wtmi.enums.PowerType;
import de.zeroskill.wtmi.item.CondimentItem;
import de.zeroskill.wtmi.item.IngredientItem;
import de.zeroskill.wtmi.item.SandwichItem;
import de.zeroskill.wtmi.platform.RegistryHelper;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.util.Rarity;

import java.util.*;
import java.util.function.Supplier;

import static de.zeroskill.wtmi.enums.ElementType.*;
import static de.zeroskill.wtmi.enums.FlavorType.*;
import static de.zeroskill.wtmi.enums.PowerType.*;
import static net.minecraft.util.Rarity.*;

public class ItemsInit {
    public static final Map<String, Supplier<Item>> INGREDIENT_ITEMS = new HashMap<>();
    public static final Map<String, Supplier<Item>> CONDIMENT_ITEMS = new HashMap<>();

    public static final Supplier<Item> SANDWICH_ITEM = RegistryHelper.registerItem("sandwich", () -> new SandwichItem(new Item.Settings().maxCount(1).food(new FoodComponent(
            4,                 // nutrition
            1.2f,              // saturation
            true,              // canAlwaysEat
            1.6f,              // eatSeconds
            Optional.empty(),  // usingConvertsTo (empty because it's a sandwich)
            List.of()          // effects (empty, no status effects)
    )), new ArrayList<>()));

    //Sandwich Tables
    public static final Supplier<Item> ACACIA_SANDWICH_TABLE_ITEM = RegistryHelper.registerItem("acacia_picnic_table", () -> new BlockItem(BlockInit.ACACIA_SANDWICH_TABLE.get(), new Item.Settings()));
    public static final Supplier<Item> BAMBOO_SANDWICH_TABLE_ITEM = RegistryHelper.registerItem("bamboo_picnic_table", () -> new BlockItem(BlockInit.BAMBOO_SANDWICH_TABLE.get(), new Item.Settings()));
    public static final Supplier<Item> BIRCH_SANDWICH_TABLE_ITEM = RegistryHelper.registerItem("birch_picnic_table", () -> new BlockItem(BlockInit.BIRCH_SANDWICH_TABLE.get(), new Item.Settings()));
    public static final Supplier<Item> CHERRY_SANDWICH_TABLE_ITEM = RegistryHelper.registerItem("cherry_picnic_table", () -> new BlockItem(BlockInit.CHERRY_SANDWICH_TABLE.get(), new Item.Settings()));
    public static final Supplier<Item> CRIMSON_SANDWICH_TABLE_ITEM = RegistryHelper.registerItem("crimson_picnic_table", () -> new BlockItem(BlockInit.CRIMSON_SANDWICH_TABLE.get(), new Item.Settings()));
    public static final Supplier<Item> DARK_OAK_SANDWICH_TABLE_ITEM = RegistryHelper.registerItem("dark_oak_picnic_table", () -> new BlockItem(BlockInit.DARK_OAK_SANDWICH_TABLE.get(), new Item.Settings()));
    public static final Supplier<Item> JUNGLE_SANDWICH_TABLE_ITEM = RegistryHelper.registerItem("jungle_picnic_table", () -> new BlockItem(BlockInit.JUNGLE_SANDWICH_TABLE.get(), new Item.Settings()));
    public static final Supplier<Item> MANGROVE_SANDWICH_TABLE_ITEM = RegistryHelper.registerItem("mangrove_picnic_table", () -> new BlockItem(BlockInit.MANGROVE_SANDWICH_TABLE.get(), new Item.Settings()));
    public static final Supplier<Item> OAK_SANDWICH_TABLE_ITEM = RegistryHelper.registerItem("oak_picnic_table", () -> new BlockItem(BlockInit.OAK_SANDWICH_TABLE.get(), new Item.Settings()));
    public static final Supplier<Item> SPRUCE_SANDWICH_TABLE_ITEM = RegistryHelper.registerItem("spruce_picnic_table", () -> new BlockItem(BlockInit.SPRUCE_SANDWICH_TABLE.get(), new Item.Settings()));
    public static final Supplier<Item> WARPED_SANDWICH_TABLE_ITEM = RegistryHelper.registerItem("warped_picnic_table", () -> new BlockItem(BlockInit.WARPED_SANDWICH_TABLE.get(), new Item.Settings()));

    //Fixed Variables since i need the items to be ready for the ItemGroup
    public static final Supplier<Item> INGREDIENT_CHEESE = RegistryHelper.registerItem("cheese", () -> new IngredientItem(new Item.Settings().maxCount(64).rarity(Rarity.COMMON), Map.of(SWEET, 1, SALTY, 3), Map.of(CATCHING_POWER, 2, EXP_POINT_POWER, 2, ITEM_DROP_POWER, 2, ENCOUNTER_POWER, -2), Map.ofEntries(Map.entry(NORMAL, 5), Map.entry(FIGHTING, 5), Map.entry(FLYING, 5), Map.entry(POISON, 5), Map.entry(GROUND, 5), Map.entry(ROCK, 5), Map.entry(BUG, 5), Map.entry(GHOST, 5), Map.entry(STEEL, 5), Map.entry(FIRE, 5), Map.entry(WATER, 5), Map.entry(GRASS, 5), Map.entry(ELECTRIC, 5), Map.entry(PSYCHIC, 5), Map.entry(ICE, 5), Map.entry(DRAGON, 5), Map.entry(DARK, 5), Map.entry(FAIRY, 5)),3));
    public static final Supplier<Item> CONDIMENT_BITTER_HERBA_MYSTICA = RegistryHelper.registerItem("bitter_herba_mystica", () -> new CondimentItem(new Item.Settings().maxCount(64).rarity(EPIC), Map.of(FlavorType.BITTER, 500), Map.of(PowerType.TITLE_POWER, 1000), Map.ofEntries(Map.entry(NORMAL, 250), Map.entry(FIGHTING, 250), Map.entry(FLYING, 250), Map.entry(POISON, 250), Map.entry(GROUND, 250), Map.entry(ROCK, 250), Map.entry(BUG, 250), Map.entry(GHOST, 250), Map.entry(STEEL, 250), Map.entry(FIRE, 250), Map.entry(WATER, 250), Map.entry(GRASS, 250), Map.entry(ELECTRIC, 250), Map.entry(PSYCHIC, 250), Map.entry(ICE, 250), Map.entry(DRAGON, 250), Map.entry(DARK, 250), Map.entry(FAIRY, 250))));

    static {
        //Ingredients
        registerIngredient("apple", Map.of(SWEET, 4, SOUR, 3, BITTER, 1), Map.of(EGG_POWER, 4, CATCHING_POWER, -1, ITEM_DROP_POWER, 7, HUMUNGO_POWER, -5), Map.of(FLYING, 7, STEEL, 7, ICE, 7), Rarity.COMMON, 3);
        registerIngredient("avocado", Map.of(SWEET, 3, SOUR, 1), Map.of(CATCHING_POWER, 4, RAID_POWER, -1, ENCOUNTER_POWER, 7), Map.of(DRAGON, 6), Rarity.UNCOMMON, 3);
        registerIngredient("bacon", Map.of(SWEET, 1, SALTY, 5, SOUR, 1, BITTER, 4), Map.of(CATCHING_POWER, 4, RAID_POWER, -1, ENCOUNTER_POWER, 7), Map.of(ROCK, 6), Rarity.COMMON, 3);
        registerIngredient("banana", Map.of(SWEET, 4, SOUR, 1), Map.of(EGG_POWER, 4, CATCHING_POWER, -1, ITEM_DROP_POWER, 7, HUMUNGO_POWER, -5), Map.of(NORMAL, 7, BUG, 7, ELECTRIC, 7), Rarity.COMMON, 3);
        registerIngredient("basil", Map.of(SALTY, 1, SOUR, 1, BITTER, 4), Map.of(EGG_POWER, 2, RAID_POWER, 2, ENCOUNTER_POWER, -2), Map.of(FIRE, 1, WATER, 1, GRASS, 1, ELECTRIC, 1, PSYCHIC, 1, ICE, 1, DRAGON, 1, DARK, 1, FAIRY, 1), Rarity.COMMON, 4);
        //registerIngredient("cheese", Map.of(SWEET, 1, SALTY, 3), Map.of(CATCHING_POWER, 2, EXP_POINT_POWER, 2, ITEM_DROP_POWER, 2, ENCOUNTER_POWER, -2), Map.ofEntries(Map.entry(NORMAL, 5), Map.entry(FIGHTING, 5), Map.entry(FLYING, 5), Map.entry(POISON, 5), Map.entry(GROUND, 5), Map.entry(ROCK, 5), Map.entry(BUG, 5), Map.entry(GHOST, 5), Map.entry(STEEL, 5), Map.entry(FIRE, 5), Map.entry(WATER, 5), Map.entry(GRASS, 5), Map.entry(ELECTRIC, 5), Map.entry(PSYCHIC, 5), Map.entry(ICE, 5), Map.entry(DRAGON, 5), Map.entry(DARK, 5), Map.entry(FAIRY, 5)), Rarity.COMMON, 3);
        registerIngredient("cherry_tomato", Map.of(SWEET, 3, SOUR, 5, BITTER, 1), Map.of(CATCHING_POWER, 4, RAID_POWER, -1, ENCOUNTER_POWER, 7), Map.of(BUG, 6), Rarity.COMMON, 3);
        registerIngredient("chorizo", Map.of(SALTY, 4, BITTER, 2, HOT, 4), Map.of(EXP_POINT_POWER, 7, ITEM_DROP_POWER, -1, ENCOUNTER_POWER, 4), Map.of(NORMAL, 12, POISON, 12, BUG, 12, FIRE, 12, ELECTRIC, 12, DRAGON, 12), Rarity.UNCOMMON, 3);
        registerIngredient("cucumber", Map.of(SOUR, 1, BITTER, 1), Map.of(CATCHING_POWER, 4, RAID_POWER, -1, ENCOUNTER_POWER, 7), Map.of(WATER, 6), Rarity.COMMON, 3);
        registerIngredient("egg", Map.of(SWEET, 1, SALTY, 2, BITTER, 1), Map.of(EXP_POINT_POWER, 7, ITEM_DROP_POWER, -1, ENCOUNTER_POWER, 4), Map.of(FLYING, 12, ROCK, 12, STEEL, 12, GRASS, 12, ICE, 12, FAIRY, 12), Rarity.COMMON, 3);
        registerIngredient("fried_fillet", Map.of(SWEET, 2, SALTY, 3, BITTER, 3), Map.of(CATCHING_POWER, 21, RAID_POWER, 12, ENCOUNTER_POWER, -3), Map.of(NORMAL, 20, FLYING, 20, GROUND, 20, BUG, 20, STEEL, 20, WATER, 20, ELECTRIC, 20, ICE, 20, DARK, 20), Rarity.RARE, 1);
        registerIngredient("green_bell_pepper", Map.of(SWEET, 1, SOUR, 1, BITTER, 5), Map.of(CATCHING_POWER, 4, RAID_POWER, -1, ENCOUNTER_POWER, 7), Map.of(POISON, 6), Rarity.UNCOMMON, 3);
        registerIngredient("ham", Map.of(SWEET, 1, SALTY, 5), Map.of(CATCHING_POWER, 4, RAID_POWER, -1, ENCOUNTER_POWER, 7), Map.of(GROUND, 6), Rarity.COMMON, 3);
        registerIngredient("hamburger", Map.of(SWEET, 6, SALTY, 12, BITTER, 9), Map.of(CATCHING_POWER, 12, RAID_POWER, -3, ENCOUNTER_POWER, 21), Map.of(STEEL, 18), Rarity.RARE, 1);
        registerIngredient("herbed_sausage", Map.of(SWEET, 1, SALTY, 4, BITTER, 4), Map.of(EXP_POINT_POWER, 7, ITEM_DROP_POWER, -1, ENCOUNTER_POWER, 4), Map.of(FIGHTING, 12, GROUND, 12, GHOST, 12, WATER, 12, PSYCHIC, 12, DARK, 12), Rarity.RARE, 3);
        registerIngredient("jalapeno", Map.of(SOUR, 2, HOT, 5), Map.of(EGG_POWER, 4, CATCHING_POWER, -1, ITEM_DROP_POWER, 7, HUMUNGO_POWER, -5), Map.of(ROCK, 7, GRASS, 7, FAIRY, 7), Rarity.UNCOMMON, 3);
        registerIngredient("kiwi", Map.of(SWEET, 2, SOUR, 5, BITTER, 1), Map.of(EGG_POWER, 4, CATCHING_POWER, -1, ITEM_DROP_POWER, 7, HUMUNGO_POWER, -5), Map.of(POISON, 7, FIRE, 7, DRAGON, 7), Rarity.COMMON, 3);
        registerIngredient("klawf_stick", Map.of(SWEET, 4, SALTY, 4), Map.of(CATCHING_POWER, 4, RAID_POWER, -1, ENCOUNTER_POWER, 7), Map.of(ICE, 6), Rarity.UNCOMMON, 3);
        registerIngredient("lettuce", Map.of(SWEET, 1, BITTER, 2), Map.of(CATCHING_POWER, 4, RAID_POWER, -1, ENCOUNTER_POWER, 7), Map.of(GRASS, 6), Rarity.COMMON, 3);
        registerIngredient("noodles", Map.of(SALTY, 4), Map.of(HUMUNGO_POWER, 21, TEENSY_POWER, -3, ENCOUNTER_POWER, 12), Map.of(POISON, 30, GROUND, 30, ROCK, 30, ELECTRIC, 30, PSYCHIC, 30, ICE, 30), Rarity.RARE, 1);
        registerIngredient("onion", Map.of(SWEET, 2, BITTER, 1, HOT, 3), Map.of(CATCHING_POWER, 4, RAID_POWER, -1, ENCOUNTER_POWER, 7), Map.of(PSYCHIC, 6), Rarity.COMMON, 3);
        registerIngredient("pickle", Map.of(SWEET, 1, SOUR, 4, BITTER, 2), Map.of(CATCHING_POWER, 4, RAID_POWER, -1, ENCOUNTER_POWER, 7), Map.of(FIGHTING, 6), Rarity.COMMON, 3);
        registerIngredient("pineapple", Map.of(SWEET, 3, SOUR, 5, BITTER, 1), Map.of(EGG_POWER, 4, CATCHING_POWER, -1, ITEM_DROP_POWER, 7, HUMUNGO_POWER, -5), Map.of(GROUND, 7, WATER, 7, DARK, 7), Rarity.UNCOMMON, 3);
        registerIngredient("potato_salad", Map.of(SWEET, 2, SALTY, 3, SOUR, 4, BITTER, 1), Map.of(HUMUNGO_POWER, 21, TEENSY_POWER, -3, ENCOUNTER_POWER, 12), Map.of(BUG, 30, GHOST, 30, STEEL, 30, DRAGON, 30, DARK, 30, FAIRY, 30), Rarity.RARE, 1);
        registerIngredient("potato_tortilla", Map.of(SWEET, 3, SALTY, 4, SOUR, 1, BITTER, 3, HOT, 1), Map.of(CATCHING_POWER, 21, RAID_POWER, 12, ENCOUNTER_POWER, -3), Map.of(FIGHTING, 20, POISON, 20, ROCK, 20, GHOST, 20, FIRE, 20, GRASS, 20, PSYCHIC, 20, DRAGON, 20, FAIRY, 20), Rarity.RARE, 1);
        registerIngredient("prosciutto", Map.of(SWEET, 2, SALTY, 4, SOUR, 1), Map.of(CATCHING_POWER, 4, RAID_POWER, -1, ENCOUNTER_POWER, 7), Map.of(FLYING, 6), Rarity.UNCOMMON, 3);
        registerIngredient("red_bell_pepper", Map.of(SWEET, 1, SOUR, 1, BITTER, 3), Map.of(CATCHING_POWER, 4, RAID_POWER, -1, ENCOUNTER_POWER, 7), Map.of(FIRE, 6), Rarity.UNCOMMON, 3);
        registerIngredient("red_onion", Map.of(SWEET, 3, BITTER, 1), Map.of(CATCHING_POWER, 4, RAID_POWER, -1, ENCOUNTER_POWER, 7), Map.of(GHOST, 6), Rarity.UNCOMMON, 3);
        registerIngredient("rice", Map.of(SWEET, 3, SOUR, 1), Map.of(HUMUNGO_POWER, 21, TEENSY_POWER, -3, ENCOUNTER_POWER, 12), Map.of(NORMAL, 30, FIGHTING, 30, FLYING, 30, FIRE, 30, WATER, 30, GRASS, 30), Rarity.RARE, 1);
        registerIngredient("smoked_fillet", Map.of(SWEET, 1, SALTY, 3, SOUR, 2, BITTER, 3), Map.of(CATCHING_POWER, 4, RAID_POWER, -1, ENCOUNTER_POWER, 7), Map.of(DARK, 6), Rarity.UNCOMMON, 3);
        registerIngredient("strawberry", Map.of(SWEET, 4, SOUR, 4), Map.of(EGG_POWER, 4, CATCHING_POWER, -1, ITEM_DROP_POWER, 7, HUMUNGO_POWER, -5), Map.of(FIGHTING, 7, GHOST, 7, PSYCHIC, 7), Rarity.COMMON, 3);
        registerIngredient("tofu", Map.of(SWEET, 3), Map.of(CATCHING_POWER, 4, RAID_POWER, -1, ENCOUNTER_POWER, 7), Map.of(NORMAL, 6), Rarity.COMMON, 3);
        registerIngredient("tomato", Map.of(SWEET, 2, SOUR, 4, BITTER, 1), Map.of(CATCHING_POWER, 4, RAID_POWER, -1, ENCOUNTER_POWER, 7), Map.of(FAIRY, 6), Rarity.COMMON, 3);
        registerIngredient("watercress", Map.of(SALTY, 1, SOUR, 2, BITTER, 5, HOT, 1), Map.of(EGG_POWER, 2, RAID_POWER, 2, ENCOUNTER_POWER, -2), Map.of(NORMAL, 1, FIGHTING, 1, FLYING, 1, POISON, 1, GROUND, 1, ROCK, 1, BUG, 1, GHOST, 1, STEEL, 1), Rarity.COMMON, 3);
        registerIngredient("yellow_bell_pepper", Map.of(SWEET, 1, SOUR, 1, BITTER, 3), Map.of(CATCHING_POWER, 4, RAID_POWER, -1, ENCOUNTER_POWER, 7), Map.of(ELECTRIC, 6), Rarity.UNCOMMON, 3);

        //Condiments
        //registerCondiment("bitter_herba_mystica",
        //        Map.of(FlavorType.BITTER, 500),
        //        Map.of(PowerType.TITLE_POWER, 1000, PowerType.SPARKLING_POWER, 1000),
        //        Map.ofEntries(
        //                Map.entry(NORMAL, 250),
        //                Map.entry(FIGHTING, 250),
        //                Map.entry(FLYING, 250),
        //                Map.entry(POISON, 250),
        //                Map.entry(GROUND, 250),
        //                Map.entry(ROCK, 250),
        //                Map.entry(BUG, 250),
        //                Map.entry(GHOST, 250),
        //                Map.entry(STEEL, 250),
        //                Map.entry(FIRE, 250),
        //                Map.entry(WATER, 250),
        //                Map.entry(GRASS, 250),
        //                Map.entry(ELECTRIC, 250),
        //                Map.entry(PSYCHIC, 250),
        //                Map.entry(ICE, 250),
        //                Map.entry(DRAGON, 250),
        //                Map.entry(DARK, 250),
        //                Map.entry(FAIRY, 250)
        //        ),
        //        EPIC
        //);

        registerCondiment("butter",
                Map.of(SWEET, 12, SALTY, 12),
                Map.of(EGG_POWER, -3, EXP_POINT_POWER, 12, RAID_POWER, 21),
                Map.of(BUG, 2, GHOST, 2),
                UNCOMMON
        );

        registerCondiment("chili_sauce",
                Map.of(SWEET, 8, SALTY, 12, SOUR, 8, HOT, 20),
                Map.of(EGG_POWER, -3, EXP_POINT_POWER, 12, RAID_POWER, 21),
                Map.of(WATER, 2, GRASS, 2),
                UNCOMMON
        );

        registerCondiment("cream_cheese",
                Map.of(SWEET, 12, SALTY, 12, SOUR, 12),
                Map.of(EGG_POWER, 5, EXP_POINT_POWER, -3, ITEM_DROP_POWER, 12, TEENSY_POWER, -15),
                Map.of(BUG, 4, STEEL, 4, WATER, 4),
                UNCOMMON
        );

        registerCondiment("curry_powder",
                Map.of(SWEET, 4, SALTY, 4, SOUR, 4, BITTER, 12, HOT, 30),
                Map.of(HUMUNGO_POWER, -3, TEENSY_POWER, 21, ENCOUNTER_POWER, 12),
                Map.of(BUG, 2, GHOST, 2, STEEL, 2, FIRE, 2, WATER, 2, GRASS, 2),
                RARE
        );

        registerCondiment("horseradish",
                Map.of(SWEET, 4, HOT, 16),
                Map.of(HUMUNGO_POWER, -3, TEENSY_POWER, 21, ENCOUNTER_POWER, 12),
                Map.of(NORMAL, 2, FIGHTING, 2, FLYING, 2, POISON, 2, GROUND, 2, ROCK, 2),
                RARE
        );

        registerCondiment("jam",
                Map.of(SWEET, 16, SALTY, 4, SOUR, 16),
                Map.of(EGG_POWER, 5, EXP_POINT_POWER, -3, ITEM_DROP_POWER, 12, TEENSY_POWER, -15),
                Map.of(ELECTRIC, 4, ICE, 4, DARK, 4),
                COMMON
        );

        registerCondiment("ketchup",
                Map.of(SWEET, 8, SALTY, 16, SOUR, 16),
                Map.of(EGG_POWER, -3, EXP_POINT_POWER, 12, RAID_POWER, 21),
                Map.of(FLYING, 2, POISON, 2),
                COMMON
        );

        registerCondiment("marmalade",
                Map.of(SWEET, 12, SALTY, 4, SOUR, 16, BITTER, 20),
                Map.of(EGG_POWER, 5, EXP_POINT_POWER, -3, ITEM_DROP_POWER, 12, TEENSY_POWER, -15),
                Map.of(FIGHTING, 4, POISON, 4, ROCK, 4),
                UNCOMMON
        );

        registerCondiment("mayonnaise",
                Map.of(SALTY, 8, SOUR, 20),
                Map.of(EGG_POWER, -3, EXP_POINT_POWER, 12, RAID_POWER, 21),
                Map.of(NORMAL, 2, FIGHTING, 2),
                COMMON
        );

        registerCondiment("mustard",
                Map.of(SWEET, 4, SALTY, 8, SOUR, 8, BITTER, 8, HOT, 16),
                Map.of(EGG_POWER, -3, EXP_POINT_POWER, 12, RAID_POWER, 21),
                Map.of(GROUND, 2, ROCK, 2),
                COMMON
        );

        registerCondiment("olive_oil",
                Map.of(SOUR, 4, BITTER, 4),
                Map.of(EGG_POWER, 5, EXP_POINT_POWER, -3, ITEM_DROP_POWER, 12, TEENSY_POWER, -15),
                Map.of(GHOST, 4, FIRE, 4, GRASS, 4),
                UNCOMMON
        );

        registerCondiment("peanut_butter",
                Map.of(SWEET, 16, SALTY, 12),
                Map.of(EGG_POWER, -3, EXP_POINT_POWER, 12, RAID_POWER, 21),
                Map.of(STEEL, 2, FIRE, 2),
                UNCOMMON
        );

        registerCondiment("pepper",
                Map.of(SALTY, 4, BITTER, 8, HOT, 16),
                Map.of(EGG_POWER, -3, EXP_POINT_POWER, 12, RAID_POWER, 21),
                Map.of(ICE, 2, DRAGON, 2),
                COMMON
        );

        registerCondiment("salty_herba_mystica",
                Map.of(FlavorType.SALTY, 500),
                Map.of(PowerType.TITLE_POWER, 1000),
                Map.ofEntries(
                        Map.entry(NORMAL, 250),
                        Map.entry(FIGHTING, 250),
                        Map.entry(FLYING, 250),
                        Map.entry(POISON, 250),
                        Map.entry(GROUND, 250),
                        Map.entry(ROCK, 250),
                        Map.entry(BUG, 250),
                        Map.entry(GHOST, 250),
                        Map.entry(STEEL, 250),
                        Map.entry(FIRE, 250),
                        Map.entry(WATER, 250),
                        Map.entry(GRASS, 250),
                        Map.entry(ELECTRIC, 250),
                        Map.entry(PSYCHIC, 250),
                        Map.entry(ICE, 250),
                        Map.entry(DRAGON, 250),
                        Map.entry(DARK, 250),
                        Map.entry(FAIRY, 250)
                ),
                EPIC
        );

        registerCondiment("salt",
                Map.of(SALTY, 20, BITTER, 4),
                Map.of(EGG_POWER, -3, EXP_POINT_POWER, 12, RAID_POWER, 21),
                Map.of(ELECTRIC, 2, PSYCHIC, 2),
                COMMON
        );

        registerCondiment("sour_herba_mystica",
                Map.of(FlavorType.SOUR, 500),
                Map.of(PowerType.TITLE_POWER, 1000),
                Map.ofEntries(
                        Map.entry(NORMAL, 250),
                        Map.entry(FIGHTING, 250),
                        Map.entry(FLYING, 250),
                        Map.entry(POISON, 250),
                        Map.entry(GROUND, 250),
                        Map.entry(ROCK, 250),
                        Map.entry(BUG, 250),
                        Map.entry(GHOST, 250),
                        Map.entry(STEEL, 250),
                        Map.entry(FIRE, 250),
                        Map.entry(WATER, 250),
                        Map.entry(GRASS, 250),
                        Map.entry(ELECTRIC, 250),
                        Map.entry(PSYCHIC, 250),
                        Map.entry(ICE, 250),
                        Map.entry(DRAGON, 250),
                        Map.entry(DARK, 250),
                        Map.entry(FAIRY, 250)
                ),
                EPIC
        );

        registerCondiment("spicy_herba_mystica",
                Map.of(FlavorType.HOT, 500),
                Map.of(PowerType.TITLE_POWER, 1000),
                Map.ofEntries(
                        Map.entry(NORMAL, 250),
                        Map.entry(FIGHTING, 250),
                        Map.entry(FLYING, 250),
                        Map.entry(POISON, 250),
                        Map.entry(GROUND, 250),
                        Map.entry(ROCK, 250),
                        Map.entry(BUG, 250),
                        Map.entry(GHOST, 250),
                        Map.entry(STEEL, 250),
                        Map.entry(FIRE, 250),
                        Map.entry(WATER, 250),
                        Map.entry(GRASS, 250),
                        Map.entry(ELECTRIC, 250),
                        Map.entry(PSYCHIC, 250),
                        Map.entry(ICE, 250),
                        Map.entry(DRAGON, 250),
                        Map.entry(DARK, 250),
                        Map.entry(FAIRY, 250)
                ),
                EPIC
        );

        registerCondiment("sweet_herba_mystica",
                Map.of(FlavorType.SWEET, 500),
                Map.of(PowerType.TITLE_POWER, 1000),
                Map.ofEntries(
                        Map.entry(NORMAL, 250),
                        Map.entry(FIGHTING, 250),
                        Map.entry(FLYING, 250),
                        Map.entry(POISON, 250),
                        Map.entry(GROUND, 250),
                        Map.entry(ROCK, 250),
                        Map.entry(BUG, 250),
                        Map.entry(GHOST, 250),
                        Map.entry(STEEL, 250),
                        Map.entry(FIRE, 250),
                        Map.entry(WATER, 250),
                        Map.entry(GRASS, 250),
                        Map.entry(ELECTRIC, 250),
                        Map.entry(PSYCHIC, 250),
                        Map.entry(ICE, 250),
                        Map.entry(DRAGON, 250),
                        Map.entry(DARK, 250),
                        Map.entry(FAIRY, 250)
                ),
                EPIC
        );

        registerCondiment("vinegar",
                Map.of(SWEET, 4, SOUR, 20, BITTER, 4),
                Map.of(EGG_POWER, 5, EXP_POINT_POWER, -3, ITEM_DROP_POWER, 12, TEENSY_POWER, -15),
                Map.of(PSYCHIC, 4, DRAGON, 4, FAIRY, 4),
                UNCOMMON
        );

        registerCondiment("wasabi",
                Map.of(SWEET, 4, SALTY, 4, HOT, 20),
                Map.of(HUMUNGO_POWER, -3, TEENSY_POWER, 21, ENCOUNTER_POWER, 12),
                Map.of(ELECTRIC, 2, PSYCHIC, 2, ICE, 2, DRAGON, 2, DARK, 2, FAIRY, 2),
                UNCOMMON
        );

        registerCondiment("whipped_cream",
                Map.of(SWEET, 20),
                Map.of(EGG_POWER, 5, EXP_POINT_POWER, -3, ITEM_DROP_POWER, 12, TEENSY_POWER, -15),
                Map.of(NORMAL, 4, FLYING, 4, GROUND, 4),
                UNCOMMON
        );

        registerCondiment("yogurt",
                Map.of(SWEET, 16, SOUR, 16),
                Map.of(EGG_POWER, -3, EXP_POINT_POWER, 12, RAID_POWER, 21),
                Map.of(DARK, 2, FAIRY, 2),
                UNCOMMON
        );

    }

    private static void registerIngredient(String name, Map<FlavorType, Integer> flavorValues, Map<PowerType, Integer> powerValues, Map<ElementType, Integer> typeValues, Rarity rarity, int pieces) {
        Supplier<Item> item = RegistryHelper.registerItem(name, () -> new IngredientItem(new Item.Settings().maxCount(64).rarity(rarity), flavorValues, powerValues, typeValues, pieces));
        INGREDIENT_ITEMS.put(name, item);
    }

    private static void registerCondiment(String name, Map<FlavorType, Integer> flavorValues, Map<PowerType, Integer> powerValues, Map<ElementType, Integer> typeValues, Rarity rarity) {
        Supplier<Item> item = RegistryHelper.registerItem(name, () -> new CondimentItem(new Item.Settings().maxCount(64).rarity(rarity), flavorValues, powerValues, typeValues));
        CONDIMENT_ITEMS.put(name, item);
    }

    public static void addItemsToItemGroup() {
        // Add all ingredients to the ingredient item group
        INGREDIENT_ITEMS.forEach((name, itemSupplier) ->
                RegistryHelper.addToItemGroup(ItemGroupsInit.INGREDIENTS_ITEMS_TAB, itemSupplier.get())
        );

        // Add all condiments to the condiment item group
        CONDIMENT_ITEMS.forEach((name, itemSupplier) ->
                RegistryHelper.addToItemGroup(ItemGroupsInit.CONDIMENTS_ITEMS_TAB, itemSupplier.get())
        );

        RegistryHelper.addToItemGroup(ItemGroupsInit.INGREDIENTS_ITEMS_TAB, INGREDIENT_CHEESE.get());
        RegistryHelper.addToItemGroup(ItemGroupsInit.CONDIMENTS_ITEMS_TAB, CONDIMENT_BITTER_HERBA_MYSTICA.get());


        RegistryHelper.addToItemGroup(ItemGroupsInit.PICNIC_TABLE_ITEMS_TAB, ACACIA_SANDWICH_TABLE_ITEM.get());
        RegistryHelper.addToItemGroup(ItemGroupsInit.PICNIC_TABLE_ITEMS_TAB, BAMBOO_SANDWICH_TABLE_ITEM.get());
        RegistryHelper.addToItemGroup(ItemGroupsInit.PICNIC_TABLE_ITEMS_TAB, BIRCH_SANDWICH_TABLE_ITEM.get());
        RegistryHelper.addToItemGroup(ItemGroupsInit.PICNIC_TABLE_ITEMS_TAB, CHERRY_SANDWICH_TABLE_ITEM.get());
        RegistryHelper.addToItemGroup(ItemGroupsInit.PICNIC_TABLE_ITEMS_TAB, CRIMSON_SANDWICH_TABLE_ITEM.get());
        RegistryHelper.addToItemGroup(ItemGroupsInit.PICNIC_TABLE_ITEMS_TAB, DARK_OAK_SANDWICH_TABLE_ITEM.get());
        RegistryHelper.addToItemGroup(ItemGroupsInit.PICNIC_TABLE_ITEMS_TAB, JUNGLE_SANDWICH_TABLE_ITEM.get());
        RegistryHelper.addToItemGroup(ItemGroupsInit.PICNIC_TABLE_ITEMS_TAB, MANGROVE_SANDWICH_TABLE_ITEM.get());
        RegistryHelper.addToItemGroup(ItemGroupsInit.PICNIC_TABLE_ITEMS_TAB, OAK_SANDWICH_TABLE_ITEM.get());
        RegistryHelper.addToItemGroup(ItemGroupsInit.PICNIC_TABLE_ITEMS_TAB, SPRUCE_SANDWICH_TABLE_ITEM.get());
        RegistryHelper.addToItemGroup(ItemGroupsInit.PICNIC_TABLE_ITEMS_TAB, WARPED_SANDWICH_TABLE_ITEM.get());

    }

    public static void init() {
    }
}

