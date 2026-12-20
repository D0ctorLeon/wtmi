package de.zeroskill.wtmi.admin;

import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.calculator.CalcPowerType;
import de.zeroskill.wtmi.data.PowerSettings;
import de.zeroskill.wtmi.data.WtmiDataManager;
import de.zeroskill.wtmi.data.WtmiDataSnapshot;
import de.zeroskill.wtmi.data.WtmiRuntimeOverrides;
import dev.architectury.platform.Platform;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Pure vanilla 6-row Chest GUI ({@code /wtmi settings}) for server admins and singleplayer hosts.
 * Allows live tuning of duration, lifecycle rules, all 10 Meal Powers, datapack reload, and reset
 * without editing JSON files or restarting the server.
 */
public final class WtmiSettingsMenu {
    private static final int ROWS = 6;
    private static final int TOTAL_SLOTS = ROWS * 9;

    // Row 0: Global Actions
    private static final int SLOT_RELOAD = 2;
    private static final int SLOT_INFO = 4;
    private static final int SLOT_RESET = 6;

    // Row 1: Duration & Lifecycle Toggles
    private static final int SLOT_DURATION = 10;
    private static final int SLOT_PERSIST_DEATH = 12;
    private static final int SLOT_PERSIST_RESTART = 13;
    private static final int SLOT_REPLACE_ON_EAT = 14;
    private static final int SLOT_ENCOUNTER_FALLBACK = 16;

    // Row 3: Powers 1-5
    private static final int SLOT_POWER_ENCOUNTER = 29;
    private static final int SLOT_POWER_CATCHING = 30;
    private static final int SLOT_POWER_EXP = 31;
    private static final int SLOT_POWER_ITEM_DROP = 32;
    private static final int SLOT_POWER_SPARKLING = 33;

    // Row 4: Powers 6-10
    private static final int SLOT_POWER_HUMUNGO = 38;
    private static final int SLOT_POWER_TEENSY = 39;
    private static final int SLOT_POWER_TITLE = 40;
    private static final int SLOT_POWER_EGG = 41;
    private static final int SLOT_POWER_RAID = 42;

    // Row 5: Close
    private static final int SLOT_CLOSE = 49;

    private static final int MIN_DURATION_TICKS = 1 * 60 * 20;     // 1 min
    private static final int MAX_DURATION_TICKS = 240 * 60 * 20;   // 240 min
    private static final double[] SCALE_STEPS = {0.5, 0.75, 1.0, 1.5, 2.0};

    private WtmiSettingsMenu() {
    }

    public static void init() {
        // Static entry hook for mod initialization if needed
    }

    public static void open(ServerPlayerEntity player) {
        if (player == null) {
            return;
        }
        MinecraftServer server = player.getServer();
        boolean allowed = player.hasPermissionLevel(2) || (server != null && server.isSingleplayer());
        if (!allowed) {
            player.sendMessage(Text.translatable("message.wtmi.admin.no_permission").formatted(Formatting.RED), false);
            return;
        }

        player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                (syncId, playerInventory, p) -> new WtmiSettingsScreenHandler(syncId, playerInventory, player),
                Text.translatable("gui.wtmi.settings.title")
        ));
    }

    private static boolean isCobbreedingLoaded() {
        return Platform.isModLoaded("cobbreeding");
    }

    private static boolean isRaidDensLoaded() {
        return Platform.isModLoaded("cobblemonraiddens") || Platform.isModLoaded("cobblemon_raid_dens");
    }

    public static final class WtmiSettingsScreenHandler extends GenericContainerScreenHandler {
        private final SimpleInventory menuInventory;
        private final ServerPlayerEntity viewer;

        public WtmiSettingsScreenHandler(int syncId, PlayerInventory playerInventory, ServerPlayerEntity viewer) {
            this(syncId, playerInventory, new SimpleInventory(TOTAL_SLOTS), viewer);
        }

        private WtmiSettingsScreenHandler(int syncId, PlayerInventory playerInventory, SimpleInventory menuInventory, ServerPlayerEntity viewer) {
            super(ScreenHandlerType.GENERIC_9X6, syncId, playerInventory, menuInventory, ROWS);
            this.menuInventory = menuInventory;
            this.viewer = viewer;
            populateItems();
        }

        @Override
        public ItemStack quickMove(PlayerEntity player, int slot) {
            return ItemStack.EMPTY;
        }

        @Override
        public boolean canInsertIntoSlot(ItemStack stack, Slot slot) {
            return slot.id >= TOTAL_SLOTS;
        }

        @Override
        public void onSlotClick(int slotIndex, int button, SlotActionType actionType, PlayerEntity player) {
            // Block all item manipulation inside the 54-slot chest menu
            if (slotIndex >= 0 && slotIndex < TOTAL_SLOTS) {
                if (player instanceof ServerPlayerEntity sp
                        && (actionType == SlotActionType.PICKUP || actionType == SlotActionType.QUICK_MOVE)) {
                    boolean rightClick = (button == 1);
                    boolean shift = (actionType == SlotActionType.QUICK_MOVE);
                    handleControlClick(sp, slotIndex, rightClick, shift);
                    populateItems();
                }
                this.syncState();
                return;
            }
            // Prevent shift-clicking player items into the admin menu
            if (actionType == SlotActionType.QUICK_MOVE) {
                this.syncState();
                return;
            }
            super.onSlotClick(slotIndex, button, actionType, player);
        }

        private void handleControlClick(ServerPlayerEntity player, int slot, boolean rightClick, boolean shift) {
            PowerSettings effective = WtmiDataManager.getEffectivePowerSettings();
            WtmiRuntimeOverrides overrides = WtmiDataManager.getRuntimeOverrides();

            switch (slot) {
                case SLOT_RELOAD -> {
                    playClick(player, 1.2f);
                    try {
                        Path overridesPath = Platform.getConfigFolder().resolve("wtmi_overrides.json");
                        overrides.load(overridesPath);
                    } catch (Exception e) {
                        Wtmi.LOGGER.warn("[WTMI] Failed reloading wtmi_overrides.json: {}", e.getMessage());
                    }
                    MinecraftServer server = player.getServer();
                    if (server != null) {
                        server.reloadResources(server.getDataPackManager().getEnabledNames()).thenRun(() -> {
                            WtmiDataManager.syncToAllPlayers();
                            player.sendMessage(Text.translatable("message.wtmi.admin.reloaded").formatted(Formatting.GREEN), false);
                        });
                    } else {
                        WtmiDataManager.syncToAllPlayers();
                        player.sendMessage(Text.translatable("message.wtmi.admin.reloaded").formatted(Formatting.GREEN), false);
                    }
                }
                case SLOT_RESET -> {
                    playClick(player, 0.8f);
                    WtmiDataManager.resetRuntimeOverrides();
                    player.sendMessage(Text.translatable("message.wtmi.admin.reset_done").formatted(Formatting.YELLOW), false);
                }
                case SLOT_DURATION -> {
                    playClick(player, rightClick ? 0.9f : 1.1f);
                    int stepMinutes = shift ? 1 : 5;
                    int deltaTicks = (rightClick ? -stepMinutes : stepMinutes) * 60 * 20;
                    int nextTicks = Math.max(MIN_DURATION_TICKS, Math.min(MAX_DURATION_TICKS, effective.defaultDurationTicks() + deltaTicks));
                    overrides.setDefaultDurationTicks(nextTicks);
                    WtmiDataManager.saveRuntimeOverrides();
                }
                case SLOT_PERSIST_DEATH -> {
                    playClick(player, 1.0f);
                    overrides.setPersistAcrossDeath(!effective.persistAcrossDeath());
                    WtmiDataManager.saveRuntimeOverrides();
                }
                case SLOT_PERSIST_RESTART -> {
                    playClick(player, 1.0f);
                    overrides.setPersistAcrossRestart(!effective.persistAcrossRestart());
                    WtmiDataManager.saveRuntimeOverrides();
                }
                case SLOT_REPLACE_ON_EAT -> {
                    playClick(player, 1.0f);
                    overrides.setReplaceActiveMealOnEat(!effective.replaceActiveMealOnEat());
                    WtmiDataManager.saveRuntimeOverrides();
                }
                case SLOT_ENCOUNTER_FALLBACK -> {
                    playClick(player, 1.0f);
                    PowerSettings.EncounterFallbackStrategy next =
                            effective.encounterFallbackStrategy() == PowerSettings.EncounterFallbackStrategy.NORMAL_SELECTION
                                    ? PowerSettings.EncounterFallbackStrategy.CANCEL_SPAWN
                                    : PowerSettings.EncounterFallbackStrategy.NORMAL_SELECTION;
                    overrides.setEncounterFallbackStrategy(next);
                    WtmiDataManager.saveRuntimeOverrides();
                }
                case SLOT_POWER_ENCOUNTER -> handlePowerClick(player, CalcPowerType.ENCOUNTER_POWER, rightClick);
                case SLOT_POWER_CATCHING -> handlePowerClick(player, CalcPowerType.CATCHING_POWER, rightClick);
                case SLOT_POWER_EXP -> handlePowerClick(player, CalcPowerType.EXP_POINT_POWER, rightClick);
                case SLOT_POWER_ITEM_DROP -> handlePowerClick(player, CalcPowerType.ITEM_DROP_POWER, rightClick);
                case SLOT_POWER_SPARKLING -> handlePowerClick(player, CalcPowerType.SPARKLING_POWER, rightClick);
                case SLOT_POWER_HUMUNGO -> handlePowerClick(player, CalcPowerType.HUMUNGO_POWER, rightClick);
                case SLOT_POWER_TEENSY -> handlePowerClick(player, CalcPowerType.TEENSY_POWER, rightClick);
                case SLOT_POWER_TITLE -> handlePowerClick(player, CalcPowerType.TITLE_POWER, rightClick);
                case SLOT_POWER_EGG -> handlePowerClick(player, CalcPowerType.EGG_POWER, rightClick);
                case SLOT_POWER_RAID -> handlePowerClick(player, CalcPowerType.RAID_POWER, rightClick);
                case SLOT_CLOSE -> {
                    playClick(player, 0.9f);
                    player.closeHandledScreen();
                }
                default -> {
                    // Decorative border slot
                }
            }
        }

        private void handlePowerClick(ServerPlayerEntity player, CalcPowerType powerType, boolean rightClick) {
            if (powerType == CalcPowerType.TITLE_POWER || powerType == CalcPowerType.RAID_POWER) {
                playClick(player, 0.7f);
                String msgKey = powerType == CalcPowerType.TITLE_POWER
                        ? "message.wtmi.admin.unsupported_title_1_5_2"
                        : "message.wtmi.admin.unsupported_raid_1_5_2";
                player.sendMessage(Text.translatable(msgKey).formatted(Formatting.RED), false);
                return;
            }

            PowerSettings base = WtmiDataManager.getSnapshot().powerSettings();
            PowerSettings effective = WtmiDataManager.getEffectivePowerSettings();
            WtmiRuntimeOverrides overrides = WtmiDataManager.getRuntimeOverrides();

            if (!rightClick) {
                playClick(player, effective.isPowerEnabled(powerType) ? 0.85f : 1.15f);
                overrides.setPowerEnabled(powerType, !effective.isPowerEnabled(powerType));
                WtmiDataManager.saveRuntimeOverrides();
                return;
            }

            // Right-click: cycle global strength/multiplier scale (0.5x, 0.75x, 1.0x, 1.5x, 2.0x)
            if (powerType == CalcPowerType.HUMUNGO_POWER || powerType == CalcPowerType.TEENSY_POWER) {
                playClick(player, 0.7f);
                player.sendMessage(Text.translatable("message.wtmi.admin.size_datapack_only").formatted(Formatting.GRAY), true);
                return;
            }

            playClick(player, 1.1f);
            double currentScale = inferCurrentScale(powerType, base, effective);
            double nextScale = nextScaleStep(currentScale);
            applyPowerScale(powerType, base, overrides, nextScale);
            WtmiDataManager.saveRuntimeOverrides();
        }

        private static double nextScaleStep(double current) {
            for (int i = 0; i < SCALE_STEPS.length; i++) {
                if (Math.abs(SCALE_STEPS[i] - current) < 0.06) {
                    return SCALE_STEPS[(i + 1) % SCALE_STEPS.length];
                }
            }
            for (double step : SCALE_STEPS) {
                if (step > current) {
                    return step;
                }
            }
            return SCALE_STEPS[0];
        }

        private static double inferCurrentScale(CalcPowerType powerType, PowerSettings base, PowerSettings effective) {
            return switch (powerType) {
                case ENCOUNTER_POWER -> safeRatio(effective.encounterForceChance(1), base.encounterForceChance(1));
                case CATCHING_POWER -> safeDeltaRatio(effective.catchingMultiplier(1), base.catchingMultiplier(1));
                case EXP_POINT_POWER -> safeDeltaRatio(effective.expPointMultiplier(1), base.expPointMultiplier(1));
                case ITEM_DROP_POWER -> safeRatio(effective.itemDropExtraChance(1), base.itemDropExtraChance(1));
                case SPARKLING_POWER -> safeRatio(effective.sparklingExtraRolls(2), base.sparklingExtraRolls(2));
                case TITLE_POWER -> safeRatio(effective.titleExtraRolls(2), base.titleExtraRolls(2));
                case EGG_POWER -> safeDeltaRatio(effective.eggHatchSpeedMultiplier(1), base.eggHatchSpeedMultiplier(1));
                case RAID_POWER -> safeRatio(effective.raidExtraRewards(2), base.raidExtraRewards(2));
                default -> 1.0;
            };
        }

        private static double safeRatio(double eff, double base) {
            if (base <= 0.0001) {
                return 1.0;
            }
            return eff / base;
        }

        private static double safeDeltaRatio(double eff, double base) {
            double baseDelta = base - 1.0;
            if (baseDelta <= 0.0001) {
                return 1.0;
            }
            return Math.max(0.0, (eff - 1.0) / baseDelta);
        }

        private static void applyPowerScale(CalcPowerType powerType, PowerSettings base, WtmiRuntimeOverrides overrides, double scale) {
            boolean isDefault = Math.abs(scale - 1.0) < 0.001;
            switch (powerType) {
                case ENCOUNTER_POWER -> overrides.setEncounterForceChances(isDefault ? null : scaleProbabilities(base.encounterForceChances(), scale));
                case CATCHING_POWER -> overrides.setCatchingMultipliers(isDefault ? null : scaleMultipliers(base.catchingMultipliers(), scale));
                case EXP_POINT_POWER -> overrides.setExpPointMultipliers(isDefault ? null : scaleMultipliers(base.expPointMultipliers(), scale));
                case ITEM_DROP_POWER -> overrides.setItemDropExtraChances(isDefault ? null : scaleProbabilities(base.itemDropExtraChances(), scale));
                case SPARKLING_POWER -> overrides.setSparklingExtraRolls(isDefault ? null : scaleInts(base.sparklingExtraRolls(), scale));
                case TITLE_POWER -> overrides.setTitleExtraRolls(isDefault ? null : scaleInts(base.titleExtraRolls(), scale));
                case EGG_POWER -> {
                    overrides.setEggHatchSpeedMultipliers(isDefault ? null : scaleMultipliers(base.eggHatchSpeedMultipliers(), scale));
                    overrides.setEggBasketRateMultipliers(isDefault ? null : scaleMultipliers(base.eggBasketRateMultipliers(), scale));
                }
                case RAID_POWER -> overrides.setRaidExtraRewards(isDefault ? null : scaleInts(base.raidExtraRewards(), scale));
                default -> {
                }
            }
        }

        private static double[] scaleProbabilities(double[] base, double scale) {
            double[] out = new double[3];
            for (int i = 0; i < 3; i++) {
                out[i] = Math.round(Math.max(0.0, Math.min(1.0, base[i] * scale)) * 1000.0) / 1000.0;
            }
            return out;
        }

        public static double[] scaleMultipliers(double[] base, double scale) {
            double[] out = new double[3];
            for (int i = 0; i < 3; i++) {
                double scaled = 1.0 + Math.max(0.0, (base[i] - 1.0) * scale);
                out[i] = Math.round(scaled * 1000.0) / 1000.0;
            }
            return out;
        }

        private static int[] scaleInts(int[] base, double scale) {
            int[] out = new int[3];
            for (int i = 0; i < 3; i++) {
                out[i] = Math.max(0, (int) Math.round(base[i] * scale));
            }
            return out;
        }

        private void populateItems() {
            ItemStack grayPane = styledItem(Items.GRAY_STAINED_GLASS_PANE, Text.literal(" "), List.of());
            ItemStack darkPane = styledItem(Items.BLACK_STAINED_GLASS_PANE, Text.literal(" "), List.of());

            for (int i = 0; i < TOTAL_SLOTS; i++) {
                menuInventory.setStack(i, (i >= 18 && i <= 26) ? darkPane.copy() : grayPane.copy());
            }

            WtmiDataSnapshot snapshot = WtmiDataManager.getSnapshot();
            PowerSettings base = snapshot.powerSettings();
            PowerSettings effective = WtmiDataManager.getEffectivePowerSettings();
            boolean hasOverrides = !WtmiDataManager.getRuntimeOverrides().isEmpty();

            // Row 0: Global Actions
            menuInventory.setStack(SLOT_RELOAD, styledItem(
                    Items.NETHER_STAR,
                    Text.translatable("gui.wtmi.settings.reload").formatted(Formatting.AQUA, Formatting.BOLD),
                    List.of(
                            Text.translatable("gui.wtmi.settings.reload.desc").formatted(Formatting.GRAY),
                            Text.translatable("gui.wtmi.settings.click_execute").formatted(Formatting.YELLOW)
                    )
            ));

            List<Text> infoLore = new ArrayList<>();
            infoLore.add(Text.translatable(
                    (snapshot.isModifiedFromDefault() || hasOverrides)
                            ? "gui.wtmi.settings.profile.custom"
                            : "gui.wtmi.settings.profile.default"
            ).formatted((snapshot.isModifiedFromDefault() || hasOverrides) ? Formatting.GOLD : Formatting.GREEN));
            infoLore.add(Text.translatable("gui.wtmi.settings.info.counts",
                    snapshot.catalog().ingredientsById().size(),
                    snapshot.catalog().condimentsById().size(),
                    snapshot.catalog().enabledRecipes().size()
            ).formatted(Formatting.GRAY));
            menuInventory.setStack(SLOT_INFO, styledItem(
                    Items.BOOK,
                    Text.translatable("gui.wtmi.settings.info").formatted(Formatting.GOLD, Formatting.BOLD),
                    infoLore
            ));

            menuInventory.setStack(SLOT_RESET, styledItem(
                    Items.BARRIER,
                    Text.translatable("gui.wtmi.settings.reset").formatted(Formatting.RED, Formatting.BOLD),
                    List.of(
                            Text.translatable("gui.wtmi.settings.reset.desc").formatted(Formatting.GRAY),
                            Text.translatable("gui.wtmi.settings.click_execute").formatted(Formatting.YELLOW)
                    )
            ));

            // Row 1: Duration & Lifecycle Toggles
            int minutes = effective.defaultDurationTicks() / (60 * 20);
            menuInventory.setStack(SLOT_DURATION, styledItem(
                    Items.CLOCK,
                    Text.translatable("gui.wtmi.settings.duration").formatted(Formatting.YELLOW, Formatting.BOLD),
                    List.of(
                            Text.translatable("gui.wtmi.settings.duration.value", minutes).formatted(Formatting.WHITE),
                            Text.translatable("gui.wtmi.settings.duration.hint1").formatted(Formatting.GRAY),
                            Text.translatable("gui.wtmi.settings.duration.hint2").formatted(Formatting.GRAY)
                    )
            ));

            menuInventory.setStack(SLOT_PERSIST_DEATH, toggleItem(
                    Items.TOTEM_OF_UNDYING,
                    "gui.wtmi.settings.persist_death",
                    effective.persistAcrossDeath()
            ));

            menuInventory.setStack(SLOT_PERSIST_RESTART, toggleItem(
                    Items.ENDER_CHEST,
                    "gui.wtmi.settings.persist_restart",
                    effective.persistAcrossRestart()
            ));

            menuInventory.setStack(SLOT_REPLACE_ON_EAT, toggleItem(
                    Items.BREAD,
                    "gui.wtmi.settings.replace_on_eat",
                    effective.replaceActiveMealOnEat()
            ));

            boolean cancelFallback = effective.encounterFallbackStrategy() == PowerSettings.EncounterFallbackStrategy.CANCEL_SPAWN;
            menuInventory.setStack(SLOT_ENCOUNTER_FALLBACK, styledItem(
                    Items.COMPASS,
                    Text.translatable("gui.wtmi.settings.encounter_fallback").formatted(Formatting.GOLD, Formatting.BOLD),
                    List.of(
                            Text.translatable("gui.wtmi.settings.current_value",
                                    Text.translatable(cancelFallback
                                            ? "gui.wtmi.settings.fallback.cancel"
                                            : "gui.wtmi.settings.fallback.normal")
                                            .formatted(cancelFallback ? Formatting.RED : Formatting.GREEN)
                            ).formatted(Formatting.GRAY),
                            Text.translatable("gui.wtmi.settings.click_toggle").formatted(Formatting.YELLOW)
                    )
            ));

            // Row 3 & 4: All 10 Meal Powers
            menuInventory.setStack(SLOT_POWER_ENCOUNTER, powerItem(Items.GRASS_BLOCK, CalcPowerType.ENCOUNTER_POWER, base, effective));
            menuInventory.setStack(SLOT_POWER_CATCHING, powerItem(Items.ENDER_PEARL, CalcPowerType.CATCHING_POWER, base, effective));
            menuInventory.setStack(SLOT_POWER_EXP, powerItem(Items.EXPERIENCE_BOTTLE, CalcPowerType.EXP_POINT_POWER, base, effective));
            menuInventory.setStack(SLOT_POWER_ITEM_DROP, powerItem(Items.CHEST, CalcPowerType.ITEM_DROP_POWER, base, effective));
            menuInventory.setStack(SLOT_POWER_SPARKLING, powerItem(Items.AMETHYST_SHARD, CalcPowerType.SPARKLING_POWER, base, effective));

            menuInventory.setStack(SLOT_POWER_HUMUNGO, powerItem(Items.ANVIL, CalcPowerType.HUMUNGO_POWER, base, effective));
            menuInventory.setStack(SLOT_POWER_TEENSY, powerItem(Items.FEATHER, CalcPowerType.TEENSY_POWER, base, effective));
            menuInventory.setStack(SLOT_POWER_TITLE, powerItem(Items.NAME_TAG, CalcPowerType.TITLE_POWER, base, effective));
            menuInventory.setStack(SLOT_POWER_EGG, powerItem(Items.EGG, CalcPowerType.EGG_POWER, base, effective));
            menuInventory.setStack(SLOT_POWER_RAID, powerItem(Items.NETHERITE_SWORD, CalcPowerType.RAID_POWER, base, effective));

            // Row 5: Close button
            menuInventory.setStack(SLOT_CLOSE, styledItem(
                    Items.OAK_DOOR,
                    Text.translatable("gui.wtmi.settings.close").formatted(Formatting.RED),
                    List.of()
            ));
        }

        private static ItemStack toggleItem(Item icon, String keyPrefix, boolean enabled) {
            return styledItem(
                    icon,
                    Text.translatable(keyPrefix).formatted(enabled ? Formatting.GREEN : Formatting.RED, Formatting.BOLD),
                    List.of(
                            Text.translatable("gui.wtmi.settings.status",
                                    Text.translatable(enabled ? "gui.wtmi.settings.on" : "gui.wtmi.settings.off")
                                            .formatted(enabled ? Formatting.GREEN : Formatting.RED)
                            ).formatted(Formatting.GRAY),
                            Text.translatable(keyPrefix + ".desc").formatted(Formatting.DARK_GRAY),
                            Text.translatable("gui.wtmi.settings.click_toggle").formatted(Formatting.YELLOW)
                    )
            );
        }

        private static ItemStack powerItem(Item icon, CalcPowerType powerType, PowerSettings base, PowerSettings effective) {
            boolean enabled = effective.isPowerEnabled(powerType);
            MutableText title = Text.translatable("tooltip.wtmi.power." + powerType.id())
                    .formatted(enabled ? Formatting.GREEN : Formatting.RED, Formatting.BOLD);

            List<Text> lore = new ArrayList<>();
            lore.add(Text.translatable("gui.wtmi.settings.status",
                    Text.translatable(enabled ? "gui.wtmi.settings.enabled" : "gui.wtmi.settings.disabled")
                            .formatted(enabled ? Formatting.GREEN : Formatting.RED)
            ).formatted(Formatting.GRAY));

            lore.add(Text.translatable("gui.wtmi.settings.power_levels", formatPowerLevels(powerType, effective)).formatted(Formatting.AQUA));

            if (powerType == CalcPowerType.EGG_POWER) {
                lore.add(Text.translatable(
                        "gui.wtmi.settings.egg_pasture_rate",
                        String.format(Locale.ROOT, "%.1fx / %.1fx / %.1fx",
                                effective.eggBasketRateMultiplier(1),
                                effective.eggBasketRateMultiplier(2),
                                effective.eggBasketRateMultiplier(3)),
                        effective.eggPastureRangeBlocks()
                ).formatted(Formatting.AQUA));
                boolean loaded = isCobbreedingLoaded();
                lore.add(Text.translatable(
                        loaded ? "gui.wtmi.settings.addon.cobbreeding_loaded" : "gui.wtmi.settings.addon.cobbreeding_missing"
                ).formatted(loaded ? Formatting.GREEN : Formatting.DARK_GRAY));
            } else if (powerType == CalcPowerType.TITLE_POWER) {
                lore.add(Text.translatable("gui.wtmi.settings.unsupported.title_1_5_2").formatted(Formatting.RED));
            } else if (powerType == CalcPowerType.RAID_POWER) {
                lore.add(Text.translatable("gui.wtmi.settings.unsupported.raid_1_5_2").formatted(Formatting.RED));
            }

            lore.add(Text.translatable("gui.wtmi.settings.power.left_click").formatted(Formatting.YELLOW));
            if (powerType == CalcPowerType.HUMUNGO_POWER || powerType == CalcPowerType.TEENSY_POWER) {
                lore.add(Text.translatable("gui.wtmi.settings.power.size_hint").formatted(Formatting.DARK_GRAY));
            } else {
                double scale = inferCurrentScale(powerType, base, effective);
                lore.add(Text.translatable("gui.wtmi.settings.power.right_click",
                        String.format(Locale.ROOT, "%.2fx", scale)
                ).formatted(Formatting.GOLD));
            }

            return styledItem(icon, title, lore);
        }

        private static String formatPowerLevels(CalcPowerType powerType, PowerSettings s) {
            return switch (powerType) {
                case ENCOUNTER_POWER -> String.format(Locale.ROOT, "%.0f%% / %.0f%% / %.0f%%",
                        s.encounterForceChance(1) * 100, s.encounterForceChance(2) * 100, s.encounterForceChance(3) * 100);
                case CATCHING_POWER -> String.format(Locale.ROOT, "%.2fx / %.2fx / %.2fx",
                        s.catchingMultiplier(1), s.catchingMultiplier(2), s.catchingMultiplier(3));
                case EXP_POINT_POWER -> String.format(Locale.ROOT, "%.2fx / %.2fx / %.2fx",
                        s.expPointMultiplier(1), s.expPointMultiplier(2), s.expPointMultiplier(3));
                case ITEM_DROP_POWER -> String.format(Locale.ROOT, "+%.0f%% / +%.0f%% / +%.0f%%",
                        s.itemDropExtraChance(1) * 100, s.itemDropExtraChance(2) * 100, s.itemDropExtraChance(3) * 100);
                case SPARKLING_POWER -> String.format(Locale.ROOT, "+%d / +%d / +%d",
                        s.sparklingExtraRolls(1), s.sparklingExtraRolls(2), s.sparklingExtraRolls(3));
                case TITLE_POWER -> String.format(Locale.ROOT, "+%d / +%d / +%d",
                        s.titleExtraRolls(1), s.titleExtraRolls(2), s.titleExtraRolls(3));
                case HUMUNGO_POWER -> String.format(Locale.ROOT, "%d-%d / %d-%d / %d-%d",
                        s.humungoRange(1).min(), s.humungoRange(1).max(),
                        s.humungoRange(2).min(), s.humungoRange(2).max(),
                        s.humungoRange(3).min(), s.humungoRange(3).max());
                case TEENSY_POWER -> String.format(Locale.ROOT, "%d-%d / %d-%d / %d-%d",
                        s.teensyRange(1).min(), s.teensyRange(1).max(),
                        s.teensyRange(2).min(), s.teensyRange(2).max(),
                        s.teensyRange(3).min(), s.teensyRange(3).max());
                case EGG_POWER -> String.format(Locale.ROOT, "%.2fx / %.2fx / %.2fx",
                        s.eggHatchSpeedMultiplier(1), s.eggHatchSpeedMultiplier(2), s.eggHatchSpeedMultiplier(3));
                case RAID_POWER -> String.format(Locale.ROOT, "+%d / +%d / +%d",
                        s.raidExtraRewards(1), s.raidExtraRewards(2), s.raidExtraRewards(3));
            };
        }

        private static ItemStack styledItem(Item item, Text name, List<Text> lore) {
            ItemStack stack = new ItemStack(item);
            stack.setCustomName(name.copy().setStyle(name.getStyle().withItalic(false)));
            if (!lore.isEmpty()) {
                NbtCompound display = stack.getOrCreateSubNbt(ItemStack.DISPLAY_KEY);
                NbtList loreList = new NbtList();
                for (Text line : lore) {
                    Text nonItalic = line.copy().setStyle(line.getStyle().withItalic(false));
                    loreList.add(NbtString.of(Text.Serializer.toJson(nonItalic)));
                }
                display.put(ItemStack.LORE_KEY, loreList);
            }
            return stack;
        }

        private static void playClick(ServerPlayerEntity player, float pitch) {
            player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), SoundCategory.MASTER, 0.5f, pitch);
        }

        @Override
        public boolean canUse(PlayerEntity player) {
            return player == viewer && player.isAlive();
        }
    }
}
