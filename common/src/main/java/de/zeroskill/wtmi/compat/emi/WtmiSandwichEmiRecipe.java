package de.zeroskill.wtmi.compat.emi;

import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.calculator.CalcElementType;
import de.zeroskill.wtmi.calculator.CalculatedPower;
import de.zeroskill.wtmi.calculator.CalculatorInput;
import de.zeroskill.wtmi.calculator.CalculatorResult;
import de.zeroskill.wtmi.calculator.CondimentDefinition;
import de.zeroskill.wtmi.calculator.FixedRecipeDefinition;
import de.zeroskill.wtmi.calculator.IngredientDefinition;
import de.zeroskill.wtmi.calculator.SandwichCalculator;
import de.zeroskill.wtmi.calculator.SandwichCatalog;
import de.zeroskill.wtmi.misc.SandwichPower;
import de.zeroskill.wtmi.util.SandwichRecipesUtil;
import de.zeroskill.wtmi.util.SandwichUtil;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.recipe.Ingredient;
import net.minecraft.registry.Registries;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * EMI recipe display for a WTMI {@link FixedRecipeDefinition}.
 */
public final class WtmiSandwichEmiRecipe extends BasicEmiRecipe {
    private static final int WIDTH = 162;
    private static final int HEIGHT = 104;

    private final FixedRecipeDefinition definition;
    private final EmiIngredient breadInput;
    private final List<EmiStack> fillingInputs;
    private final List<EmiStack> condimentInputs;
    private final EmiStack outputStack;
    private final int stars;

    private WtmiSandwichEmiRecipe(
            EmiRecipeCategory category,
            Identifier emiId,
            FixedRecipeDefinition definition,
            EmiIngredient breadInput,
            List<EmiStack> fillingInputs,
            List<EmiStack> condimentInputs,
            EmiStack outputStack,
            int stars
    ) {
        super(category, emiId, WIDTH, HEIGHT);
        this.definition = definition;
        this.breadInput = breadInput;
        this.fillingInputs = fillingInputs;
        this.condimentInputs = condimentInputs;
        this.outputStack = outputStack;
        this.stars = stars;

        this.inputs.add(breadInput);
        this.inputs.addAll(fillingInputs);
        this.inputs.addAll(condimentInputs);
        this.outputs.add(outputStack);
    }

    public static WtmiSandwichEmiRecipe tryCreate(
            EmiRecipeCategory category,
            FixedRecipeDefinition def,
            SandwichCatalog catalog
    ) {
        Item sandwichItem = Registries.ITEM.get(new Identifier(Wtmi.MOD_ID, "sandwich"));
        if (sandwichItem == Items.AIR) {
            return null;
        }

        List<EmiStack> fillings = new ArrayList<>(def.fillings().size());
        List<CalculatorInput.FillingEntry> calcFillings = new ArrayList<>(def.fillings().size());
        for (String fillingId : def.fillings()) {
            Optional<IngredientDefinition> ingDef = catalog.findIngredient(fillingId);
            String itemId = ingDef.map(IngredientDefinition::itemId).orElse(fillingId);
            Item item = resolveItem(itemId);
            if (item == Items.AIR) {
                return null;
            }
            fillings.add(EmiStack.of(item));
            calcFillings.add(new CalculatorInput.FillingEntry(
                    ingDef.map(IngredientDefinition::id).orElse(fillingId),
                    ingDef.map(IngredientDefinition::defaultPieces).orElse(1)
            ));
        }

        List<EmiStack> condiments = new ArrayList<>(def.condiments().size());
        List<String> calcCondiments = new ArrayList<>(def.condiments().size());
        for (String condimentId : def.condiments()) {
            Optional<CondimentDefinition> condDef = catalog.findCondiment(condimentId);
            String itemId = condDef.map(CondimentDefinition::itemId).orElse(condimentId);
            Item item = resolveItem(itemId);
            if (item == Items.AIR) {
                return null;
            }
            condiments.add(EmiStack.of(item));
            calcCondiments.add(condDef.map(CondimentDefinition::id).orElse(condimentId));
        }

        Item baguette = Registries.ITEM.get(new Identifier(Wtmi.MOD_ID, "baguette"));
        EmiIngredient bread = (baguette != Items.AIR)
                ? EmiIngredient.of(Ingredient.ofItems(Items.BREAD, baguette))
                : EmiStack.of(Items.BREAD);

        CalculatorResult calcResult = SandwichCalculator.calculate(
                new CalculatorInput(calcFillings, calcCondiments, true, 1),
                catalog
        );
        int stars = calcResult.isValid() ? calcResult.stars() : 3;

        List<SandwichPower> sandwichPowers = new ArrayList<>(def.powers().size());
        for (CalculatedPower cp : def.powers()) {
            sandwichPowers.add(SandwichRecipesUtil.toSandwichPower(cp));
        }

        ItemStack outStack = SandwichUtil.getSandwichStack(sandwichItem, sandwichPowers, def.name(), def.modelData());
        NbtCompound nbt = outStack.getOrCreateNbt();
        nbt.putInt("Stars", stars);
        nbt.putString("PresetName", def.name());
        if (def.recipeNumber() > 0) {
            nbt.putInt("PresetNumber", def.recipeNumber());
        }

        Identifier parsedDefId = Identifier.tryParse(def.id());
        Identifier emiId = parsedDefId != null
                ? new Identifier(parsedDefId.getNamespace(), "/picnic_table/" + parsedDefId.getPath())
                : new Identifier(Wtmi.MOD_ID, "/picnic_table/recipe_" + def.recipeNumber());

        return new WtmiSandwichEmiRecipe(
                category,
                emiId,
                def,
                bread,
                fillings,
                condiments,
                EmiStack.of(outStack),
                stars
        );
    }

    public String getRecipeId() {
        return this.definition.id();
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        // Header: "#N Name" + stars
        String titleStr = (definition.recipeNumber() > 0 ? "#" + definition.recipeNumber() + " " : "") + definition.name();
        if (titleStr.length() > 22) {
            titleStr = titleStr.substring(0, 21) + "…";
        }
        widgets.addText(Text.literal(titleStr).formatted(Formatting.GOLD), 2, 2, 0xFFD4A373, true);

        StringBuilder starStr = new StringBuilder(4);
        for (int i = 0; i < 3; i++) {
            starStr.append(i < this.stars ? "★" : "☆");
        }
        if (this.stars >= 4) {
            starStr.append("★");
        }
        widgets.addText(Text.literal(starStr.toString()), WIDTH - 28, 2, 0xFFFFD700, true);

        // Row 1 (y = 16): 4 condiment slots + bread slot
        for (int i = 0; i < 4; i++) {
            EmiIngredient ing = i < this.condimentInputs.size() ? this.condimentInputs.get(i) : EmiStack.EMPTY;
            widgets.addSlot(ing, 2 + (i * 18), 16);
        }
        widgets.addSlot(this.breadInput, 82, 16);

        // Arrow & large output sandwich slot
        widgets.addTexture(EmiTexture.EMPTY_ARROW, 104, 26);
        widgets.addSlot(this.outputStack, 132, 22).large(true).recipeContext(this);

        // Row 2 (y = 36): 6 filling slots
        for (int i = 0; i < 6; i++) {
            EmiIngredient ing = i < this.fillingInputs.size() ? this.fillingInputs.get(i) : EmiStack.EMPTY;
            widgets.addSlot(ing, 2 + (i * 18), 36);
        }

        // Bottom summary: up to 3 Meal Powers
        int powerY = 58;
        int shown = 0;
        for (CalculatedPower power : this.definition.powers()) {
            if (shown >= 3) {
                break;
            }
            MutableText line = Text.translatable("tooltip.wtmi.power." + power.powerType().id());
            if (power.elementType() != null) {
                line.append(Text.literal(" ("))
                        .append(Text.translatable("tooltip.wtmi.element." + power.elementType().id()))
                        .append(Text.literal(")"));
            }
            line.append(Text.literal(" "))
                    .append(Text.translatable("gui.wtmi.power_level", power.level()));

            widgets.addText(line, 2, powerY, getElementColor(power.elementType()), true);
            powerY += 14;
            shown++;
        }
    }

    private static Item resolveItem(String itemId) {
        if (itemId == null) {
            return Items.AIR;
        }
        Identifier id = Identifier.tryParse(itemId);
        return id != null ? Registries.ITEM.get(id) : Items.AIR;
    }

    private static int getElementColor(CalcElementType type) {
        if (type == null) {
            return 0xFFE6C27A;
        }
        return switch (type) {
            case NORMAL -> 0xFFA8A77A;
            case FIGHTING -> 0xFFC22E28;
            case FLYING -> 0xFFA98FF3;
            case POISON -> 0xFFA33EA1;
            case GROUND -> 0xFFE2BF65;
            case ROCK -> 0xFFB6A136;
            case BUG -> 0xFFA6B91A;
            case GHOST -> 0xFF735797;
            case STEEL -> 0xFFB7B7CE;
            case FIRE -> 0xFFEE8130;
            case WATER -> 0xFF6390F0;
            case GRASS -> 0xFF7AC74C;
            case ELECTRIC -> 0xFFF7D02C;
            case PSYCHIC -> 0xFFF95587;
            case ICE -> 0xFF96D9D6;
            case DRAGON -> 0xFF6F35FC;
            case DARK -> 0xFF705746;
            case FAIRY -> 0xFFD685AD;
        };
    }
}
