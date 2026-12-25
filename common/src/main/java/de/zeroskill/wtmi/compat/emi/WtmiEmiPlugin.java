package de.zeroskill.wtmi.compat.emi;

import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.calculator.FixedRecipeDefinition;
import de.zeroskill.wtmi.calculator.SandwichCatalog;
import de.zeroskill.wtmi.client.screen.SandwichScreen;
import de.zeroskill.wtmi.data.WtmiDataManager;
import de.zeroskill.wtmi.init.BlockInit;
import de.zeroskill.wtmi.init.ScreenInit;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import net.minecraft.block.Block;
import net.minecraft.util.Identifier;

import java.util.List;
import java.util.function.Supplier;

/**
 * Optional EMI integration plugin for Way Too Many Ingredients.
 * Loaded only when EMI is present at runtime (registered via {@code fabric.mod.json} on Fabric
 * and {@link EmiEntrypoint} annotation scanning on NeoForge).
 */
@EmiEntrypoint
public class WtmiEmiPlugin implements EmiPlugin {
    public static final Identifier PICNIC_TABLE_CATEGORY_ID = Identifier.of(Wtmi.MOD_ID, "picnic_table");

    @Override
    public void register(EmiRegistry registry) {
        // 1. Dynamic exclusion zones for SandwichScreen side panels (Recipe Browser + Preview)
        registry.addExclusionArea(SandwichScreen.class, (screen, consumer) -> {
            for (int[] z : screen.getExclusionZones()) {
                consumer.accept(new Bounds(z[0], z[1], z[2], z[3]));
            }
        });

        // 2. Picnic Table recipe category & all 11 wood variants as workstations
        EmiRecipeCategory picnicCategory = new EmiRecipeCategory(
                PICNIC_TABLE_CATEGORY_ID,
                EmiStack.of(BlockInit.OAK_SANDWICH_TABLE.get())
        );
        registry.addCategory(picnicCategory);

        List<Supplier<Block>> picnicTables = List.of(
                BlockInit.OAK_SANDWICH_TABLE,
                BlockInit.SPRUCE_SANDWICH_TABLE,
                BlockInit.BIRCH_SANDWICH_TABLE,
                BlockInit.JUNGLE_SANDWICH_TABLE,
                BlockInit.ACACIA_SANDWICH_TABLE,
                BlockInit.DARK_OAK_SANDWICH_TABLE,
                BlockInit.MANGROVE_SANDWICH_TABLE,
                BlockInit.CHERRY_SANDWICH_TABLE,
                BlockInit.BAMBOO_SANDWICH_TABLE,
                BlockInit.CRIMSON_SANDWICH_TABLE,
                BlockInit.WARPED_SANDWICH_TABLE
        );
        for (Supplier<Block> table : picnicTables) {
            registry.addWorkstation(picnicCategory, EmiStack.of(table.get()));
        }

        // 3. One-click [+] recipe transfer handler into the Picnic Table
        registry.addRecipeHandler(
                ScreenInit.SANDWICH_SCREEN_HANDLER_SCREEN_HANDLER_TYPE,
                new WtmiSandwichRecipeHandler()
        );

        // 4. Register all enabled fixed sandwich recipes (151 SV defaults + custom datapack recipes)
        SandwichCatalog catalog = WtmiDataManager.getCatalog();
        for (FixedRecipeDefinition recipe : catalog.enabledRecipes()) {
            WtmiSandwichEmiRecipe emiRecipe = WtmiSandwichEmiRecipe.create(picnicCategory, recipe, catalog);
            if (emiRecipe != null) {
                registry.addRecipe(emiRecipe);
            }
        }
    }
}
