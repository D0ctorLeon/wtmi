package de.zeroskill.wtmi.calculator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Immutable catalog of fillings, condiments, fixed recipes, and calculator rules.
 * Pure Java 17 (no Minecraft or Cobblemon imports).
 */
public final class SandwichCatalog {
    private final Map<String, IngredientDefinition> ingredientsById;
    private final Map<String, IngredientDefinition> ingredientsByItemId;
    private final Map<String, CondimentDefinition> condimentsById;
    private final Map<String, CondimentDefinition> condimentsByItemId;
    private final List<FixedRecipeDefinition> recipes;
    private final Map<String, FixedRecipeDefinition> recipesById;
    private final CalculatorRules rules;

    public SandwichCatalog(
            Map<String, IngredientDefinition> ingredients,
            Map<String, CondimentDefinition> condiments,
            List<FixedRecipeDefinition> recipes,
            CalculatorRules rules
    ) {
        Objects.requireNonNull(ingredients, "ingredients");
        Objects.requireNonNull(condiments, "condiments");
        Objects.requireNonNull(recipes, "recipes");
        this.rules = Objects.requireNonNull(rules, "rules");

        Map<String, IngredientDefinition> ingById = new LinkedHashMap<>();
        Map<String, IngredientDefinition> ingByItem = new LinkedHashMap<>();
        List<String> ingKeys = new ArrayList<>(ingredients.keySet());
        Collections.sort(ingKeys);
        for (String key : ingKeys) {
            IngredientDefinition def = ingredients.get(key);
            if (def != null) {
                ingById.put(def.id(), def);
                if (def.itemId() != null && !def.itemId().isBlank()) {
                    ingByItem.put(def.itemId(), def);
                }
            }
        }
        this.ingredientsById = Collections.unmodifiableMap(ingById);
        this.ingredientsByItemId = Collections.unmodifiableMap(ingByItem);

        Map<String, CondimentDefinition> condById = new LinkedHashMap<>();
        Map<String, CondimentDefinition> condByItem = new LinkedHashMap<>();
        List<String> condKeys = new ArrayList<>(condiments.keySet());
        Collections.sort(condKeys);
        for (String key : condKeys) {
            CondimentDefinition def = condiments.get(key);
            if (def != null) {
                condById.put(def.id(), def);
                if (def.itemId() != null && !def.itemId().isBlank()) {
                    condByItem.put(def.itemId(), def);
                }
            }
        }
        this.condimentsById = Collections.unmodifiableMap(condById);
        this.condimentsByItemId = Collections.unmodifiableMap(condByItem);

        List<FixedRecipeDefinition> sortedRecipes = new ArrayList<>(recipes);
        sortedRecipes.sort(Comparator.comparingInt(FixedRecipeDefinition::recipeNumber)
                .thenComparing(FixedRecipeDefinition::id));
        this.recipes = Collections.unmodifiableList(sortedRecipes);

        Map<String, FixedRecipeDefinition> recById = new LinkedHashMap<>();
        for (FixedRecipeDefinition rec : sortedRecipes) {
            recById.put(rec.id(), rec);
        }
        this.recipesById = Collections.unmodifiableMap(recById);
    }

    public Map<String, IngredientDefinition> ingredientsById() {
        return ingredientsById;
    }

    public Map<String, CondimentDefinition> condimentsById() {
        return condimentsById;
    }

    public List<FixedRecipeDefinition> recipes() {
        return recipes;
    }

    public List<FixedRecipeDefinition> enabledRecipes() {
        List<FixedRecipeDefinition> out = new ArrayList<>();
        for (FixedRecipeDefinition rec : recipes) {
            if (rec.isEnabled()) {
                out.add(rec);
            }
        }
        return Collections.unmodifiableList(out);
    }

    public Optional<FixedRecipeDefinition> recipeById(String id) {
        return Optional.ofNullable(recipesById.get(id));
    }

    public Optional<IngredientDefinition> findIngredient(String idOrItemId) {
        if (idOrItemId == null) return Optional.empty();
        IngredientDefinition def = ingredientsById.get(idOrItemId);
        if (def != null) return Optional.of(def);
        return Optional.ofNullable(ingredientsByItemId.get(idOrItemId));
    }

    public Optional<CondimentDefinition> findCondiment(String idOrItemId) {
        if (idOrItemId == null) return Optional.empty();
        CondimentDefinition def = condimentsById.get(idOrItemId);
        if (def != null) return Optional.of(def);
        return Optional.ofNullable(condimentsByItemId.get(idOrItemId));
    }

    public CalculatorRules rules() {
        return rules;
    }
}
