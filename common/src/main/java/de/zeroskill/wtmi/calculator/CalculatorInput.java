package de.zeroskill.wtmi.calculator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Immutable input to {@link SandwichCalculator}.
 */
public final class CalculatorInput {
    public static final class FillingEntry {
        private final String ingredientId;
        private final int pieces;

        public FillingEntry(String ingredientId, int pieces) {
            this.ingredientId = Objects.requireNonNull(ingredientId, "ingredientId");
            if (pieces < 0) {
                throw new IllegalArgumentException("pieces must be >= 0, got " + pieces);
            }
            this.pieces = pieces;
        }

        public String ingredientId() {
            return ingredientId;
        }

        public int pieces() {
            return pieces;
        }
    }

    private final List<FillingEntry> fillings;
    private final List<String> condiments;
    private final boolean topBreadOn;
    private final int explicitPlayerCount;

    public CalculatorInput(List<FillingEntry> fillings, List<String> condiments, boolean topBreadOn, int explicitPlayerCount) {
        this.fillings = Collections.unmodifiableList(new ArrayList<>(Objects.requireNonNull(fillings, "fillings")));
        this.condiments = Collections.unmodifiableList(new ArrayList<>(Objects.requireNonNull(condiments, "condiments")));
        this.topBreadOn = topBreadOn;
        this.explicitPlayerCount = Math.max(0, explicitPlayerCount);
    }

    public CalculatorInput(List<FillingEntry> fillings, List<String> condiments, boolean topBreadOn) {
        this(fillings, condiments, topBreadOn, 0);
    }

    public List<FillingEntry> fillings() {
        return fillings;
    }

    public List<String> condiments() {
        return condiments;
    }

    public boolean isTopBreadOn() {
        return topBreadOn;
    }

    public int explicitPlayerCount() {
        return explicitPlayerCount;
    }
}
