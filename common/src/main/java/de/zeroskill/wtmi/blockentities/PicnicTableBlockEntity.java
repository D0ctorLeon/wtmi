package de.zeroskill.wtmi.blockentities;

import de.zeroskill.wtmi.client.screen.SandwichScreenHandler;
import de.zeroskill.wtmi.init.BlockEntitesInit;
import de.zeroskill.wtmi.util.ImplementedInventory;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventories;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.text.Text;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

public class PicnicTableBlockEntity extends BlockEntity implements NamedScreenHandlerFactory, ImplementedInventory {
    protected final PropertyDelegate propertyDelegate;
    private final DefaultedList<ItemStack> inventory = DefaultedList.ofSize(12, ItemStack.EMPTY);
    private Text customName; // Field to store the custom name

    // Updated constructor to accept BlockEntityType
    public PicnicTableBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntitesInit.SANDWICH_TABLE_BLOCK_ENTITY.get(), pos, state);
        this.propertyDelegate = new PropertyDelegate() {
            private final int[] properties = new int[1]; // Example size

            @Override
            public int get(int index) {
                return properties[index];
            }

            @Override
            public void set(int index, int value) {
                properties[index] = value;
            }

            @Override
            public int size() {
                return properties.length;
            }
        };
    }

    // Method to set the custom name
    public void setCustomName(Text name) {
        this.customName = name;
    }

    @Override
    public Text getDisplayName() {
        return customName != null ? customName : Text.translatable("container.picnic_table");
    }

    @Nullable
    @Override
    public ScreenHandler createMenu(int syncId, PlayerInventory playerInventory, PlayerEntity player) {
        return new SandwichScreenHandler(syncId, playerInventory, this);
    }

    @Override
    public DefaultedList<ItemStack> getItems() {
        return inventory;
    }

    @Override
    public void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        super.readNbt(nbt, registryLookup);
        Inventories.readNbt(nbt, inventory, registryLookup);
        if (nbt.contains("CustomName", 8)) {
            this.customName = Text.Serialization.fromJson(nbt.getString("CustomName"), registryLookup);
        }
    }


    @Override
    public void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        super.writeNbt(nbt, registryLookup);
        Inventories.writeNbt(nbt, inventory, registryLookup);
        if (this.customName != null) {
            nbt.putString("CustomName", Text.Serialization.toJsonString(this.customName, registryLookup));
        }
    }


    @Override
    public void setStack(int slot, ItemStack stack) {
        ImplementedInventory.super.setStack(slot, stack);
    }

    @Override
    public void clear() {
        inventory.clear();
    }


}
