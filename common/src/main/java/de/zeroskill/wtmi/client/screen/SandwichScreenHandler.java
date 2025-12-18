package de.zeroskill.wtmi.client.screen;

import de.zeroskill.wtmi.blockentities.PicnicTableBlockEntity;
import de.zeroskill.wtmi.init.ScreenInit;
import de.zeroskill.wtmi.net.TakeSandwichPacket;
import de.zeroskill.wtmi.util.ItemTagUtils;
import de.zeroskill.wtmi.util.SandwichUtil;
import dev.architectury.networking.NetworkManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;

import java.util.function.Predicate;

public class SandwichScreenHandler extends ScreenHandler {
    public final Inventory inventory;
    public final PicnicTableBlockEntity blockEntity;

    public SandwichScreenHandler(int syncId, PlayerInventory playerInventory) {
        this(syncId, playerInventory, new SimpleInventory(12));
    }

    public SandwichScreenHandler(int syncId, PlayerInventory playerInventory, Inventory inventory) {
        super(ScreenInit.SANDWICH_SCREEN_HANDLER_SCREEN_HANDLER_TYPE, syncId);
        checkSize(inventory, 12);
        this.inventory = inventory;

        if (inventory instanceof PicnicTableBlockEntity be) {
            this.blockEntity = be;
            be.onPlayerOpen(playerInventory.player);
        } else {
            this.blockEntity = null;
        }
        setupSlots(inventory, playerInventory);
    }

    @Override
    public void onClosed(PlayerEntity player) {
        super.onClosed(player);
        if (blockEntity != null) blockEntity.onPlayerClose(player);
    }

    private void setupSlots(Inventory inventory, PlayerInventory playerInventory) {
        // Bread Slot (10)
        this.addSlot(new SecureSlot(inventory, 10, 105, 39, SandwichUtil::isBreadOrBaguette));

        // Ingredients (0-5)
        for (int i = 0; i < 6; i++) {
            this.addSlot(new SecureSlot(inventory, i, 14 + (i * 18), 66, ItemTagUtils::isIngredient));
        }

        // Condiments (6-9)
        for (int i = 6; i < 10; i++) {
            this.addSlot(new SecureSlot(inventory, i, 14 + ((i - 6) * 18), 39, ItemTagUtils::isCondiment));
        }

        // Result (11)
        this.addSlot(new Slot(inventory, 11, 149, 66) {
            @Override
            public boolean canInsert(ItemStack stack) { return false; }
            @Override
            public boolean canTakeItems(PlayerEntity player) { return !getStack().isEmpty(); }

            @Override
            public void onTakeItem(PlayerEntity player, ItemStack stack) {
                if (player.getWorld().isClient) {
                    NetworkManager.sendToServer(new TakeSandwichPacket());
                }
                // Server logic handled in Packet Handler
                super.onTakeItem(player, stack);
            }
        });

        // Player Inventory
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 9; x++) {
                this.addSlot(new Slot(playerInventory, x + (y + 1) * 9, 14 + x * 18, 106 + y * 18));
            }
        }
        for (int x = 0; x < 9; x++) {
            this.addSlot(new Slot(playerInventory, x, 14 + x * 18, 164));
        }
    }

    // Custom Slot Class for Security
    private class SecureSlot extends Slot {
        private final Predicate<ItemStack> filter;

        public SecureSlot(Inventory inventory, int index, int x, int y, Predicate<ItemStack> filter) {
            super(inventory, index, x, y);
            this.filter = filter;
        }
        @Override public boolean canInsert(ItemStack stack) { return filter.test(stack); }
        @Override public int getMaxItemCount() { return 1; } // Can set to 64 if Creative logic needed later

        @Override
        public boolean canTakeItems(PlayerEntity player) {
            if (blockEntity != null) return blockEntity.canInteractWithSlot(this.id, player);
            return super.canTakeItems(player);
        }

        @Override
        public void setStack(ItemStack stack) {
            super.setStack(stack);
            if (blockEntity != null && inventory instanceof PicnicTableBlockEntity) {
                // We use a dummy player reference or check caller context if possible,
                // but usually slots update via interaction which we catch.
                // Note: Direct setStack doesn't pass player, interactions do.
            }
        }
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int slotIndex) {
        // ... (Keep existing quickMove logic from previous step) ...
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canUse(PlayerEntity player) { return this.inventory.canPlayerUse(player); }
}