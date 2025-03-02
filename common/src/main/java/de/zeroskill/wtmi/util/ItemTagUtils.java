package de.zeroskill.wtmi.util;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;

import static de.zeroskill.wtmi.Wtmi.MOD_ID;

public class ItemTagUtils {
    public static final TagKey<Item> CONDIMENT_TAG = TagKey.of(Registries.ITEM.getKey(), Identifier.of(MOD_ID, "condiment"));
    public static final TagKey<Item> INGREDIENT_TAG = TagKey.of(Registries.ITEM.getKey(), Identifier.of(MOD_ID, "ingredient"));
    public static final TagKey<Item> HERBA_MYSTICA_TAG = TagKey.of(Registries.ITEM.getKey(), Identifier.of(MOD_ID, "herba_mystica"));

    public static boolean isCondiment(ItemStack stack) {
        //System.out.println("Checking if " + stack.getItem().toString() + " is a condiment: " + result);
        return stack.isIn(CONDIMENT_TAG);
    }


    public static boolean isIngredient(ItemStack stack) {
        return stack.isIn(INGREDIENT_TAG);
    }

    public static boolean isHerbaMystica(ItemStack stack) {
        return stack.isIn(HERBA_MYSTICA_TAG);
    }
}
