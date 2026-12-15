package de.zeroskill.wtmi.client.screen;

import de.zeroskill.wtmi.blockentities.PicnicTableBlockEntity;
import de.zeroskill.wtmi.calculator.SandwichCatalog;
import de.zeroskill.wtmi.data.WtmiDataManager;
import de.zeroskill.wtmi.init.ScreenInit;
import de.zeroskill.wtmi.item.CondimentItem;
import de.zeroskill.wtmi.item.IngredientItem;
import de.zeroskill.wtmi.util.ItemTagUtils;
import de.zeroskill.wtmi.util.SandwichUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;

import java.util.function.Predicate;

public class SandwichScreenHandler extends ScreenHandler {
    // Handler slot index layout:
    // 0: Bread (inv 10)
    // 1..6: Fillings (inv 0..5)
    // 7..10: Condiments (inv 6..9)
    // 11: Result (inv 11)
    // 12..38: Player main inventory (27)
    // 39..47: Player hotbar (9)
    public static final int HANDLER_SLOT_BREAD = 0;
    public static final int HANDLER_SLOT_FILLING_START = 1;
    public static final int HANDLER_SLOT_FILLING_END = 7; // exclusive
    public static final int HANDLER_SLOT_CONDIMENT_START = 7;
    public static final int HANDLER_SLOT_CONDIMENT_END = 11; // exclusive
    public static final int HANDLER_SLOT_RESULT = 11;
    public static final int PLAYER_INV_START = 12;
    public static final int PLAYER_HOTBAR_START = 39;
    public static final int PLAYER_INV_END = 48; // exclusive

    public final Inventory inventory;
    public final PicnicTableBlockEntity blockEntity;
    private final PropertyDelegate propertyDelegate;

    public SandwichScreenHandler(int syncId, PlayerInventory playerInventory) {
        this(syncId, playerInventory, new SimpleInventory(PicnicTableBlockEntity.INVENTORY_SIZE), new ArrayPropertyDelegate(1));
    }

    public SandwichScreenHandler(int syncId, PlayerInventory playerInventory, Inventory inventory) {
        this(syncId, playerInventory, inventory,
                inventory instanceof PicnicTableBlockEntity be ? be.getPropertyDelegate() : new ArrayPropertyDelegate(1));
    }

    public SandwichScreenHandler(int syncId, PlayerInventory playerInventory, Inventory inventory, PropertyDelegate propertyDelegate) {
        super(ScreenInit.SANDWICH_SCREEN_HANDLER_SCREEN_HANDLER_TYPE, syncId);
        checkSize(inventory, PicnicTableBlockEntity.INVENTORY_SIZE);
        checkDataCount(propertyDelegate, 1);
        this.inventory = inventory;
        this.propertyDelegate = propertyDelegate;
        this.addProperties(propertyDelegate);

        if (inventory instanceof PicnicTableBlockEntity be) {
            this.blockEntity = be;
            be.onPlayerOpen(playerInventory.player);
        } else {
            this.blockEntity = null;
        }
        setupSlots(inventory, playerInventory);
    }

    public int getViewerCount() {
        return Math.max(1, propertyDelegate.get(0));
    }

    public static boolean isValidBread(ItemStack stack) {
        return !stack.isEmpty() && SandwichUtil.isBreadOrBaguette(stack);
    }

    public static boolean isValidFilling(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        String itemId = Registries.ITEM.getId(stack.getItem()).toString();
        SandwichCatalog catalog = WtmiDataManager.getCatalog();
        if (catalog.findIngredient(itemId).isPresent()) {
            return true;
        }
        return stack.getItem() instanceof IngredientItem || ItemTagUtils.isIngredient(stack);
    }

    public static boolean isValidCondiment(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        String itemId = Registries.ITEM.getId(stack.getItem()).toString();
        SandwichCatalog catalog = WtmiDataManager.getCatalog();
        if (catalog.findCondiment(itemId).isPresent()) {
            return true;
        }
        return stack.getItem() instanceof CondimentItem || ItemTagUtils.isCondiment(stack);
    }

    public boolean hasBread() {
        return isValidBread(inventory.getStack(PicnicTableBlockEntity.SLOT_BREAD));
    }

    public boolean hasAnyFilling() {
        for (int i = PicnicTableBlockEntity.SLOT_FILLING_START; i <= PicnicTableBlockEntity.SLOT_FILLING_END; i++) {
            if (!inventory.getStack(i).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    public boolean hasAnyCondiment() {
        for (int i = PicnicTableBlockEntity.SLOT_CONDIMENT_START; i <= PicnicTableBlockEntity.SLOT_CONDIMENT_END; i++) {
            if (!inventory.getStack(i).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    public boolean isResultEmpty() {
        return inventory.getStack(PicnicTableBlockEntity.SLOT_RESULT).isEmpty();
    }

    public boolean canCraft() {
        return hasBread() && hasAnyFilling() && hasAnyCondiment() && isResultEmpty();
    }

    @Override
    public void onClosed(PlayerEntity player) {
        super.onClosed(player);
        if (blockEntity != null) {
            blockEntity.onPlayerClose(player);
        }
    }

    private void setupSlots(Inventory inventory, PlayerInventory playerInventory) {
        // Handler slot 0: Bread (inv 10)
        this.addSlot(new FilteredSlot(inventory, PicnicTableBlockEntity.SLOT_BREAD, 105, 39, SandwichScreenHandler::isValidBread));

        // Handler slots 1..6: Fillings (inv 0..5)
        for (int i = 0; i < 6; i++) {
            this.addSlot(new FilteredSlot(inventory, PicnicTableBlockEntity.SLOT_FILLING_START + i, 14 + (i * 18), 66, SandwichScreenHandler::isValidFilling));
        }

        // Handler slots 7..10: Condiments (inv 6..9)
        for (int i = 0; i < 4; i++) {
            this.addSlot(new FilteredSlot(inventory, PicnicTableBlockEntity.SLOT_CONDIMENT_START + i, 14 + (i * 18), 39, SandwichScreenHandler::isValidCondiment));
        }

        // Handler slot 11: Result (inv 11) - output-only, single server-authoritative extraction path
        this.addSlot(new Slot(inventory, PicnicTableBlockEntity.SLOT_RESULT, 149, 66) {
            @Override
            public boolean canInsert(ItemStack stack) {
                return false;
            }

            @Override
            public boolean canTakeItems(PlayerEntity player) {
                return !getStack().isEmpty();
            }
        });

        // Player Main Inventory (handler slots 12..38)
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 9; x++) {
                this.addSlot(new Slot(playerInventory, x + (y + 1) * 9, 14 + x * 18, 106 + y * 18));
            }
        }
        // Player Hotbar (handler slots 39..47)
        for (int x = 0; x < 9; x++) {
            this.addSlot(new Slot(playerInventory, x, 14 + x * 18, 164));
        }
    }

    private static class FilteredSlot extends Slot {
        private final Predicate<ItemStack> filter;

        public FilteredSlot(Inventory inventory, int index, int x, int y, Predicate<ItemStack> filter) {
            super(inventory, index, x, y);
            this.filter = filter;
        }

        @Override
        public boolean canInsert(ItemStack stack) {
            return filter.test(stack);
        }

        @Override
        public int getMaxItemCount() {
            return 1;
        }
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int slotIndex) {
        if (slotIndex < 0 || slotIndex >= this.slots.size()) {
            return ItemStack.EMPTY;
        }
        Slot slot = this.slots.get(slotIndex);
        if (!slot.hasStack()) {
            return ItemStack.EMPTY;
        }

        ItemStack slotStack = slot.getStack();
        ItemStack originalCopy = slotStack.copy();

        if (slotIndex == HANDLER_SLOT_RESULT) {
            // Output slot -> player inventory
            if (!this.insertItem(slotStack, PLAYER_INV_START, PLAYER_INV_END, true)) {
                return ItemStack.EMPTY;
            }
            slot.onQuickTransfer(slotStack, originalCopy);
        } else if (slotIndex < PLAYER_INV_START) {
            // Table input slot -> player inventory
            if (!this.insertItem(slotStack, PLAYER_INV_START, PLAYER_INV_END, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            // Player inventory -> matching table input slot
            boolean moved = false;
            if (isValidBread(slotStack)) {
                moved = this.insertItem(slotStack, HANDLER_SLOT_BREAD, HANDLER_SLOT_BREAD + 1, false);
            } else if (isValidFilling(slotStack)) {
                moved = this.insertItem(slotStack, HANDLER_SLOT_FILLING_START, HANDLER_SLOT_FILLING_END, false);
            } else if (isValidCondiment(slotStack)) {
                moved = this.insertItem(slotStack, HANDLER_SLOT_CONDIMENT_START, HANDLER_SLOT_CONDIMENT_END, false);
            }

            if (!moved) {
                // Fallback: move between main inventory and hotbar
                if (slotIndex < PLAYER_HOTBAR_START) {
                    if (!this.insertItem(slotStack, PLAYER_HOTBAR_START, PLAYER_INV_END, false)) {
                        return ItemStack.EMPTY;
                    }
                } else {
                    if (!this.insertItem(slotStack, PLAYER_INV_START, PLAYER_HOTBAR_START, false)) {
                        return ItemStack.EMPTY;
                    }
                }
            }
        }

        if (slotStack.isEmpty()) {
            slot.setStack(ItemStack.EMPTY);
        } else {
            slot.markDirty();
        }

        if (slotStack.getCount() == originalCopy.getCount()) {
            return ItemStack.EMPTY;
        }

        slot.onTakeItem(player, slotStack);
        return originalCopy;
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return this.inventory.canPlayerUse(player);
    }
}