package de.zeroskill.wtmi.calculator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Immutable fixed preset sandwich recipe definition (e.g., Scarlet/Violet #1-#151 or custom datapack recipes).
 * {@code fillings} and {@code condiments} are multisets preserving repeated items.
 */
public final class FixedRecipeDefinition {
    private final String id;
    private final int recipeNumber;
    private final String name;
    private final String translationKey;
    private final int modelData;
    private final boolean enabled;
    private final List<String> fillings;
    private final List<String> condiments;
    private final List<CalculatedPower> powers;

    public FixedRecipeDefinition(
            String id,
            int recipeNumber,
            String name,
            String translationKey,
            int modelData,
            boolean enabled,
            List<String> fillings,
            List<String> condiments,
            List<CalculatedPower> powers
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.recipeNumber = recipeNumber;
        this.name = Objects.requireNonNull(name, "name");
        this.translationKey = translationKey != null ? translationKey : "";
        this.modelData = modelData;
        this.enabled = enabled;
        this.fillings = Collections.unmodifiableList(new ArrayList<>(Objects.requireNonNull(fillings, "fillings")));
        this.condiments = Collections.unmodifiableList(new ArrayList<>(Objects.requireNonNull(condiments, "condiments")));
        this.powers = Collections.unmodifiableList(new ArrayList<>(Objects.requireNonNull(powers, "powers")));
    }

    public String id() {
        return id;
    }

    public int recipeNumber() {
        return recipeNumber;
    }

    public String name() {
        return name;
    }

    public String translationKey() {
        return translationKey;
    }

    public int modelData() {
        return modelData;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public List<String> fillings() {
        return fillings;
    }

    public List<String> condiments() {
        return condiments;
    }

    public List<CalculatedPower> powers() {
        return powers;
    }
}
