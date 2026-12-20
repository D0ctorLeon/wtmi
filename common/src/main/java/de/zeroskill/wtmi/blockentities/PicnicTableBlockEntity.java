package de.zeroskill.wtmi.blockentities;

import de.zeroskill.wtmi.blocks.PicnicTableBlock;
import de.zeroskill.wtmi.calculator.CalculatedPower;
import de.zeroskill.wtmi.calculator.CalculatorResult;
import de.zeroskill.wtmi.calculator.CondimentDefinition;
import de.zeroskill.wtmi.calculator.FixedRecipeDefinition;
import de.zeroskill.wtmi.calculator.IngredientDefinition;
import de.zeroskill.wtmi.calculator.SandwichCatalog;
import de.zeroskill.wtmi.client.screen.SandwichScreenHandler;
import de.zeroskill.wtmi.data.WtmiDataManager;
import de.zeroskill.wtmi.enums.TablePart;
import de.zeroskill.wtmi.init.BlockEntitesInit;
import de.zeroskill.wtmi.misc.SandwichPower;
import de.zeroskill.wtmi.util.ImplementedInventory;
import de.zeroskill.wtmi.util.SandwichRecipesUtil;
import de.zeroskill.wtmi.util.SandwichUtil;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventories;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static de.zeroskill.wtmi.Wtmi.MOD_ID;

public class PicnicTableBlockEntity extends BlockEntity implements NamedScreenHandlerFactory, ImplementedInventory {
    public static final int SLOT_FILLING_START = 0;
    public static final int SLOT_FILLING_END = 5;
    public static final int SLOT_CONDIMENT_START = 6;
    public static final int SLOT_CONDIMENT_END = 9;
    public static final int SLOT_BREAD = 10;
    public static final int SLOT_RESULT = 11;
    public static final int INVENTORY_SIZE = 12;

    private final DefaultedList<ItemStack> inventory = DefaultedList.ofSize(INVENTORY_SIZE, ItemStack.EMPTY);
    private Text customName;
    private UUID ownerUUID;

    private final Set<PlayerEntity> viewers = new HashSet<>();

    private final PropertyDelegate propertyDelegate = new PropertyDelegate() {
        @Override
        public int get(int index) {
            return index == 0 ? viewers.size() : 0;
        }

        @Override
        public void set(int index, int value) {
            // Server-authoritative only
        }

        @Override
        public int size() {
            return 1;
        }
    };

    public PicnicTableBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntitesInit.SANDWICH_TABLE_BLOCK_ENTITY.get(), pos, state);
    }

    public void setOwner(UUID owner) {
        this.ownerUUID = owner;
        markDirty();
    }

    public UUID getOwner() {
        return ownerUUID;
    }

    public PropertyDelegate getPropertyDelegate() {
        return propertyDelegate;
    }

    public Set<PlayerEntity> getViewers() {
        return viewers;
    }

    public void onPlayerOpen(PlayerEntity player) {
        if (player == null) {
            return;
        }
        viewers.add(player);
        updateViewerBlockState();
    }

    public void onPlayerClose(PlayerEntity player) {
        if (player == null) {
            return;
        }
        viewers.remove(player);
        updateViewerBlockState();
    }

    private void updateViewerBlockState() {
        if (world == null || world.isClient || isRemoved()) {
            return;
        }
        BlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof PicnicTableBlock) || state.get(PicnicTableBlock.PART) != TablePart.LEFT) {
            return;
        }
        if (state.contains(PicnicTableBlock.PLAYER_COUNT)) {
            int clamped = Math.min(2, viewers.size());
            if (state.get(PicnicTableBlock.PLAYER_COUNT) != clamped) {
                world.setBlockState(pos, state.with(PicnicTableBlock.PLAYER_COUNT, clamped), Block.NOTIFY_LISTENERS);
            }
        }
    }

    /**
     * Server-authoritative atomic sandwich crafting.
     * Validates reach, open result slot, ingredients + condiments + bread, computes via
     * {@link SandwichUtil#calculateFromInventory}, consumes exactly 1 item per occupied
     * input slot, and places the resulting sandwich in slot 11.
     */
    public boolean craftSandwich(ServerPlayerEntity player) {
        if (world == null || world.isClient || isRemoved() || !canPlayerUse(player)) {
            return false;
        }

        if (!getStack(SLOT_RESULT).isEmpty()) {
            player.sendMessage(Text.translatable("message.wtmi.result_slot_full").formatted(Formatting.RED), true);
            return false;
        }

        ItemStack bread = getStack(SLOT_BREAD);
        if (bread.isEmpty() || !SandwichUtil.isBreadOrBaguette(bread)) {
            player.sendMessage(Text.translatable("message.wtmi.missing_bread").formatted(Formatting.RED), true);
            return false;
        }

        boolean hasFilling = false;
        for (int i = SLOT_FILLING_START; i <= SLOT_FILLING_END; i++) {
            if (!getStack(i).isEmpty()) {
                hasFilling = true;
                break;
            }
        }
        if (!hasFilling) {
            player.sendMessage(Text.translatable("message.wtmi.missing_filling").formatted(Formatting.RED), true);
            return false;
        }

        boolean hasCondiment = false;
        for (int i = SLOT_CONDIMENT_START; i <= SLOT_CONDIMENT_END; i++) {
            if (!getStack(i).isEmpty()) {
                hasCondiment = true;
                break;
            }
        }
        if (!hasCondiment) {
            player.sendMessage(Text.translatable("message.wtmi.missing_condiment").formatted(Formatting.RED), true);
            return false;
        }

        CalculatorResult result = SandwichUtil.calculateFromInventory(this, 1);
        if (!result.isValid()) {
            player.sendMessage(Text.translatable("message.wtmi.craft_invalid").formatted(Formatting.RED), true);
            return false;
        }

        List<SandwichPower> sandwichPowers = new ArrayList<>(result.powers().size());
        for (CalculatedPower cp : result.powers()) {
            sandwichPowers.add(SandwichRecipesUtil.toSandwichPower(cp));
        }

        String sandwichName = result.matchedPresetName().orElse(Text.translatable("gui.wtmi.custom_sandwich").getString());
        Item sandwichItem = Registries.ITEM.get(Identifier.of(MOD_ID, "sandwich"));
        ItemStack crafted = SandwichUtil.getSandwichStack(sandwichItem, sandwichPowers, sandwichName, result.modelData());
        crafted.setCount(1);

        // Atomic consumption after calculation & validation succeeded
        for (int i = 0; i <= SLOT_BREAD; i++) {
            ItemStack slotStack = getStack(i);
            if (!slotStack.isEmpty()) {
                slotStack.decrement(1);
                if (slotStack.isEmpty()) {
                    setStack(i, ItemStack.EMPTY);
                }
            }
        }

        setStack(SLOT_RESULT, crafted);
        markDirty();
        syncOpenHandlers();
        world.playSound(null, pos, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.BLOCKS, 0.7f, 1.15f);
        return true;
    }

    /**
     * Server-authoritative atomic recipe auto-fill.
     * Validates all required items exist in (table input slots + player inventory) before mutating.
     * Handles repeated fillings/condiments cleanly and returns unused table items to the player.
     */
    public boolean applyRecipe(ServerPlayerEntity player, String recipeIdOrName) {
        if (world == null || world.isClient || isRemoved() || !canPlayerUse(player)) {
            return false;
        }
        if (recipeIdOrName == null || recipeIdOrName.isBlank()) {
            return false;
        }

        SandwichCatalog catalog = WtmiDataManager.getCatalog();
        Optional<FixedRecipeDefinition> optRecipe = catalog.recipeById(recipeIdOrName);
        if (optRecipe.isEmpty()) {
            for (FixedRecipeDefinition def : catalog.enabledRecipes()) {
                if (def.name().equalsIgnoreCase(recipeIdOrName)) {
                    optRecipe = Optional.of(def);
                    break;
                }
            }
        }
        if (optRecipe.isEmpty() || !optRecipe.get().isEnabled()) {
            player.sendMessage(Text.translatable("message.wtmi.recipe_not_found").formatted(Formatting.RED), true);
            return false;
        }

        FixedRecipeDefinition recipe = optRecipe.get();
        if (recipe.fillings().size() > 6 || recipe.condiments().size() > 4) {
            player.sendMessage(Text.translatable("message.wtmi.recipe_too_large").formatted(Formatting.RED), true);
            return false;
        }

        // Resolve required items in slot order
        List<Item> requiredFillings = new ArrayList<>(recipe.fillings().size());
        for (String fillingId : recipe.fillings()) {
            Item item = resolveFillingItem(catalog, fillingId);
            if (item == Items.AIR) {
                player.sendMessage(Text.translatable("message.wtmi.recipe_not_found").formatted(Formatting.RED), true);
                return false;
            }
            requiredFillings.add(item);
        }

        List<Item> requiredCondiments = new ArrayList<>(recipe.condiments().size());
        for (String condimentId : recipe.condiments()) {
            Item item = resolveCondimentItem(catalog, condimentId);
            if (item == Items.AIR) {
                player.sendMessage(Text.translatable("message.wtmi.recipe_not_found").formatted(Formatting.RED), true);
                return false;
            }
            requiredCondiments.add(item);
        }

        // Count required items (excluding bread which accepts bread or baguette)
        Map<Item, Integer> neededCounts = new LinkedHashMap<>();
        for (Item item : requiredFillings) {
            neededCounts.merge(item, 1, Integer::sum);
        }
        for (Item item : requiredCondiments) {
            neededCounts.merge(item, 1, Integer::sum);
        }

        boolean creative = player.getAbilities().creativeMode;
        if (!creative) {
            // Check availability across table input slots (0..10) + player main inventory
            List<Text> missingNames = new ArrayList<>();
            if (countAvailableBread(player) < 1) {
                missingNames.add(Items.BREAD.getName());
            }
            for (Map.Entry<Item, Integer> entry : neededCounts.entrySet()) {
                int available = countAvailableItem(player, entry.getKey());
                if (available < entry.getValue()) {
                    int deficit = entry.getValue() - available;
                    MutableText label = Text.empty();
                    if (deficit > 1) {
                        label.append(deficit + "x ");
                    }
                    label.append(entry.getKey().getName());
                    missingNames.add(label);
                }
            }
            if (!missingNames.isEmpty()) {
                MutableText msg = Text.translatable("message.wtmi.missing_ingredients").formatted(Formatting.RED);
                msg.append(Text.literal(" "));
                for (int i = 0; i < missingNames.size(); i++) {
                    if (i > 0) {
                        msg.append(Text.literal(", ").formatted(Formatting.GRAY));
                    }
                    msg.append(missingNames.get(i).copy().formatted(Formatting.YELLOW));
                }
                player.sendMessage(msg, true);
                return false;
            }
        }

        // Atomic transfer: snapshot & clear existing input slots 0..10 into a temporary pool
        List<ItemStack> returnedPool = new ArrayList<>();
        for (int i = 0; i <= SLOT_BREAD; i++) {
            ItemStack existing = getStack(i);
            if (!existing.isEmpty()) {
                returnedPool.add(existing.copy());
                setStack(i, ItemStack.EMPTY);
            }
        }

        // Place fillings into slots 0..5
        for (int i = 0; i < requiredFillings.size(); i++) {
            ItemStack pulled = pullOneItem(requiredFillings.get(i), returnedPool, player, creative);
            setStack(SLOT_FILLING_START + i, pulled);
        }

        // Place condiments into slots 6..9
        for (int i = 0; i < requiredCondiments.size(); i++) {
            ItemStack pulled = pullOneItem(requiredCondiments.get(i), returnedPool, player, creative);
            setStack(SLOT_CONDIMENT_START + i, pulled);
        }

        // Place bread into slot 10
        ItemStack pulledBread = pullOneBread(returnedPool, player, creative);
        setStack(SLOT_BREAD, pulledBread);

        // Return any unused items from previous table contents safely to player
        for (ItemStack leftover : returnedPool) {
            if (!leftover.isEmpty()) {
                player.getInventory().offerOrDrop(leftover);
            }
        }

        markDirty();
        player.getInventory().markDirty();
        syncOpenHandlers();
        world.playSound(null, pos, SoundEvents.UI_BUTTON_CLICK.value(), SoundCategory.BLOCKS, 0.5f, 1.2f);
        return true;
    }

    private Item resolveFillingItem(SandwichCatalog catalog, String id) {
        String itemId = catalog.findIngredient(id).map(IngredientDefinition::itemId).orElse(id);
        Identifier parsed = Identifier.tryParse(itemId);
        return parsed != null ? Registries.ITEM.get(parsed) : Items.AIR;
    }

    private Item resolveCondimentItem(SandwichCatalog catalog, String id) {
        String itemId = catalog.findCondiment(id).map(CondimentDefinition::itemId).orElse(id);
        Identifier parsed = Identifier.tryParse(itemId);
        return parsed != null ? Registries.ITEM.get(parsed) : Items.AIR;
    }

    private int countAvailableItem(ServerPlayerEntity player, Item item) {
        int count = 0;
        for (int i = 0; i <= SLOT_BREAD; i++) {
            ItemStack s = getStack(i);
            if (!s.isEmpty() && s.isOf(item)) {
                count += s.getCount();
            }
        }
        PlayerInventory inv = player.getInventory();
        for (int i = 0; i < inv.main.size(); i++) {
            ItemStack s = inv.main.get(i);
            if (!s.isEmpty() && s.isOf(item)) {
                count += s.getCount();
            }
        }
        return count;
    }

    private int countAvailableBread(ServerPlayerEntity player) {
        int count = 0;
        for (int i = 0; i <= SLOT_BREAD; i++) {
            ItemStack s = getStack(i);
            if (!s.isEmpty() && SandwichUtil.isBreadOrBaguette(s)) {
                count += s.getCount();
            }
        }
        PlayerInventory inv = player.getInventory();
        for (int i = 0; i < inv.main.size(); i++) {
            ItemStack s = inv.main.get(i);
            if (!s.isEmpty() && SandwichUtil.isBreadOrBaguette(s)) {
                count += s.getCount();
            }
        }
        return count;
    }

    private ItemStack pullOneItem(Item item, List<ItemStack> pool, ServerPlayerEntity player, boolean creative) {
        for (ItemStack s : pool) {
            if (!s.isEmpty() && s.isOf(item)) {
                return s.split(1);
            }
        }
        PlayerInventory inv = player.getInventory();
        for (int i = 0; i < inv.main.size(); i++) {
            ItemStack s = inv.main.get(i);
            if (!s.isEmpty() && s.isOf(item)) {
                return s.split(1);
            }
        }
        return creative ? new ItemStack(item, 1) : ItemStack.EMPTY;
    }

    private ItemStack pullOneBread(List<ItemStack> pool, ServerPlayerEntity player, boolean creative) {
        for (ItemStack s : pool) {
            if (!s.isEmpty() && SandwichUtil.isBreadOrBaguette(s)) {
                return s.split(1);
            }
        }
        PlayerInventory inv = player.getInventory();
        for (int i = 0; i < inv.main.size(); i++) {
            ItemStack s = inv.main.get(i);
            if (!s.isEmpty() && SandwichUtil.isBreadOrBaguette(s)) {
                return s.split(1);
            }
        }
        return creative ? new ItemStack(Items.BREAD, 1) : ItemStack.EMPTY;
    }

    private void syncOpenHandlers() {
        for (PlayerEntity viewer : viewers) {
            if (viewer instanceof ServerPlayerEntity sp && sp.currentScreenHandler instanceof SandwichScreenHandler handler) {
                handler.sendContentUpdates();
            }
        }
    }

    @Override
    public boolean canPlayerUse(PlayerEntity player) {
        if (world == null || isRemoved() || world.getBlockEntity(pos) != this) {
            return false;
        }
        return player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 81.0;
    }

    @Override
    public boolean canInsert(int slot, ItemStack stack, @Nullable Direction dir) {
        if (slot == SLOT_RESULT) {
            return false;
        }
        if (slot == SLOT_BREAD) {
            return SandwichScreenHandler.isValidBread(stack);
        }
        if (slot >= SLOT_FILLING_START && slot <= SLOT_FILLING_END) {
            return SandwichScreenHandler.isValidFilling(stack);
        }
        if (slot >= SLOT_CONDIMENT_START && slot <= SLOT_CONDIMENT_END) {
            return SandwichScreenHandler.isValidCondiment(stack);
        }
        return false;
    }

    @Override
    public boolean canExtract(int slot, ItemStack stack, Direction dir) {
        return slot == SLOT_RESULT;
    }

    @Override
    public Text getDisplayName() {
        return customName != null ? customName : Text.translatable("container.picnic_table");
    }

    @Nullable
    @Override
    public ScreenHandler createMenu(int syncId, PlayerInventory playerInventory, PlayerEntity player) {
        return new SandwichScreenHandler(syncId, playerInventory, this, this.propertyDelegate);
    }

    @Override
    public int getMaxCountPerStack() {
        return 1;
    }

    @Override
    public DefaultedList<ItemStack> getItems() {
        return inventory;
    }

    @Override
    public void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        super.readNbt(nbt, registryLookup);
        inventory.clear();
        Inventories.readNbt(nbt, inventory, registryLookup);
        if (nbt.contains("CustomName", 8)) {
            customName = Text.Serialization.fromJson(nbt.getString("CustomName"), registryLookup);
        }
        if (nbt.contains("Owner")) {
            ownerUUID = nbt.getUuid("Owner");
        }
    }

    @Override
    public void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        super.writeNbt(nbt, registryLookup);
        Inventories.writeNbt(nbt, inventory, registryLookup);
        if (customName != null) {
            nbt.putString("CustomName", Text.Serialization.toJsonString(customName, registryLookup));
        }
        if (ownerUUID != null) {
            nbt.putUuid("Owner", ownerUUID);
        }
    }

    public void setCustomName(Text name) {
        this.customName = name;
        markDirty();
    }
}