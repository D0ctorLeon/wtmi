package de.zeroskill.wtmi.recipe;

import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.misc.SandwichPower;
import de.zeroskill.wtmi.util.SandwichRecipePower;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class SandwichRecipe {

    private final String name;
    private final int modelData;
    private final List<String> ingredients;
    private final List<String> condiments;
    private final List<SandwichPower> powers; // Now directly holds SandwichPower objects

    public SandwichRecipe(String name, int modelData, List<String> ingredients, List<String> condiments, List<SandwichPower> powers) {
        this.name = name;
        this.modelData = modelData;
        this.ingredients = ingredients;
        this.condiments = condiments;
        this.powers = powers;
    }

    public String getName() {
        return name;
    }

    public int getModelData() {
        return modelData;
    }

    public List<SandwichPower> getPowers() {
        return powers;
    }

    public boolean matches(List<Identifier> inputIngredients, List<Identifier> inputCondiments) {
        // Convert recipe strings to Identifiers AND KEEP ORDER
        List<Identifier> recipeIngredientsList = ingredients.stream()
        .map(Identifier::new)
        .toList();
        List<Identifier> recipeCondimentsList = condiments.stream()
        .map(Identifier::new)
        .toList();

        // Check for equality, PRESERVING ORDER
        return recipeIngredientsList.equals(inputIngredients) && recipeCondimentsList.equals(inputCondiments);
    }

}