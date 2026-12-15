package de.zeroskill.wtmi.item;

import de.zeroskill.wtmi.enums.ElementType;
import de.zeroskill.wtmi.enums.FlavorType;
import de.zeroskill.wtmi.enums.PowerType;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

public abstract class BaseFoodItem extends Item {
    private final Map<FlavorType, Integer> flavorValues;
    private final Map<PowerType, Integer> powerValues;
    private final Map<ElementType, Integer> typeValues;

    public BaseFoodItem(Settings settings, Map<FlavorType, Integer> flavorValues, Map<PowerType, Integer> powerValues, Map<ElementType, Integer> typeValues) {
        super(settings);
        this.flavorValues = flavorValues;
        this.powerValues = powerValues;
        this.typeValues = typeValues;
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {

        // Add FlavorType values to the tooltip
        for (Map.Entry<FlavorType, Integer> entry : flavorValues.entrySet()) {
            tooltip.add(Text.translatable("tooltip.wtmi.flavor." + entry.getKey().name().toLowerCase())
                    .append(": " + entry.getValue())
                    .formatted(Formatting.GRAY));
        }

        // Add PowerType values to the tooltip
        for (Map.Entry<PowerType, Integer> entry : powerValues.entrySet()) {
            tooltip.add(Text.translatable("tooltip.wtmi.power." + entry.getKey().name().toLowerCase())
                    .append(": " + entry.getValue())
                    .formatted(Formatting.RED));
        }

        // Add ElementType values to the tooltip
        for (Map.Entry<ElementType, Integer> entry : typeValues.entrySet()) {
            tooltip.add(Text.translatable("tooltip.wtmi.element." + entry.getKey().name().toLowerCase())
                    .append(": " + entry.getValue())
                    .formatted(Formatting.BLUE));
        }
        if(stack.getItem() instanceof IngredientItem ingredientItem){
            tooltip.add(Text.translatable("tooltip.wtmi.pieces")
                    .append(": " + ingredientItem.getPieces())
                    .formatted(Formatting.UNDERLINE));
        }
    }


    public int getFlavorValue(FlavorType flavor) {
        return flavorValues.getOrDefault(flavor, 0);
    }

    public int getPowerValue(PowerType power) {
        return powerValues.getOrDefault(power, 0);
    }

    public int getTypeValue(ElementType type) {
        return typeValues.getOrDefault(type, 0);
    }

}


