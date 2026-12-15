package de.zeroskill.wtmi.init;

import de.zeroskill.wtmi.platform.RegistryHelper;
import net.minecraft.item.ItemGroup;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

import static de.zeroskill.wtmi.Wtmi.MOD_ID;

public class ItemGroupsInit {

    public static final RegistryKey<ItemGroup> CONDIMENTS_ITEMS_TAB = RegistryKey.of(RegistryKeys.ITEM_GROUP, new Identifier(MOD_ID, "wtmi_condiments_tab"));
    public static final RegistryKey<ItemGroup> INGREDIENTS_ITEMS_TAB = RegistryKey.of(RegistryKeys.ITEM_GROUP, new Identifier(MOD_ID, "wtmi_ingredients_tab"));
    public static final RegistryKey<ItemGroup> PICNIC_TABLE_ITEMS_TAB = RegistryKey.of(RegistryKeys.ITEM_GROUP, new Identifier(MOD_ID, "wtmi_picnic_table_tab"));

    public static void init() {
        RegistryHelper.registerItemGroup(
                CONDIMENTS_ITEMS_TAB,
                "wtmi_condiments_tab",
                "Condiments",
                ItemsInit.CONDIMENT_BITTER_HERBA_MYSTICA);

        RegistryHelper.registerItemGroup(
                INGREDIENTS_ITEMS_TAB,
                "wtmi_ingredients_tab",
                "Ingredients",
                ItemsInit.INGREDIENT_CHEESE);

        RegistryHelper.registerItemGroup(
                PICNIC_TABLE_ITEMS_TAB,
                "wtmi_picnic_table_tab",
                "Picnic Tables",
                ItemsInit.OAK_SANDWICH_TABLE_ITEM);
    }
}
