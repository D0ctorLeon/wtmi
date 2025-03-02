package de.zeroskill.wtmi.item;


import de.zeroskill.wtmi.enums.ElementType;
import de.zeroskill.wtmi.enums.FlavorType;
import de.zeroskill.wtmi.enums.PowerType;

import java.util.Map;

public class IngredientItem extends BaseFoodItem {
    private final int pieces;
    public IngredientItem(Settings settings, Map<FlavorType, Integer> flavorValues, Map<PowerType, Integer> powerValues, Map<ElementType, Integer> typeValues, int pieces) {
        super(settings, flavorValues, powerValues, typeValues);
        this.pieces = pieces;
    }
    public int getPieces() {
        return pieces;
    }
}
