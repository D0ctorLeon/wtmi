package de.zeroskill.wtmi.util;

import de.zeroskill.wtmi.calculator.CalcElementType;
import de.zeroskill.wtmi.calculator.CalcPowerType;
import de.zeroskill.wtmi.calculator.CalculatedPower;
import de.zeroskill.wtmi.calculator.FixedRecipeDefinition;
import de.zeroskill.wtmi.calculator.SandwichCalculator;
import de.zeroskill.wtmi.calculator.SandwichCatalog;
import de.zeroskill.wtmi.data.WtmiDataManager;
import de.zeroskill.wtmi.enums.ElementType;
import de.zeroskill.wtmi.enums.PowerType;
import de.zeroskill.wtmi.misc.SandwichPower;
import de.zeroskill.wtmi.recipe.SandwichRecipe;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Compatibility facade delegating recipe lookup to {@link WtmiDataManager} and {@link SandwichCalculator}.
 */
public class SandwichRecipesUtil {

    public static Optional<SandwichRecipe> findMatchingRecipe(List<Identifier> ingredients, List<Identifier> condiments) {
        SandwichCatalog catalog = WtmiDataManager.getCatalog();
        List<String> fillingIds = ingredients.stream().map(Identifier::toString).toList();
        List<String> condimentIds = condiments.stream().map(Identifier::toString).toList();
        return SandwichCalculator.findMatchingPreset(fillingIds, condimentIds, catalog)
                .map(SandwichRecipesUtil::toLegacyRecipe);
    }

    public static List<SandwichRecipe> getAllEnabledRecipes() {
        return WtmiDataManager.getCatalog().enabledRecipes().stream()
                .map(SandwichRecipesUtil::toLegacyRecipe)
                .toList();
    }

    public static String getSandwichName(List<Identifier> ingredients, List<Identifier> condiments) {
        return findMatchingRecipe(ingredients, condiments)
                .map(SandwichRecipe::getName)
                .orElse("Custom Sandwich");
    }

    public static int getModelData(List<Identifier> ingredients, List<Identifier> condiments) {
        return findMatchingRecipe(ingredients, condiments)
                .map(SandwichRecipe::getModelData)
                .orElse(0);
    }

    public static SandwichRecipe toLegacyRecipe(FixedRecipeDefinition def) {
        List<SandwichPower> powers = new ArrayList<>(def.powers().size());
        for (CalculatedPower cp : def.powers()) {
            powers.add(toSandwichPower(cp));
        }
        return new SandwichRecipe(def.name(), def.modelData(), def.fillings(), def.condiments(), powers);
    }

    public static SandwichPower toSandwichPower(CalculatedPower cp) {
        PowerType pt = toPowerType(cp.powerType());
        ElementType et = cp.elementType() != null ? toElementType(cp.elementType()) : null;
        return new SandwichPower(pt, et, cp.level());
    }

    public static PowerType toPowerType(CalcPowerType type) {
        return PowerType.valueOf(type.name());
    }

    public static ElementType toElementType(CalcElementType type) {
        return ElementType.valueOf(type.name());
    }
}