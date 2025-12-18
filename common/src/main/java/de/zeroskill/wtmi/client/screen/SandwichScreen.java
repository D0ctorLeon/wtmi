package de.zeroskill.wtmi.client.screen;

import de.zeroskill.wtmi.net.CreateSandwichPacket;
import dev.architectury.networking.NetworkManager;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

import static de.zeroskill.wtmi.Wtmi.MOD_ID;

@Environment(EnvType.CLIENT)
public class SandwichScreen extends HandledScreen<SandwichScreenHandler> {
    private static final Identifier TEXTURE = Identifier.of(MOD_ID, "textures/gui/picnic_table_gui.png");
    // Use Vanilla Recipe Book Texture for styling
    private static final Identifier RECIPE_BUTTON_TEXTURE = Identifier.of("minecraft", "textures/gui/recipe_book.png");

    private ButtonWidget readyButton;
    private ButtonWidget devPreviewButton;

    // Synced Data
    private List<PlayerInfo> partyMembers = new ArrayList<>();

    public record PlayerInfo(String name, boolean isReady, boolean isOwner) {}

    public SandwichScreen(SandwichScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        this.backgroundWidth = 190;
        this.backgroundHeight = 192;
    }

    @Override
    protected void init() {
        super.init();
        this.x = (this.width - this.backgroundWidth) / 2;
        this.y = (this.height - this.backgroundHeight) / 2;

        int btnX = this.x + (this.backgroundWidth - 40) / 2 + 64;
        int btnY = this.y + this.backgroundHeight - 15 - 135;

        // Ready Button
        readyButton = ButtonWidget.builder(Text.translatable("gui.wtmi.ready"), button -> {
            NetworkManager.sendToServer(new CreateSandwichPacket());
        }).position(btnX, btnY).size(40, 15).build();
        this.addDrawableChild(readyButton);

        // Dev Preview Button (Only visible if Creative)
        // if (this.client.player.isCreative()) {
        //     devPreviewButton = ButtonWidget.builder(Text.literal("?"), button -> {
        //         NetworkManager.sendToServer(new DevPreviewPacket());
        //     }).position(this.x + 170, this.y + 5).size(15, 15).build();
        //     this.addDrawableChild(devPreviewButton);
        // }
    }

    // Called via Packet from Server to sync player list
    public void updatePartyList(List<PlayerInfo> members) {
        this.partyMembers = members;
    }

    @Override
    protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
        super.drawForeground(context, mouseX, mouseY);

        // Draw Party List on the LEFT side (outside main gui or inside if space)
        // Since we can't change dimensions, we draw relative to the side.
        int listX = -60;
        int listY = 10;

        context.drawText(this.textRenderer, Text.literal("Party:").formatted(Formatting.UNDERLINE), 8, 20, 0x404040, false);

        int yOffset = 32;
        for (PlayerInfo member : partyMembers) {
            String status = member.isReady ? "✔" : "✘";
            int color = member.isReady ? 0x00FF00 : 0xFF0000;
            String name = member.name;
            if (member.isOwner) name += " (♔)"; // King icon for owner

            // Draw Name and Status inside the GUI area (top left empty space)
            // Assuming standard texture has some space top-left
            context.drawText(this.textRenderer, Text.literal(status).formatted(member.isReady ? Formatting.GREEN : Formatting.RED), 8, yOffset, color, false);
            context.drawText(this.textRenderer, Text.literal(name).formatted(Formatting.DARK_GRAY), 20, yOffset, 0x404040, false);

            yOffset += 10;
        }
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        int i = (this.width - this.backgroundWidth) / 2;
        int j = (this.height - this.backgroundHeight) / 2;
        context.drawTexture(TEXTURE, i, j, 0, 0, this.backgroundWidth, this.backgroundHeight, this.backgroundWidth, this.backgroundHeight);
    }
}