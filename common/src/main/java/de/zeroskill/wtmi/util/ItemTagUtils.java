package de.zeroskill.wtmi.util;

import de.zeroskill.wtmi.Wtmi;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;

import static de.zeroskill.wtmi.Wtmi.MOD_ID;

public class ItemTagUtils {
    public static final TagKey<Item> CONDIMENT_TAG = TagKey.of(Registries.ITEM.getKey(), new Identifier(MOD_ID, "condiment"));
    public static final TagKey<Item> INGREDIENT_TAG = TagKey.of(Registries.ITEM.getKey(), new Identifier(MOD_ID, "ingredient"));
    public static final TagKey<Item> HERBA_MYSTICA_TAG = TagKey.of(Registries.ITEM.getKey(), new Identifier(MOD_ID, "herba_mystica"));

    public static boolean isCondiment(ItemStack stack) {
        Wtmi.getLogger().debug("Checking if " + stack.getItem().toString() + " is a condiment: " + stack.isIn(CONDIMENT_TAG));
        return stack.isIn(CONDIMENT_TAG);
    }


    public static boolean isIngredient(ItemStack stack) {
        Wtmi.getLogger().debug("Checking if " + stack.getItem().toString() + " is a ingredient: " + stack.isIn(INGREDIENT_TAG));
        return stack.isIn(INGREDIENT_TAG);
    }

    public static boolean isHerbaMystica(ItemStack stack) {
        Wtmi.getLogger().debug("Checking if " + stack.getItem().toString() + " is a herba mystica: " + stack.isIn(HERBA_MYSTICA_TAG));
        return stack.isIn(HERBA_MYSTICA_TAG);
    }


}
