package de.zeroskill.wtmi.item;


import de.zeroskill.wtmi.enums.ElementType;
import de.zeroskill.wtmi.enums.FlavorType;
import de.zeroskill.wtmi.enums.PowerType;

import java.util.Map;

public class CondimentItem extends BaseFoodItem {
    public CondimentItem(Settings settings, Map<FlavorType, Integer> flavorValues, Map<PowerType, Integer> powerValues, Map<ElementType, Integer> typeValues) {
        super(settings, flavorValues, powerValues, typeValues);
    }
}

