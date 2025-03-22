package de.zeroskill.wtmi.client.screen;

import de.zeroskill.wtmi.net.CreateSandwichPacket;
import dev.architectury.networking.NetworkManager;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import static de.zeroskill.wtmi.Wtmi.MOD_ID;

@Environment(EnvType.CLIENT)
public class SandwichScreen extends HandledScreen<SandwichScreenHandler> {
    private static final Identifier TEXTURE = Identifier.of(MOD_ID, "textures/gui/picnic_table_gui.png");
    private int ticksSinceButtonPress = 0; // Add a tick counter
    private ButtonWidget sandwichButton; // Store the button as a field

    public SandwichScreen(SandwichScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        this.backgroundWidth = 190; // Width of your custom GUI
        this.backgroundHeight = 192; // Height of your custom GUI
    }

    @Override
    protected void init() {
        super.init();

        // Calculate centered positions for elements based on GUI dimensions
        this.x = (this.width - this.backgroundWidth) / 2;
        this.y = (this.height - this.backgroundHeight) / 2;

        // Calculate relative position for "Create Sandwich" button
        int sandwichButtonWidth = 40;
        int sandwichButtonHeight = 15;
        int sandwichButtonX = this.x + (this.backgroundWidth - sandwichButtonWidth) / 2 + 64; // Center horizontally
        int sandwichButtonY = this.y + this.backgroundHeight - sandwichButtonHeight - 135; // Position near the bottom with some margin

        // Create the button and store it in a variable
        sandwichButton = ButtonWidget.builder(Text.translatable("gui.wtmi.create_sandwich_button_text"), button -> {
                    makeSandwich();
                    ticksSinceButtonPress = 1; // Reset the counter on press
                })
                .position(sandwichButtonX, sandwichButtonY)
                .size(sandwichButtonWidth, sandwichButtonHeight)
                .build();

        this.addDrawableChild(sandwichButton); // Add the button to the screen
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        int i = (this.width - this.backgroundWidth) / 2;
        int j = (this.height - this.backgroundHeight) / 2;
        context.drawTexture(TEXTURE, i, j, 0, 0, this.backgroundWidth, this.backgroundHeight, this.backgroundWidth, this.backgroundHeight);
    }

    @Override
    protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
        context.drawText(this.textRenderer, this.playerInventoryTitle.asOrderedText(), 8, 95, 20, false);
    }


    public void makeSandwich() {
        if (this.client != null) {
            NetworkManager.sendToServer(new CreateSandwichPacket());
        }
    }


    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);
        this.drawBackground(context, delta, mouseX, mouseY);
        super.render(context, mouseX, mouseY, delta);

        // Tick-based unfocusing
        if (ticksSinceButtonPress > 0) {
            ticksSinceButtonPress++;
            if (ticksSinceButtonPress > 3) { // Wait a few ticks (adjust as needed)
                sandwichButton.setFocused(false);
                ticksSinceButtonPress = 0; // Reset the counter
            }
        }

        this.drawMouseoverTooltip(context, mouseX, mouseY);
    }
}
