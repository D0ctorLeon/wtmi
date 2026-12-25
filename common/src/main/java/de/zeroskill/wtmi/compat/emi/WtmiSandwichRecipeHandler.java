package de.zeroskill.wtmi.compat.emi;

import de.zeroskill.wtmi.blockentities.PicnicTableBlockEntity;
import de.zeroskill.wtmi.client.screen.SandwichScreenHandler;
import de.zeroskill.wtmi.net.PlaceRecipePacket;
import dev.emi.emi.api.recipe.EmiPlayerInventory;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.handler.EmiCraftContext;
import dev.emi.emi.api.recipe.handler.EmiRecipeHandler;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * One-click EMI {@code [+]} recipe transfer handler for WTMI's Picnic Table.
 * Delegates ingredient placement to WTMI's server-authoritative {@link PlaceRecipePacket}.
 */
public final class WtmiSandwichRecipeHandler implements EmiRecipeHandler<SandwichScreenHandler> {

    @Override
    public EmiPlayerInventory getInventory(HandledScreen<SandwichScreenHandler> screen) {
        List<EmiStack> stacks = new ArrayList<>();
        PlayerEntity player = MinecraftClient.getInstance().player;
        if (player != null) {
            for (int i = 0; i < player.getInventory().main.size(); i++) {
                ItemStack stack = player.getInventory().main.get(i);
                if (!stack.isEmpty()) {
                    stacks.add(EmiStack.of(stack));
                }
            }
        }
        SandwichScreenHandler handler = screen.getScreenHandler();
        for (int i = 0; i <= PicnicTableBlockEntity.SLOT_BREAD; i++) {
            ItemStack stack = handler.inventory.getStack(i);
            if (!stack.isEmpty()) {
                stacks.add(EmiStack.of(stack));
            }
        }
        return new EmiPlayerInventory(stacks);
    }

    @Override
    public boolean supportsRecipe(EmiRecipe recipe) {
        return recipe instanceof WtmiSandwichEmiRecipe;
    }

    @Override
    public boolean canCraft(EmiRecipe recipe, EmiCraftContext<SandwichScreenHandler> context) {
        PlayerEntity player = MinecraftClient.getInstance().player;
        if (player != null && player.getAbilities().creativeMode) {
            return true;
        }
        return context.getInventory().canCraft(recipe);
    }

    @Override
    public boolean craft(EmiRecipe recipe, EmiCraftContext<SandwichScreenHandler> context) {
        if (!(recipe instanceof WtmiSandwichEmiRecipe wtmiRecipe)) {
            return false;
        }
        PlaceRecipePacket.sendToServer(wtmiRecipe.getRecipeId());
        MinecraftClient.getInstance().setScreen(context.getScreen());
        return true;
    }
}
