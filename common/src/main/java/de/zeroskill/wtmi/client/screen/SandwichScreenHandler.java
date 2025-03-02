package de.zeroskill.wtmi.client.screen;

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

public class SandwichScreenHandler extends ScreenHandler {
    public final Inventory inventory;

    public SandwichScreenHandler(int syncId, PlayerInventory playerInventory) {
        this(syncId, playerInventory, new SimpleInventory(12));
    }

    public SandwichScreenHandler(int syncId, PlayerInventory playerInventory, Inventory inventory) {
        super(ScreenInit.SANDWICH_SCREEN_HANDLER_SCREEN_HANDLER_TYPE, syncId);
        checkSize(inventory, 12);
        this.inventory = inventory;
        setupSlots(inventory, playerInventory);
    }

    private void setupSlots(Inventory inventory, PlayerInventory playerInventory) {
        this.addSlot(new Slot(inventory, 10, 105, 39) {
            @Override
            public boolean canInsert(ItemStack stack) {
                return SandwichUtil.isBreadOrBaguette(stack);
            }
        });

        for (int i = 0; i < 6; i++) {
            int x = 14 + (i * 18);
            this.addSlot(new Slot(inventory, i, x, 66) {
                @Override
                public boolean canInsert(ItemStack stack) {
                    return ItemTagUtils.isIngredient(stack);
                }

                @Override
                public int getMaxItemCount() {
                    return 1;
                }
            });
        }

        for (int i = 6; i < 10; i++) {
            int x = 14 + ((i - 6) * 18);
            this.addSlot(new Slot(inventory, i, x, 39) {
                @Override
                public boolean canInsert(ItemStack stack) {
                    return ItemTagUtils.isCondiment(stack);
                }

                @Override
                public int getMaxItemCount() {
                    return 1;
                }
            });
        }

        this.addSlot(new Slot(inventory, 11, 149, 66) {
            @Override
            public boolean canInsert(ItemStack stack) {
                return false;
            }

            @Override
            public boolean canTakeItems(PlayerEntity playerEntity) {
                return !this.getStack().isEmpty();
            }

            @Override
            public void onTakeItem(PlayerEntity player, ItemStack stack) {
                if (!player.getWorld().isClient) {
                    ItemStack cursorStack = player.currentScreenHandler.getCursorStack();

                    if (cursorStack.isEmpty()) {
                        player.currentScreenHandler.setCursorStack(stack.copy());
                    } else if (ItemStack.areItemsAndComponentsEqual(cursorStack, stack)) {
                        cursorStack.increment(stack.getCount());
                    }

                    inventory.setStack(11, ItemStack.EMPTY);
                    inventory.markDirty();
                } else {
                    NetworkManager.sendToServer(new TakeSandwichPacket());
                }

                super.onTakeItem(player, stack);
            }
        });

        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 9; x++) {
                this.addSlot(new Slot(playerInventory, x + (y + 1) * 9, 14 + x * 18, 106 + y * 18));
            }
        }

        for (int x = 0; x < 9; x++) {
            this.addSlot(new Slot(playerInventory, x, 6 + 8 + x * 18, 22 + 142));
        }
    }

    public void createSandwichAndConsumeIngredients() {
        inventory.markDirty();
        SandwichUtil.createSandwichAndConsumeIngredients(this.inventory, this.slots.get(11));
        this.onContentChanged(this.inventory);
        this.sendContentUpdates();
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return this.inventory.canPlayerUse(player);
    }
}
