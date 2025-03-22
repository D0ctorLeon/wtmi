package de.zeroskill.wtmi.util;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import de.zeroskill.wtmi.enums.ElementType;
import de.zeroskill.wtmi.enums.PowerType;
import de.zeroskill.wtmi.misc.SandwichPower;
import de.zeroskill.wtmi.recipe.SandwichRecipe;
import net.minecraft.util.Identifier;

import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.util.*;

public class SandwichRecipesUtil {

    private static final List<SandwichRecipe> recipes;

    static {
        recipes = loadRecipes();
    }

    private static List<SandwichRecipe> loadRecipes() {
        try (InputStreamReader reader = new InputStreamReader(
                Objects.requireNonNull(SandwichRecipesUtil.class.getResourceAsStream("/data/wtmi/sandwich_recipes/sandwich_recipes.json")))) {

            JsonObject jsonObject = JsonParser.parseReader(reader).getAsJsonObject();
            JsonArray jsonRecipes = jsonObject.getAsJsonArray("recipes");

            List<SandwichRecipe> loadedRecipes = new ArrayList<>();
            for (int i = 0; i < jsonRecipes.size(); i++) {
                JsonObject jsonRecipe = jsonRecipes.get(i).getAsJsonObject();

                String name = jsonRecipe.get("name").getAsString();
                int modelData = jsonRecipe.get("model_data").getAsInt();
                Type stringListType = new TypeToken<List<String>>() {}.getType();
                List<String> ingredients = new Gson().fromJson(jsonRecipe.getAsJsonArray("ingredients"), stringListType);
                List<String> condiments = new Gson().fromJson(jsonRecipe.getAsJsonArray("condiments"), stringListType);

                // Load powers DIRECTLY as SandwichPower objects
                JsonArray powersArray = jsonRecipe.getAsJsonArray("powers");
                List<SandwichPower> powers = new ArrayList<>();
                for (int j = 0; j < powersArray.size(); j++) {
                    JsonObject powerObject = powersArray.get(j).getAsJsonObject();
                    for (String key : powerObject.keySet()) {
                        int level = powerObject.get(key).getAsInt();
                        String[] parts = key.split("_");
                        // Corrected PowerType and ElementType parsing:
                        if (parts.length >= 2) { // Must have at least two parts
                            try {
                                // Join all but the last part for PowerType
                                String powerTypeStr = String.join("_", Arrays.copyOfRange(parts, 0, parts.length - 1));
                                String elementTypeStr = parts[parts.length - 1]; // Last part is ElementType

                                // Use helper methods (still recommended)
                                PowerType powerType = parsePowerType(powerTypeStr);
                                ElementType elementType = parseElementType(elementTypeStr);

                                if (powerType != null && elementType != null) {
                                    powers.add(new SandwichPower(powerType, elementType, level));
                                } // Else:  Error messages handled in parsing methods
                            } catch (IllegalArgumentException e) {
                                System.err.println("Invalid enum value in recipe: " + key + ".  Error: " + e.getMessage());
                            }
                        } else {
                            // Handle invalid key format (less than two parts)
                            System.err.println("Invalid power key format in recipe: " + key);
                        }
                    }
                }

                loadedRecipes.add(new SandwichRecipe(name, modelData, ingredients, condiments, powers));
            }
            return loadedRecipes;

        } catch (Exception e) {
            throw new RuntimeException("Failed to load sandwich recipes", e);
        }
    }

    // Helper methods for robust enum parsing (no changes needed here)
    private static PowerType parsePowerType(String powerTypeStr) {
        try {
            return PowerType.valueOf(powerTypeStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            System.err.println("Invalid PowerType: " + powerTypeStr);
            return null;
        }
    }

    private static ElementType parseElementType(String elementTypeStr) {
        try {
            return ElementType.valueOf(elementTypeStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            System.err.println("Invalid ElementType: " + elementTypeStr);
            return null;
        }
    }


    public static Optional<SandwichRecipe> findMatchingRecipe(List<Identifier> ingredients, List<Identifier> condiments) {
        for (SandwichRecipe recipe : recipes) {
            if (recipe.matches(ingredients, condiments)) {
                return Optional.of(recipe);
            }
        }
        return Optional.empty();
    }

    public static String getSandwichName(List<Identifier> ingredients, List<Identifier> condiments) {
        return findMatchingRecipe(ingredients, condiments)
                .map(SandwichRecipe::getName)
                .orElse("Custom Sandwich");
    }

    public static int getModelData(List<Identifier> ingredients, List<Identifier> condiments) {
        return findMatchingRecipe(ingredients, condiments)
                .map(SandwichRecipe::getModelData)
                .orElse(0); // Default model data if no match is found
    }
}