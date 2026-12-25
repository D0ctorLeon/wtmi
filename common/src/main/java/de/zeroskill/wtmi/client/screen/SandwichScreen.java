package de.zeroskill.wtmi.client.screen;

import de.zeroskill.wtmi.blockentities.PicnicTableBlockEntity;
import de.zeroskill.wtmi.calculator.CalcElementType;
import de.zeroskill.wtmi.calculator.CalcPowerType;
import de.zeroskill.wtmi.calculator.CalculatedPower;
import de.zeroskill.wtmi.calculator.CalculatorResult;
import de.zeroskill.wtmi.calculator.CondimentDefinition;
import de.zeroskill.wtmi.calculator.FixedRecipeDefinition;
import de.zeroskill.wtmi.calculator.IngredientDefinition;
import de.zeroskill.wtmi.calculator.SandwichCatalog;
import de.zeroskill.wtmi.data.WtmiDataManager;
import de.zeroskill.wtmi.net.CreateSandwichPacket;
import de.zeroskill.wtmi.net.PlaceRecipePacket;
import de.zeroskill.wtmi.util.SandwichUtil;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.MutableText;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static de.zeroskill.wtmi.Wtmi.MOD_ID;

@Environment(EnvType.CLIENT)
public class SandwichScreen extends HandledScreen<SandwichScreenHandler> {
    private static final Identifier TEXTURE = new Identifier(MOD_ID, "textures/gui/picnic_table_gui.png");

    private static final int TABLE_W = 190;
    private static final int TABLE_H = 192;
    private static final int RECIPE_PANEL_W = 132;
    private static final int RECIPE_GAP = 4;
    private static final int PREVIEW_PANEL_W = 120;
    private static final int PREVIEW_GAP = 14;
    private static final int ROW_HEIGHT = 18;
    private static final int VISIBLE_ROWS = 7;

    private ButtonWidget craftButton;
    private ButtonWidget recipeToggleButton;
    private ButtonWidget previewToggleButton;
    private TextFieldWidget searchField;

    private boolean recipeBookOpen = false;
    private boolean previewUserEnabled = true;
    private boolean forcePreviewOverlay = false;
    private boolean showPreviewPanel = true;
    private int recipePanelX;
    private int previewPanelX;

    private SandwichCatalog lastCatalog;
    private String searchQuery = "";
    private List<FixedRecipeDefinition> filteredRecipes = new ArrayList<>();
    private int scrollOffset = 0;

    public SandwichScreen(SandwichScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        this.backgroundWidth = TABLE_W;
        this.backgroundHeight = TABLE_H;
        this.titleX = 8;
        this.titleY = 8;
        this.playerInventoryTitleX = 14;
        this.playerInventoryTitleY = 95;
    }

    @Override
    protected void init() {
        super.init();

        this.recipeToggleButton = ButtonWidget.builder(Text.translatable("gui.wtmi.recipes_tab_text"), button -> {
            this.recipeBookOpen = !this.recipeBookOpen;
            if (this.recipeBookOpen) {
                refreshFilteredRecipes();
            } else if (this.searchField != null) {
                this.searchField.setFocused(false);
            }
            recomputeLayout();
        }).position(0, 0).size(50, 16).build();
        this.addDrawableChild(this.recipeToggleButton);

        this.previewToggleButton = ButtonWidget.builder(Text.literal("i"), button -> {
            int rightSpace = this.width - (this.x + TABLE_W);
            boolean fitsNaturally = rightSpace >= PREVIEW_GAP + PREVIEW_PANEL_W + 2;
            if (fitsNaturally) {
                this.previewUserEnabled = !this.previewUserEnabled;
                this.forcePreviewOverlay = false;
            } else {
                this.forcePreviewOverlay = !this.forcePreviewOverlay;
                this.previewUserEnabled = this.forcePreviewOverlay;
            }
            recomputeLayout();
        }).position(0, 0).size(18, 16).build();
        this.addDrawableChild(this.previewToggleButton);

        this.craftButton = ButtonWidget.builder(Text.translatable("gui.wtmi.create_sandwich_button_text"), button -> {
            if (this.handler.canCraft()) {
                CreateSandwichPacket.sendToServer();
            }
        }).position(0, 0).size(52, 18).build();
        this.addDrawableChild(this.craftButton);

        this.searchField = new TextFieldWidget(this.textRenderer, 0, 0, RECIPE_PANEL_W - 12, 16, Text.translatable("gui.wtmi.search_recipes"));
        this.searchField.setMaxLength(48);
        this.searchField.setPlaceholder(Text.translatable("gui.wtmi.search_recipes").formatted(Formatting.GRAY));
        this.searchField.setText(this.searchQuery);
        this.searchField.setChangedListener(text -> {
            this.searchQuery = text != null ? text : "";
            this.scrollOffset = 0;
            refreshFilteredRecipes();
        });
        this.addDrawableChild(this.searchField);

        refreshFilteredRecipes();
        recomputeLayout();
    }

    private void recomputeLayout() {
        // Keep central Picnic Table always centered so slots/cursor never jump and EMI gets symmetric margins
        this.x = Math.max(2, (this.width - TABLE_W) / 2);
        this.y = Math.max(4, (this.height - TABLE_H) / 2);

        this.recipePanelX = Math.max(2, this.x - RECIPE_GAP - RECIPE_PANEL_W);

        int rightSpace = this.width - (this.x + TABLE_W);
        if (rightSpace >= PREVIEW_GAP + PREVIEW_PANEL_W + 2) {
            this.forcePreviewOverlay = false;
            this.previewPanelX = this.x + TABLE_W + PREVIEW_GAP;
            this.showPreviewPanel = this.previewUserEnabled;
        } else if (this.forcePreviewOverlay && this.width >= PREVIEW_PANEL_W + 8) {
            this.previewPanelX = Math.max(4, this.width - PREVIEW_PANEL_W - 4);
            this.showPreviewPanel = true;
        } else {
            this.previewPanelX = this.x + TABLE_W + PREVIEW_GAP;
            this.showPreviewPanel = false;
        }

        if (this.recipeToggleButton != null) {
            this.recipeToggleButton.setPosition(this.x + 112, this.y + 8);
        }
        if (this.previewToggleButton != null) {
            this.previewToggleButton.setPosition(this.x + 164, this.y + 8);
        }
        if (this.craftButton != null) {
            this.craftButton.setPosition(this.x + 130, this.y + 38);
        }
        if (this.searchField != null) {
            this.searchField.setPosition(this.recipePanelX + 6, this.y + 22);
            this.searchField.setWidth(RECIPE_PANEL_W - 12);
            this.searchField.setVisible(this.recipeBookOpen);
        }
    }

    /**
     * Exposes active side-panel rectangles ({@code [x, y, width, height]}) for recipe viewer mods (EMI).
     * Bridges the gap between the Picnic Table and side panels so EMI never places stray columns in the gap.
     */
    public List<int[]> getExclusionZones() {
        List<int[]> zones = new ArrayList<>(2);
        if (this.recipeBookOpen) {
            int rx = this.recipePanelX;
            int rw = Math.max(RECIPE_PANEL_W, this.x - rx);
            zones.add(new int[]{rx, this.y, rw, TABLE_H});
        }
        if (this.showPreviewPanel) {
            int px = this.x + TABLE_W;
            int pw = (this.previewPanelX + PREVIEW_PANEL_W) - px;
            if (pw > 0) {
                zones.add(new int[]{px, this.y, pw, TABLE_H});
            } else {
                zones.add(new int[]{this.previewPanelX, this.y, PREVIEW_PANEL_W, TABLE_H});
            }
        }
        return zones;
    }

    private void refreshFilteredRecipes() {
        SandwichCatalog catalog = WtmiDataManager.getCatalog();
        this.lastCatalog = catalog;
        List<FixedRecipeDefinition> all = catalog.enabledRecipes();
        String query = this.searchQuery.trim().toLowerCase(Locale.ROOT);
        List<FixedRecipeDefinition> out = new ArrayList<>();
        for (FixedRecipeDefinition recipe : all) {
            if (query.isEmpty() || matchesQuery(recipe, query)) {
                out.add(recipe);
            }
        }
        this.filteredRecipes = out;
        clampScroll();
    }

    private boolean matchesQuery(FixedRecipeDefinition recipe, String query) {
        if (recipe.name().toLowerCase(Locale.ROOT).contains(query)) {
            return true;
        }
        if (("#" + recipe.recipeNumber()).contains(query) || String.valueOf(recipe.recipeNumber()).equals(query)) {
            return true;
        }
        for (CalculatedPower power : recipe.powers()) {
            String powerEn = power.powerType().id().replace('_', ' ');
            String powerLoc = Text.translatable("tooltip.wtmi.power." + power.powerType().id()).getString().toLowerCase(Locale.ROOT);
            if (powerEn.contains(query) || powerLoc.contains(query)) {
                return true;
            }
            if (power.elementType() != null) {
                String elemEn = power.elementType().id();
                String elemLoc = Text.translatable("tooltip.wtmi.element." + elemEn).getString().toLowerCase(Locale.ROOT);
                if (elemEn.contains(query) || elemLoc.contains(query)) {
                    return true;
                }
            }
        }
        return false;
    }

    private void clampScroll() {
        int maxScroll = Math.max(0, this.filteredRecipes.size() - VISIBLE_ROWS);
        if (this.scrollOffset < 0) {
            this.scrollOffset = 0;
        } else if (this.scrollOffset > maxScroll) {
            this.scrollOffset = maxScroll;
        }
    }

    @Override
    protected void handledScreenTick() {
        super.handledScreenTick();
        if (WtmiDataManager.getCatalog() != this.lastCatalog) {
            refreshFilteredRecipes();
        }
        if (this.craftButton != null) {
            this.craftButton.active = this.handler.canCraft();
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context);
        super.render(context, mouseX, mouseY, delta);
        this.drawMouseoverTooltip(context, mouseX, mouseY);
        renderExtraTooltips(context, mouseX, mouseY);
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        // Central picnic table texture
        context.drawTexture(TEXTURE, this.x, this.y, 0, 0, this.backgroundWidth, this.backgroundHeight, this.backgroundWidth, this.backgroundHeight);

        if (this.recipeBookOpen) {
            drawRecipePanel(context, mouseX, mouseY);
        }
        if (this.showPreviewPanel) {
            drawPreviewPanel(context);
        }
    }

    @Override
    protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
        context.drawText(this.textRenderer, this.title, this.titleX, this.titleY, 0x3B2314, false);
        context.drawText(this.textRenderer, this.playerInventoryTitle, this.playerInventoryTitleX, this.playerInventoryTitleY, 0x404040, false);
    }

    private void drawRecipePanel(DrawContext context, int mouseX, int mouseY) {
        int px = this.recipePanelX;
        int py = this.y;
        int pw = RECIPE_PANEL_W;
        int ph = TABLE_H;

        // Panel background & border
        context.fill(px, py, px + pw, py + ph, 0xEE2B1E16);
        context.drawBorder(px, py, pw, ph, 0xFFD4A373);
        context.fill(px + 1, py + 1, px + pw - 1, py + 18, 0xFF3E291D);

        Text header = Text.translatable("gui.wtmi.recipe_browser_title", this.filteredRecipes.size());
        context.drawTextWithShadow(this.textRenderer, header, px + 6, py + 6, 0xFFE8C89E);

        int listX = px + 6;
        int listY = py + 42;
        int listW = pw - 16;
        int listH = VISIBLE_ROWS * ROW_HEIGHT;

        context.fill(listX - 1, listY - 1, listX + listW + 1, listY + listH + 1, 0xAA16100C);

        if (this.filteredRecipes.isEmpty()) {
            Text empty = Text.translatable("gui.wtmi.no_recipes_match").formatted(Formatting.GRAY);
            context.drawText(this.textRenderer, empty, listX + 6, listY + 12, 0xAAAAAA, false);
        } else {
            context.enableScissor(listX, listY, listX + listW, listY + listH);
            int end = Math.min(this.filteredRecipes.size(), this.scrollOffset + VISIBLE_ROWS);
            for (int i = this.scrollOffset; i < end; i++) {
                FixedRecipeDefinition recipe = this.filteredRecipes.get(i);
                int rowY = listY + (i - this.scrollOffset) * ROW_HEIGHT;
                boolean hovered = mouseX >= listX && mouseX < listX + listW && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT;
                boolean craftable = canCraftRecipe(recipe);

                int rowBg = hovered ? 0xFF5A3D2B : ((i % 2 == 0) ? 0xFF34241B : 0xFF2D1F17);
                context.fill(listX, rowY, listX + listW, rowY + ROW_HEIGHT - 1, rowBg);

                // Craftability indicator dot
                int statusColor = craftable ? 0xFF55FF55 : 0xFFFF5555;
                String statusIcon = craftable ? "✔" : "✖";
                context.drawText(this.textRenderer, statusIcon, listX + 3, rowY + 5, statusColor, false);

                // Primary power element color bar
                if (!recipe.powers().isEmpty()) {
                    CalcElementType elem = recipe.powers().get(0).elementType();
                    context.fill(listX + listW - 3, rowY + 2, listX + listW - 1, rowY + ROW_HEIGHT - 3, getElementColor(elem));
                }

                // Recipe label
                String rawLabel = "#" + recipe.recipeNumber() + " " + recipe.name();
                String trimmed = this.textRenderer.trimToWidth(rawLabel, listW - 20);
                context.drawText(this.textRenderer, trimmed, listX + 13, rowY + 5, craftable ? 0xFFFFFFFF : 0xFFBBBBBB, false);
            }
            context.disableScissor();
        }

        // Scrollbar track & thumb
        int barX = px + pw - 8;
        context.fill(barX, listY, barX + 4, listY + listH, 0xFF1A120D);
        int total = this.filteredRecipes.size();
        if (total > VISIBLE_ROWS) {
            int maxScroll = total - VISIBLE_ROWS;
            int thumbH = Math.max(14, (listH * VISIBLE_ROWS) / total);
            int thumbY = listY + (int) ((long) (listH - thumbH) * this.scrollOffset / maxScroll);
            context.fill(barX, thumbY, barX + 4, thumbY + thumbH, 0xFFD4A373);
        }

        // Footer hint
        Text hint = Text.translatable("gui.wtmi.recipe_click_hint").formatted(Formatting.GRAY);
        context.drawText(this.textRenderer, this.textRenderer.trimToWidth(hint.getString(), pw - 12), px + 6, py + ph - 14, 0xAAAAAA, false);
    }

    private void drawPreviewPanel(DrawContext context) {
        int px = this.previewPanelX;
        int py = this.y;
        int pw = PREVIEW_PANEL_W;
        int ph = TABLE_H;

        context.fill(px, py, px + pw, py + ph, 0xEE2B1E16);
        context.drawBorder(px, py, pw, ph, 0xFFD4A373);
        context.fill(px + 1, py + 1, px + pw - 1, py + 18, 0xFF3E291D);

        Text header = Text.translatable("gui.wtmi.preview_title");
        context.drawTextWithShadow(this.textRenderer, header, px + 6, py + 6, 0xFFE8C89E);

        CalculatorResult result = SandwichUtil.calculateFromInventory(this.handler.inventory, 1);
        int cursorY = py + 24;

        if (!result.isValid()) {
            // Friendly ingredient checklist
            Text intro = Text.translatable("gui.wtmi.preview_empty_hint");
            for (OrderedText line : this.textRenderer.wrapLines(intro, pw - 12)) {
                context.drawText(this.textRenderer, line, px + 6, cursorY, 0xCCCCCC, false);
                cursorY += 10;
            }
            cursorY += 6;
            drawChecklistLine(context, px + 6, cursorY, this.handler.hasBread(), Text.translatable("gui.wtmi.checklist_bread"));
            cursorY += 13;
            drawChecklistLine(context, px + 6, cursorY, this.handler.hasAnyFilling(), Text.translatable("gui.wtmi.checklist_filling"));
            cursorY += 13;
            drawChecklistLine(context, px + 6, cursorY, this.handler.hasAnyCondiment(), Text.translatable("gui.wtmi.checklist_condiment"));
        } else {
            // Sandwich name
            Text nameText = result.matchedPresetName().isPresent()
                    ? Text.literal("#" + result.matchedPresetNumber() + " " + result.matchedPresetName().get()).formatted(Formatting.GOLD)
                    : Text.translatable("gui.wtmi.custom_sandwich").formatted(Formatting.YELLOW);
            for (OrderedText line : this.textRenderer.wrapLines(nameText, pw - 12)) {
                context.drawTextWithShadow(this.textRenderer, line, px + 6, cursorY, 0xFFFFFF);
                cursorY += 10;
            }

            // Star rating
            cursorY += 2;
            StringBuilder stars = new StringBuilder();
            for (int s = 0; s < 4; s++) {
                stars.append(s < result.stars() ? "★" : "☆");
            }
            context.drawTextWithShadow(this.textRenderer, Text.literal(stars.toString()), px + 6, cursorY, 0xFFFFD700);

            // Duration badge
            String durationStr = formatDuration(WtmiDataManager.getEffectivePowerSettings().defaultDurationTicks());
            int durW = this.textRenderer.getWidth(durationStr);
            context.drawText(this.textRenderer, durationStr, px + pw - durW - 6, cursorY, 0xFFAAAAAA, false);
            cursorY += 15;

            // Divider
            context.fill(px + 6, cursorY - 3, px + pw - 6, cursorY - 2, 0x66D4A373);

            // Meal Powers (up to 3)
            if (result.powers().isEmpty()) {
                context.drawText(this.textRenderer, Text.translatable("gui.wtmi.preview_no_powers"), px + 6, cursorY, 0xFFAAAAAA, false);
            } else {
                for (CalculatedPower power : result.powers()) {
                    boolean unsupported = isUnsupportedIn152(power.powerType());
                    boolean disabled = !unsupported && !WtmiDataManager.getEffectivePowerSettings().isPowerEnabled(power.powerType());
                    int elemColor = (unsupported || disabled) ? 0xFFAA6666 : getElementColor(power.elementType());
                    context.fill(px + 6, cursorY, px + pw - 6, cursorY + 26, 0xAA1C140F);
                    context.fill(px + 6, cursorY, px + 9, cursorY + 26, elemColor);

                    Text powerName = Text.translatable("tooltip.wtmi.power." + power.powerType().id());
                    String trimmedPower = this.textRenderer.trimToWidth(powerName.getString(), pw - 20);
                    context.drawTextWithShadow(this.textRenderer, trimmedPower, px + 13, cursorY + 3, (unsupported || disabled) ? 0xFFBBBBBB : 0xFFFFFF);

                    MutableText detail = Text.empty();
                    if (power.elementType() != null) {
                        detail.append(Text.translatable("tooltip.wtmi.element." + power.elementType().id()));
                        detail.append(Text.literal(" • "));
                    }
                    detail.append(Text.translatable("gui.wtmi.power_level", power.level()));
                    if (unsupported) {
                        detail.append(Text.literal(" ")).append(Text.translatable("tooltip.wtmi.unsupported_1_5_2"));
                    } else if (disabled) {
                        detail.append(Text.literal(" ")).append(Text.translatable("tooltip.wtmi.disabled"));
                    }
                    String trimmedDetail = this.textRenderer.trimToWidth(detail.getString(), pw - 20);
                    context.drawText(this.textRenderer, trimmedDetail, px + 13, cursorY + 14, elemColor, false);

                    cursorY += 30;
                }
            }
        }

        // Optional multiplayer viewer footer
        int viewers = this.handler.getViewerCount();
        if (viewers > 1) {
            Text mpText = Text.translatable("gui.wtmi.players_at_table", viewers).formatted(Formatting.AQUA);
            context.drawText(this.textRenderer, this.textRenderer.trimToWidth(mpText.getString(), pw - 12), px + 6, py + ph - 14, 0x55FFFF, false);
        }
    }

    private void drawChecklistLine(DrawContext context, int x, int y, boolean done, Text label) {
        String icon = done ? "✔ " : "✖ ";
        int color = done ? 0xFF55FF55 : 0xFFFF6666;
        context.drawText(this.textRenderer, icon, x, y, color, false);
        context.drawText(this.textRenderer, label, x + 10, y, done ? 0xFFDDFFDD : 0xFFBBBBBB, false);
    }

    private void renderExtraTooltips(DrawContext context, int mouseX, int mouseY) {
        // 0. Preview toggle button tooltip
        if (this.previewToggleButton != null && this.previewToggleButton.isHovered()) {
            Text stateText = Text.translatable(this.showPreviewPanel ? "gui.wtmi.toggle_preview.hide" : "gui.wtmi.toggle_preview.show");
            context.drawTooltip(this.textRenderer, Text.translatable("gui.wtmi.toggle_preview", stateText), mouseX, mouseY);
            return;
        }

        // 1. Craft button disabled explanation tooltip
        if (this.craftButton != null && this.craftButton.isHovered() && !this.craftButton.active) {
            List<Text> tip = new ArrayList<>();
            if (!this.handler.isResultEmpty()) {
                tip.add(Text.translatable("message.wtmi.result_slot_full").formatted(Formatting.RED));
            } else {
                if (!this.handler.hasBread()) {
                    tip.add(Text.translatable("message.wtmi.missing_bread").formatted(Formatting.RED));
                }
                if (!this.handler.hasAnyFilling()) {
                    tip.add(Text.translatable("message.wtmi.missing_filling").formatted(Formatting.RED));
                }
                if (!this.handler.hasAnyCondiment()) {
                    tip.add(Text.translatable("message.wtmi.missing_condiment").formatted(Formatting.RED));
                }
            }
            if (!tip.isEmpty()) {
                context.drawTooltip(this.textRenderer, tip, mouseX, mouseY);
                return;
            }
        }

        // 2. Empty table slot hint tooltip
        if (this.focusedSlot != null && !this.focusedSlot.hasStack() && this.handler.getCursorStack().isEmpty()) {
            int idx = this.focusedSlot.id;
            if (idx == SandwichScreenHandler.HANDLER_SLOT_BREAD) {
                context.drawTooltip(this.textRenderer, Text.translatable("gui.wtmi.slot_hint.bread"), mouseX, mouseY);
                return;
            } else if (idx >= SandwichScreenHandler.HANDLER_SLOT_FILLING_START && idx < SandwichScreenHandler.HANDLER_SLOT_FILLING_END) {
                context.drawTooltip(this.textRenderer, Text.translatable("gui.wtmi.slot_hint.filling"), mouseX, mouseY);
                return;
            } else if (idx >= SandwichScreenHandler.HANDLER_SLOT_CONDIMENT_START && idx < SandwichScreenHandler.HANDLER_SLOT_CONDIMENT_END) {
                context.drawTooltip(this.textRenderer, Text.translatable("gui.wtmi.slot_hint.condiment"), mouseX, mouseY);
                return;
            } else if (idx == SandwichScreenHandler.HANDLER_SLOT_RESULT) {
                context.drawTooltip(this.textRenderer, Text.translatable("gui.wtmi.slot_hint.result"), mouseX, mouseY);
                return;
            }
        }

        // 3. Recipe browser row tooltip
        if (this.recipeBookOpen) {
            FixedRecipeDefinition hovered = getHoveredRecipe(mouseX, mouseY);
            if (hovered != null) {
                context.drawTooltip(this.textRenderer, buildRecipeTooltip(hovered), mouseX, mouseY);
            }
        }
    }

    private List<Text> buildRecipeTooltip(FixedRecipeDefinition recipe) {
        List<Text> lines = new ArrayList<>();
        lines.add(Text.literal("#" + recipe.recipeNumber() + " " + recipe.name()).formatted(Formatting.GOLD, Formatting.BOLD));

        PlayerEntity player = this.client != null ? this.client.player : null;
        boolean creative = player != null && player.getAbilities().creativeMode;
        SandwichCatalog catalog = WtmiDataManager.getCatalog();

        lines.add(Text.translatable("gui.wtmi.tooltip_ingredients").formatted(Formatting.GRAY));
        boolean hasBread = creative || countAvailableBread() >= 1;
        lines.add(Text.literal("  • ").formatted(Formatting.DARK_GRAY)
                .append(Items.BREAD.getName().copy().formatted(hasBread ? Formatting.GREEN : Formatting.RED)));

        Map<Item, Integer> needed = new LinkedHashMap<>();
        for (String fillingId : recipe.fillings()) {
            Item item = resolveItem(catalog.findIngredient(fillingId).map(IngredientDefinition::itemId).orElse(fillingId));
            if (item != Items.AIR) {
                needed.merge(item, 1, Integer::sum);
            }
        }
        for (String condimentId : recipe.condiments()) {
            Item item = resolveItem(catalog.findCondiment(condimentId).map(CondimentDefinition::itemId).orElse(condimentId));
            if (item != Items.AIR) {
                needed.merge(item, 1, Integer::sum);
            }
        }

        for (Map.Entry<Item, Integer> entry : needed.entrySet()) {
            int owned = creative ? entry.getValue() : countAvailableItem(entry.getKey());
            boolean enough = owned >= entry.getValue();
            MutableText line = Text.literal("  • ").formatted(Formatting.DARK_GRAY);
            if (entry.getValue() > 1) {
                line.append(Text.literal(entry.getValue() + "x ").formatted(enough ? Formatting.GREEN : Formatting.RED));
            }
            line.append(entry.getKey().getName().copy().formatted(enough ? Formatting.GREEN : Formatting.RED));
            if (!enough && !creative) {
                line.append(Text.literal(" (" + owned + "/" + entry.getValue() + ")").formatted(Formatting.DARK_RED));
            }
            lines.add(line);
        }

        if (!recipe.powers().isEmpty()) {
            lines.add(Text.empty());
            lines.add(Text.translatable("gui.wtmi.tooltip_powers").formatted(Formatting.GRAY));
            for (CalculatedPower power : recipe.powers()) {
                MutableText pLine = Text.literal("  • ").formatted(Formatting.DARK_GRAY)
                        .append(Text.translatable("tooltip.wtmi.power." + power.powerType().id()).formatted(Formatting.WHITE));
                if (power.elementType() != null) {
                    int elemRgb = getElementColor(power.elementType()) & 0xFFFFFF;
                    pLine.append(Text.literal(" (").formatted(Formatting.GRAY))
                            .append(Text.translatable("tooltip.wtmi.element." + power.elementType().id())
                                    .styled(style -> style.withColor(elemRgb)))
                            .append(Text.literal(")").formatted(Formatting.GRAY));
                }
                pLine.append(Text.literal(" ").append(Text.translatable("gui.wtmi.power_level", power.level())).formatted(Formatting.YELLOW));
                if (isUnsupportedIn152(power.powerType())) {
                    pLine.append(Text.literal(" "))
                            .append(Text.translatable("tooltip.wtmi.unsupported_1_5_2").formatted(Formatting.RED));
                }
                lines.add(pLine);
            }
        }

        lines.add(Text.empty());
        lines.add(Text.translatable("gui.wtmi.recipe_click_hint").formatted(Formatting.AQUA));
        return lines;
    }

    private FixedRecipeDefinition getHoveredRecipe(double mouseX, double mouseY) {
        int listX = this.recipePanelX + 6;
        int listY = this.y + 42;
        int listW = RECIPE_PANEL_W - 16;
        int listH = VISIBLE_ROWS * ROW_HEIGHT;

        if (mouseX < listX || mouseX >= listX + listW || mouseY < listY || mouseY >= listY + listH) {
            return null;
        }
        int row = (int) ((mouseY - listY) / ROW_HEIGHT);
        int idx = this.scrollOffset + row;
        if (idx >= 0 && idx < this.filteredRecipes.size()) {
            return this.filteredRecipes.get(idx);
        }
        return null;
    }

    private boolean canCraftRecipe(FixedRecipeDefinition recipe) {
        PlayerEntity player = this.client != null ? this.client.player : null;
        if (player == null) {
            return false;
        }
        if (player.getAbilities().creativeMode) {
            return true;
        }
        if (countAvailableBread() < 1) {
            return false;
        }
        SandwichCatalog catalog = WtmiDataManager.getCatalog();
        Map<Item, Integer> needed = new LinkedHashMap<>();
        for (String fillingId : recipe.fillings()) {
            Item item = resolveItem(catalog.findIngredient(fillingId).map(IngredientDefinition::itemId).orElse(fillingId));
            if (item == Items.AIR) return false;
            needed.merge(item, 1, Integer::sum);
        }
        for (String condimentId : recipe.condiments()) {
            Item item = resolveItem(catalog.findCondiment(condimentId).map(CondimentDefinition::itemId).orElse(condimentId));
            if (item == Items.AIR) return false;
            needed.merge(item, 1, Integer::sum);
        }
        for (Map.Entry<Item, Integer> entry : needed.entrySet()) {
            if (countAvailableItem(entry.getKey()) < entry.getValue()) {
                return false;
            }
        }
        return true;
    }

    private int countAvailableBread() {
        int count = 0;
        for (int i = 0; i <= PicnicTableBlockEntity.SLOT_BREAD; i++) {
            ItemStack s = this.handler.inventory.getStack(i);
            if (!s.isEmpty() && SandwichUtil.isBreadOrBaguette(s)) {
                count += s.getCount();
            }
        }
        if (this.client != null && this.client.player != null) {
            for (ItemStack s : this.client.player.getInventory().main) {
                if (!s.isEmpty() && SandwichUtil.isBreadOrBaguette(s)) {
                    count += s.getCount();
                }
            }
        }
        return count;
    }

    private int countAvailableItem(Item item) {
        int count = 0;
        for (int i = 0; i <= PicnicTableBlockEntity.SLOT_BREAD; i++) {
            ItemStack s = this.handler.inventory.getStack(i);
            if (!s.isEmpty() && s.isOf(item)) {
                count += s.getCount();
            }
        }
        if (this.client != null && this.client.player != null) {
            for (ItemStack s : this.client.player.getInventory().main) {
                if (!s.isEmpty() && s.isOf(item)) {
                    count += s.getCount();
                }
            }
        }
        return count;
    }

    private static Item resolveItem(String itemId) {
        Identifier id = Identifier.tryParse(itemId);
        return id != null ? Registries.ITEM.get(id) : Items.AIR;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.recipeBookOpen && this.searchField != null) {
            if (this.searchField.mouseClicked(mouseX, mouseY, button)) {
                this.setFocused(this.searchField);
                return true;
            } else {
                this.searchField.setFocused(false);
            }
        }

        if (this.recipeBookOpen && button == 0) {
            FixedRecipeDefinition clicked = getHoveredRecipe(mouseX, mouseY);
            if (clicked != null) {
                PlaceRecipePacket.sendToServer(clicked.id());
                return true;
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        if (this.recipeBookOpen
                && mouseX >= this.recipePanelX && mouseX < this.recipePanelX + RECIPE_PANEL_W
                && mouseY >= this.y && mouseY < this.y + TABLE_H) {
            if (amount > 0) {
                this.scrollOffset -= 1;
            } else if (amount < 0) {
                this.scrollOffset += 1;
            }
            clampScroll();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, amount);
    }

    private static boolean isUnsupportedIn152(CalcPowerType powerType) {
        return powerType == CalcPowerType.TITLE_POWER || powerType == CalcPowerType.RAID_POWER;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.recipeBookOpen && this.searchField != null && this.searchField.isFocused()) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                this.searchField.setFocused(false);
                return true;
            }
            if (this.searchField.keyPressed(keyCode, scanCode, modifiers)) {
                return true;
            }
            // Prevent 'E' inventory key from closing screen while typing in search box
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (this.recipeBookOpen && this.searchField != null && this.searchField.isFocused()) {
            return this.searchField.charTyped(chr, modifiers);
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    protected boolean isClickOutsideBounds(double mouseX, double mouseY, int left, int top, int button) {
        if (this.recipeBookOpen
                && mouseX >= this.recipePanelX && mouseX < this.recipePanelX + RECIPE_PANEL_W
                && mouseY >= this.y && mouseY < this.y + TABLE_H) {
            return false;
        }
        if (this.showPreviewPanel
                && mouseX >= this.previewPanelX && mouseX < this.previewPanelX + PREVIEW_PANEL_W
                && mouseY >= this.y && mouseY < this.y + TABLE_H) {
            return false;
        }
        return super.isClickOutsideBounds(mouseX, mouseY, left, top, button);
    }

    private static String formatDuration(int ticks) {
        int totalSeconds = Math.max(0, ticks / 20);
        int minutes = totalSeconds / 60;
        int seconds = totalSeconds % 60;
        return String.format(Locale.ROOT, "%02d:%02d", minutes, seconds);
    }

    private static int getElementColor(CalcElementType type) {
        if (type == null) {
            return 0xFFE6C27A; // Typeless (Egg Power)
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