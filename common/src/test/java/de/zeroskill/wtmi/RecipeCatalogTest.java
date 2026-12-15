package de.zeroskill.wtmi;

import de.zeroskill.wtmi.calculator.CalcFlavor;
import de.zeroskill.wtmi.calculator.CalcPowerType;
import de.zeroskill.wtmi.calculator.CalculatorInput;
import de.zeroskill.wtmi.calculator.CalculatorResult;
import de.zeroskill.wtmi.calculator.CondimentDefinition;
import de.zeroskill.wtmi.calculator.FixedRecipeDefinition;
import de.zeroskill.wtmi.calculator.IngredientDefinition;
import de.zeroskill.wtmi.calculator.SandwichCalculator;
import de.zeroskill.wtmi.calculator.SandwichCatalog;
import de.zeroskill.wtmi.data.WtmiDataLoader;
import de.zeroskill.wtmi.data.WtmiDataSnapshot;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies the complete bundled Scarlet/Violet datapack catalog:
 * - 35 fillings
 * - 23 condiments (including wtmi:yogurt, fixed mustard BITTER:8, and Herba Mystica Title:1000 only)
 * - 151 fixed recipes (#1-#151) with zero gaps, zero duplicates, valid item refs, and exact evaluation
 */
class RecipeCatalogTest {

    private static WtmiDataSnapshot snapshot;
    private static SandwichCatalog catalog;

    @BeforeAll
    static void loadBundledDatapack() {
        Path dataRoot = Path.of("src/main/resources/data").toAbsolutePath();
        WtmiDataLoader.LoadResult result = WtmiDataLoader.loadFromDirectories(List.of(dataRoot));
        assertTrue(result.isSuccess(), () -> "Bundled datapack failed validation: " + result.errors());
        snapshot = result.snapshot().orElseThrow();
        catalog = snapshot.catalog();
    }

    @Test
    void bundledIngredientsAndCondimentsCompleteAndVerified() {
        assertEquals(35, catalog.ingredientsById().size(), "Expected exactly 35 SV fillings");
        assertEquals(23, catalog.condimentsById().size(), "Expected exactly 23 SV condiments");

        // Verify wtmi:yogurt exists and has SV values
        CondimentDefinition yogurt = catalog.findCondiment("wtmi:yogurt").orElseThrow();
        assertEquals(16, yogurt.flavorValue(CalcFlavor.SWEET));
        assertEquals(16, yogurt.flavorValue(CalcFlavor.SOUR));
        assertEquals(21, yogurt.powerValue(CalcPowerType.RAID_POWER));

        // Verify wtmi:mustard has fixed BITTER: 8
        CondimentDefinition mustard = catalog.findCondiment("wtmi:mustard").orElseThrow();
        assertEquals(8, mustard.flavorValue(CalcFlavor.BITTER));
        assertEquals(16, mustard.flavorValue(CalcFlavor.HOT));

        // Verify all 5 Herba Mystica have Title:1000 and NO Sparkling:1000
        int herbaCount = 0;
        for (CondimentDefinition cond : catalog.condimentsById().values()) {
            if (cond.isHerba()) {
                herbaCount++;
                assertEquals(1000, cond.powerValue(CalcPowerType.TITLE_POWER), cond.id() + " must have Title:1000");
                assertEquals(0, cond.powerValue(CalcPowerType.SPARKLING_POWER), cond.id() + " must NOT have Sparkling base power");
            }
        }
        assertEquals(5, herbaCount, "Expected exactly 5 Herba Mystica condiments");
    }

    @Test
    void all151RecipesPresentWithZeroGapsZeroDuplicatesAndValidEvaluation() {
        List<FixedRecipeDefinition> recipes = catalog.recipes();
        assertEquals(151, recipes.size(), "Expected exactly 151 fixed SV recipes");

        Set<Integer> seenNumbers = new HashSet<>();
        for (FixedRecipeDefinition recipe : recipes) {
            assertTrue(recipe.recipeNumber() >= 1 && recipe.recipeNumber() <= 151,
                    "Recipe number out of 1..151 range: " + recipe.id());
            assertTrue(seenNumbers.add(recipe.recipeNumber()),
                    "Duplicate recipe number: " + recipe.recipeNumber());
            assertTrue(recipe.isEnabled(), "Bundled recipe should be enabled: " + recipe.id());

            List<CalculatorInput.FillingEntry> fillingEntries = new ArrayList<>();
            for (String fillingId : recipe.fillings()) {
                IngredientDefinition def = catalog.findIngredient(fillingId)
                        .orElseThrow(() -> new AssertionError("Recipe #" + recipe.recipeNumber() + " references unknown filling " + fillingId));
                fillingEntries.add(new CalculatorInput.FillingEntry(def.id(), def.defaultPieces()));
            }
            for (String condimentId : recipe.condiments()) {
                assertTrue(catalog.findCondiment(condimentId).isPresent(),
                        "Recipe #" + recipe.recipeNumber() + " references unknown condiment " + condimentId);
            }

            CalculatorResult res = SandwichCalculator.calculate(
                    new CalculatorInput(fillingEntries, recipe.condiments(), true),
                    catalog
            );
            assertTrue(res.isValid(), "Recipe #" + recipe.recipeNumber() + " did not evaluate validly");
            assertEquals(3, res.stars(), "Preset recipe #" + recipe.recipeNumber() + " must be 3*");
            assertEquals(recipe.recipeNumber(), res.matchedPresetNumber(), "Preset match mismatch for #" + recipe.recipeNumber());
            assertEquals(recipe.powers(), res.powers(), "Powers mismatch for #" + recipe.recipeNumber() + " (" + recipe.name() + ")");
        }

        assertEquals(151, seenNumbers.size(), "Expected all numbers 1..151 without gaps");
    }

    @Test
    void all36CustomEquivalentBaseRecipesMatchPureCustomFormula() {
        // The 36 SV recipes where custom calculation equals the preset ROM table
        Set<Integer> customMatchingNumbers = Set.of(
                1, 12, 16, 20, 24, 28, 32, 36, 40, 44, 48, 52, 56, 60, 64, 68, 72, 76,
                80, 84, 88, 92, 96, 100, 104, 108, 112, 116, 120, 124, 128, 132, 136, 140, 144, 148
        );

        SandwichCatalog customOnlyCatalog = new SandwichCatalog(
                catalog.ingredientsById(),
                catalog.condimentsById(),
                Collections.emptyList(),
                catalog.rules()
        );

        int verified = 0;
        for (FixedRecipeDefinition recipe : catalog.recipes()) {
            if (!customMatchingNumbers.contains(recipe.recipeNumber())) {
                continue;
            }
            List<CalculatorInput.FillingEntry> fillingEntries = new ArrayList<>();
            for (String fillingId : recipe.fillings()) {
                IngredientDefinition def = catalog.findIngredient(fillingId).orElseThrow();
                fillingEntries.add(new CalculatorInput.FillingEntry(def.id(), def.defaultPieces()));
            }
            CalculatorResult customRes = SandwichCalculator.calculate(
                    new CalculatorInput(fillingEntries, recipe.condiments(), true),
                    customOnlyCatalog
            );
            assertEquals(recipe.powers(), customRes.powers(),
                    "Custom formula diverged on custom-equivalent recipe #" + recipe.recipeNumber() + " (" + recipe.name() + ")");
            verified++;
        }
        assertEquals(36, verified);
    }

    @Test
    void villagerTradesLoadedAndIncludeYogurt() {
        assertFalse(snapshot.enabledTrades().isEmpty(), "Expected bundled villager trades");
        assertTrue(snapshot.tradesById().containsKey("wtmi:lvl1_yogurt"), "Expected wtmi:lvl1_yogurt trade");
    }
}
