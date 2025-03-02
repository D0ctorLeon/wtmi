package de.zeroskill.wtmi.net;

import de.zeroskill.wtmi.client.screen.SandwichScreenHandler;
import dev.architectury.networking.NetworkManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;

public class WtmiNetworking {
    public static void registerPackets() {
        // Packet for creating a sandwich
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, CreateSandwichPacket.ID, CreateSandwichPacket.CODEC,
                (packet, context) -> context.queue(() -> handleMakeSandwich(context.getPlayer())));

        // Packet for taking a sandwich
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, TakeSandwichPacket.ID, TakeSandwichPacket.CODEC,
                (packet, context) -> context.queue(() -> handleTakeSandwich(context.getPlayer())));
    }

    private static void handleMakeSandwich(PlayerEntity player) {
        if (player != null && player.currentScreenHandler instanceof SandwichScreenHandler handler) {
            handler.createSandwichAndConsumeIngredients();
        }
    }

    private static void handleTakeSandwich(PlayerEntity player) {
        if (player != null && player.currentScreenHandler instanceof SandwichScreenHandler container) {
            ItemStack sandwich = container.getSlot(11).getStack();
            ItemStack cursorStack = player.currentScreenHandler.getCursorStack();

            if (!sandwich.isEmpty()) {
                if (cursorStack.isEmpty()) {
                    player.currentScreenHandler.setCursorStack(sandwich.copy());
                    container.getSlot(11).setStack(ItemStack.EMPTY);
                } else if (ItemStack.areItemsAndComponentsEqual(cursorStack, sandwich)) {
                    int totalAmount = cursorStack.getCount() + sandwich.getCount();
                    int maxCount = Math.min(cursorStack.getMaxCount(), sandwich.getMaxCount());

                    if (totalAmount <= maxCount) {
                        cursorStack.increment(sandwich.getCount());
                        container.getSlot(11).setStack(ItemStack.EMPTY);
                    } else {
                        int remainingAmount = totalAmount - maxCount;
                        cursorStack.setCount(maxCount);
                        sandwich.setCount(remainingAmount);
                        container.getSlot(11).setStack(sandwich);
                    }
                }

                container.inventory.markDirty();
                container.onContentChanged(container.inventory);
            }
        }
    }
}

