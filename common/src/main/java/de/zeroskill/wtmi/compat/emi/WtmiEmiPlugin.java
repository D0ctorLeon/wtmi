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
 * Optional EMI integration plugin for WTMI (MC 1.20.1 Fabric &amp; Forge).
 * Only loaded by EMI at runtime when EMI is installed; WTMI has zero runtime dependency on EMI.
 */
@EmiEntrypoint
public final class WtmiEmiPlugin implements EmiPlugin {
    public static final Identifier CATEGORY_ID = new Identifier(Wtmi.MOD_ID, "picnic_table");

    @Override
    public void register(EmiRegistry registry) {
        EmiRecipeCategory category = new EmiRecipeCategory(
                CATEGORY_ID,
                EmiStack.of(BlockInit.OAK_SANDWICH_TABLE.get())
        );
        registry.addCategory(category);

        List<Supplier<Block>> tables = List.of(
                BlockInit.OAK_SANDWICH_TABLE,
                BlockInit.BIRCH_SANDWICH_TABLE,
                BlockInit.SPRUCE_SANDWICH_TABLE,
                BlockInit.JUNGLE_SANDWICH_TABLE,
                BlockInit.ACACIA_SANDWICH_TABLE,
                BlockInit.DARK_OAK_SANDWICH_TABLE,
                BlockInit.CRIMSON_SANDWICH_TABLE,
                BlockInit.CHERRY_SANDWICH_TABLE,
                BlockInit.MANGROVE_SANDWICH_TABLE,
                BlockInit.BAMBOO_SANDWICH_TABLE,
                BlockInit.WARPED_SANDWICH_TABLE
        );
        for (Supplier<Block> table : tables) {
            registry.addWorkstation(category, EmiStack.of(table.get()));
        }

        // Dynamic exclusion zones for WTMI's side panels (Recipe Browser & Sandwich Preview)
        registry.addExclusionArea(SandwichScreen.class, (screen, consumer) -> {
            for (int[] zone : screen.getExclusionZones()) {
                consumer.accept(new Bounds(zone[0], zone[1], zone[2], zone[3]));
            }
        });

        // One-click [+] recipe transfer into the Picnic Table via server-authoritative PlaceRecipePacket
        registry.addRecipeHandler(
                ScreenInit.SANDWICH_SCREEN_HANDLER_SCREEN_HANDLER_TYPE,
                new WtmiSandwichRecipeHandler()
        );

        // Register all enabled fixed sandwich recipes (151 SV defaults + any datapack recipes)
        SandwichCatalog catalog = WtmiDataManager.getCatalog();
        int registered = 0;
        for (FixedRecipeDefinition def : catalog.enabledRecipes()) {
            WtmiSandwichEmiRecipe emiRecipe = WtmiSandwichEmiRecipe.tryCreate(category, def, catalog);
            if (emiRecipe != null) {
                registry.addRecipe(emiRecipe);
                registered++;
            }
        }
        Wtmi.LOGGER.info("[WTMI] Registered {} sandwich recipes with EMI.", registered);
    }
}
