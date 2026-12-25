package de.zeroskill.wtmi.compat.emi;

import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.calculator.CalculatedPower;
import de.zeroskill.wtmi.calculator.CondimentDefinition;
import de.zeroskill.wtmi.calculator.FixedRecipeDefinition;
import de.zeroskill.wtmi.calculator.IngredientDefinition;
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
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/**
 * EMI recipe representation for a WTMI Picnic Table sandwich recipe.
 * Displays 4 condiment slots, 1 bread slot, 6 filling slots, the exact resulting
 * {@code wtmi:sandwich} output stack (with full Meal Power NBT/DataComponents),
 * and compact Meal Power summary lines.
 */
public class WtmiSandwichEmiRecipe extends BasicEmiRecipe {
    private static final int DISPLAY_WIDTH = 162;
    private static final int DISPLAY_HEIGHT = 104;

    private final FixedRecipeDefinition definition;
    private final EmiStack breadStack;
    private final List<EmiStack> fillingStacks;
    private final List<EmiStack> condimentStacks;
    private final EmiStack outputStack;

    private WtmiSandwichEmiRecipe(
            EmiRecipeCategory category,
            Identifier emiId,
            FixedRecipeDefinition definition,
            EmiStack breadStack,
            List<EmiStack> fillingStacks,
            List<EmiStack> condimentStacks,
            EmiStack outputStack
    ) {
        super(category, emiId, DISPLAY_WIDTH, DISPLAY_HEIGHT);
        this.definition = definition;
        this.breadStack = breadStack;
        this.fillingStacks = fillingStacks;
        this.condimentStacks = condimentStacks;
        this.outputStack = outputStack;

        this.inputs.add(breadStack);
        this.inputs.addAll(fillingStacks);
        this.inputs.addAll(condimentStacks);
        this.outputs.add(outputStack);
    }

    public String getRecipeId() {
        return this.definition.id();
    }

    public static WtmiSandwichEmiRecipe create(
            EmiRecipeCategory category,
            FixedRecipeDefinition recipe,
            SandwichCatalog catalog
    ) {
        List<EmiStack> fillings = new ArrayList<>(recipe.fillings().size());
        for (String fillingId : recipe.fillings()) {
            String itemId = catalog.findIngredient(fillingId)
                    .map(IngredientDefinition::itemId)
                    .orElse(fillingId);
            Item item = resolveItem(itemId);
            if (item == Items.AIR) {
                return null;
            }
            fillings.add(EmiStack.of(item));
        }

        List<EmiStack> condiments = new ArrayList<>(recipe.condiments().size());
        for (String condimentId : recipe.condiments()) {
            String itemId = catalog.findCondiment(condimentId)
                    .map(CondimentDefinition::itemId)
                    .orElse(condimentId);
            Item item = resolveItem(itemId);
            if (item == Items.AIR) {
                return null;
            }
            condiments.add(EmiStack.of(item));
        }

        Item sandwichItem = Registries.ITEM.get(Identifier.of(Wtmi.MOD_ID, "sandwich"));
        if (sandwichItem == Items.AIR) {
            return null;
        }

        List<SandwichPower> powers = new ArrayList<>(recipe.powers().size());
        for (CalculatedPower cp : recipe.powers()) {
            powers.add(SandwichRecipesUtil.toSandwichPower(cp));
        }
        ItemStack resultStack = SandwichUtil.getSandwichStack(
                sandwichItem,
                powers,
                recipe.name(),
                recipe.modelData()
        );

        Identifier parsedId = Identifier.tryParse(recipe.id());
        Identifier emiId = parsedId != null
                ? Identifier.of(parsedId.getNamespace(), "/sandwich/" + parsedId.getPath())
                : Identifier.of(Wtmi.MOD_ID, "/sandwich/recipe_" + recipe.recipeNumber());

        return new WtmiSandwichEmiRecipe(
                category,
                emiId,
                recipe,
                EmiStack.of(Items.BREAD),
                fillings,
                condiments,
                EmiStack.of(resultStack)
        );
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        TextRenderer tr = MinecraftClient.getInstance().textRenderer;

        // Header: #number Name + ★★★
        String rawTitle = "#" + this.definition.recipeNumber() + " " + this.definition.name();
        String trimmedTitle = tr != null ? tr.trimToWidth(rawTitle, 128) : rawTitle;
        widgets.addText(Text.literal(trimmedTitle), 2, 2, 0x3F3F3F, false);
        widgets.addText(Text.literal("★★★"), 136, 2, 0xCC8800, false);

        // Row 1: 4 Condiment slots + 1 Bread slot + Arrow + Large Output slot
        for (int i = 0; i < 4; i++) {
            EmiIngredient stack = i < this.condimentStacks.size() ? this.condimentStacks.get(i) : EmiStack.EMPTY;
            widgets.addSlot(stack, 2 + i * 18, 15);
        }
        widgets.addSlot(this.breadStack, 78, 15);
        widgets.addTexture(EmiTexture.EMPTY_ARROW, 101, 16);
        widgets.addSlot(this.outputStack, 132, 13).large(true).recipeContext(this);

        // Row 2: 6 Filling slots
        for (int i = 0; i < 6; i++) {
            EmiIngredient stack = i < this.fillingStacks.size() ? this.fillingStacks.get(i) : EmiStack.EMPTY;
            widgets.addSlot(stack, 2 + i * 18, 36);
        }

        // Bottom: 1-3 compact Meal Power summary lines
        List<CalculatedPower> powers = this.definition.powers();
        int py = 59;
        for (int i = 0; i < Math.min(3, powers.size()); i++) {
            CalculatedPower power = powers.get(i);
            MutableText line = Text.literal("• ")
                    .append(Text.translatable("tooltip.wtmi.power." + power.powerType().id()));
            if (power.elementType() != null) {
                line.append(Text.literal(" ("))
                        .append(Text.translatable("tooltip.wtmi.element." + power.elementType().id()))
                        .append(Text.literal(")"));
            }
            line.append(Text.literal(" "))
                    .append(Text.translatable("gui.wtmi.power_level", power.level()));

            String full = line.getString();
            String trimmed = tr != null ? tr.trimToWidth(full, DISPLAY_WIDTH - 6) : full;
            widgets.addText(Text.literal(trimmed).formatted(Formatting.DARK_GRAY), 3, py, 0x3F3F3F, false);
            py += 14;
        }
    }

    private static Item resolveItem(String itemId) {
        if (itemId == null || itemId.isBlank()) {
            return Items.AIR;
        }
        Identifier id = Identifier.tryParse(itemId);
        return id != null ? Registries.ITEM.get(id) : Items.AIR;
    }
}
