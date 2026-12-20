package de.zeroskill.wtmi.compat;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.block.entity.PokemonPastureBlockEntity;
import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.calculator.CalcPowerType;
import de.zeroskill.wtmi.data.PowerSettings;
import de.zeroskill.wtmi.data.WtmiDataManager;
import de.zeroskill.wtmi.meal.ActiveMealManager;
import net.minecraft.block.BlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Optional, zero-compile-dependency Egg Power integration for Cobbreeding 1.7.x ({@code cobbreeding}) on MC 1.20.1:
 * <ol>
 *   <li><b>Hatch Speed:</b> Inspects {@code cobbreeding:pokemon_egg} stacks in inventories of online
 *       players with active Egg Power and reduces their integer NBT {@code "timer"} every 20 server ticks.</li>
 *   <li><b>Pasture Egg Generation Rate:</b> Invoked from {@code CobbreedingPastureTickMixin} (which is
 *       only applied when Cobbreeding is installed via {@code WtmiMixinPlugin}). Uses cached reflection
 *       against {@code ludichat.cobbreeding.PastureBreedingData} to shift {@code startTime} backward
 *       proportionally to {@link PowerSettings#eggBasketRateMultiplier(int)} whenever an online tethered
 *       Pokémon owner or nearby player within {@link PowerSettings#eggPastureRangeBlocks()} has active
 *       Egg Power.</li>
 * </ol>
 */
public final class CobbreedingCompat {
    private static final Identifier POKEMON_EGG_ID = new Identifier(WtmiOptionalCompat.MOD_COBBREEDING, "pokemon_egg");
    private static final String TIMER_NBT_KEY = "timer";
    private static final String PASTURE_DATA_CLASS = "ludichat.cobbreeding.PastureBreedingData";

    private static volatile boolean enabled = false;

    // Lazily resolved reflective handles for Cobbreeding's PastureBreedingData (fail-closed)
    private static volatile boolean pastureBridgeResolved = false;
    private static volatile boolean pastureBridgeAvailable = false;
    private static volatile Field pastureRegistryField;
    private static volatile Method pastureGetTimeMethod;
    private static volatile Method pastureSetTimeMethod;
    private static volatile Method pastureGetEggsMethod;
    private static volatile boolean pastureUsesIntCountdown = false;

    private CobbreedingCompat() {
    }

    static boolean tryInit() {
        enabled = true;
        pastureBridgeResolved = false;
        pastureBridgeAvailable = false;
        return true;
    }

    /**
     * Called once every 20 server ticks from {@link ActiveMealManager#onServerTick(MinecraftServer)}.
     */
    public static void tickEggPower(MinecraftServer server) {
        if (!enabled || server == null) {
            return;
        }

        PowerSettings settings = WtmiDataManager.getEffectivePowerSettings();
        if (!settings.isPowerEnabled(CalcPowerType.EGG_POWER)) {
            return;
        }

        for (UUID playerId : ActiveMealManager.getActivePlayerIds()) {
            int eggLevel = ActiveMealManager.getPowerLevel(playerId, CalcPowerType.EGG_POWER, settings);
            if (eggLevel <= 0) {
                continue;
            }
            double multiplier = settings.eggHatchSpeedMultiplier(eggLevel);
            // Cobbreeding decrements timer by 20 every 20 ticks; extra progress = round(20 * (mult - 1))
            int extraDecrement = (int) Math.round(20.0 * (multiplier - 1.0));
            if (extraDecrement <= 0) {
                continue;
            }

            ServerPlayerEntity player = server.getPlayerManager().getPlayer(playerId);
            if (player == null) {
                continue;
            }

            accelerateInventory(player, extraDecrement);
        }
    }

    /**
     * Called from the optional {@code CobbreedingPastureTickMixin} at the tail of
     * {@link PokemonPastureBlockEntity}'s ticker. Zero-cost O(1) short-circuit when no player on
     * the server has an active meal or outside Cobblemon's pasture update cadence.
     */
    public static void onPastureTick(World world, BlockPos pos, BlockState state, PokemonPastureBlockEntity blockEntity) {
        if (!enabled || world == null || world.isClient() || pos == null || blockEntity == null) {
            return;
        }
        if (!(world instanceof ServerWorld serverWorld)) {
            return;
        }

        // Fast O(1) exit when no player has an active meal
        Set<UUID> activePlayerIds = ActiveMealManager.getActivePlayerIds();
        if (activePlayerIds.isEmpty()) {
            return;
        }

        int updateIntervalTicks = Math.max(1, Cobblemon.config.getPastureBlockUpdateTicks());
        if (world.getTime() % updateIntervalTicks != 0L) {
            return;
        }

        PowerSettings settings = WtmiDataManager.getEffectivePowerSettings();
        if (!settings.isPowerEnabled(CalcPowerType.EGG_POWER)) {
            return;
        }

        if (!ensurePastureBridge()) {
            return;
        }

        MinecraftServer server = serverWorld.getServer();
        if (server == null) {
            return;
        }

        // 1. Collect online owners of Pokémon tethered to this pasture
        List<UUID> onlineOwners = new ArrayList<>();
        for (PokemonPastureBlockEntity.Tethering tethering : blockEntity.getTetheredPokemon()) {
            UUID ownerId = tethering.getPlayerId();
            if (ownerId != null && activePlayerIds.contains(ownerId) && server.getPlayerManager().getPlayer(ownerId) != null) {
                onlineOwners.add(ownerId);
            }
        }

        // 2. Collect online players with active meals within configured pasture range (no world scan)
        List<UUID> nearbyPlayers = new ArrayList<>();
        int rangeBlocks = settings.eggPastureRangeBlocks();
        if (rangeBlocks > 0) {
            double cx = pos.getX() + 0.5;
            double cy = pos.getY() + 0.5;
            double cz = pos.getZ() + 0.5;
            for (UUID playerId : activePlayerIds) {
                ServerPlayerEntity player = server.getPlayerManager().getPlayer(playerId);
                if (player != null && player.getServerWorld() == serverWorld) {
                    if (CobbreedingPastureLogic.isWithinPastureRange(
                            player.getX() - cx,
                            player.getY() - cy,
                            player.getZ() - cz,
                            rangeBlocks
                    )) {
                        nearbyPlayers.add(playerId);
                    }
                }
            }
        }

        int eggLevel = CobbreedingPastureLogic.resolveEffectiveEggPowerLevel(
                onlineOwners,
                nearbyPlayers,
                settings,
                uuid -> ActiveMealManager.getPowerLevel(uuid, CalcPowerType.EGG_POWER, settings)
        );
        if (eggLevel <= 0) {
            return;
        }

        long extraTicks = CobbreedingPastureLogic.computeExtraBreedingTicks(
                updateIntervalTicks,
                settings.eggBasketRateMultiplier(eggLevel)
        );
        if (extraTicks <= 0L) {
            return;
        }

        advancePastureBreedingTimer(pos, blockEntity, extraTicks);
    }

    private static void advancePastureBreedingTimer(BlockPos pos, PokemonPastureBlockEntity blockEntity, long extraTicks) {
        try {
            Object registryObj = pastureRegistryField.get(null);
            if (!(registryObj instanceof Map<?, ?> registry)) {
                return;
            }
            Object data = pastureUsesIntCountdown
                    ? registry.get(Integer.valueOf(blockEntity.hashCode()))
                    : registry.get(pos);
            if (data == null) {
                data = pastureUsesIntCountdown
                        ? registry.get(pos)
                        : registry.get(Integer.valueOf(blockEntity.hashCode()));
            }
            if (data == null) {
                return;
            }
            Object timeObj = pastureGetTimeMethod.invoke(data);
            if (pastureUsesIntCountdown) {
                if (!(timeObj instanceof Integer currentTime) || currentTime <= 1) {
                    return;
                }
                Object eggsObj = pastureGetEggsMethod.invoke(data);
                if (!hasEmptyEggSlot(eggsObj)) {
                    return;
                }
                int nextTime = CobbreedingPastureLogic.reduceCountdown(currentTime, extraTicks);
                if (nextTime != currentTime) {
                    pastureSetTimeMethod.invoke(data, nextTime);
                }
            } else {
                if (!(timeObj instanceof Long currentTime) || currentTime == CobbreedingPastureLogic.COBBREEDING_UNINITIALIZED_TIME) {
                    return;
                }
                // Only advance while the pasture still has an empty egg slot
                Object eggsObj = pastureGetEggsMethod.invoke(data);
                if (!hasEmptyEggSlot(eggsObj)) {
                    return;
                }
                long nextTime = CobbreedingPastureLogic.advanceStartTime(currentTime, extraTicks);
                if (nextTime != currentTime) {
                    pastureSetTimeMethod.invoke(data, nextTime);
                }
            }
        } catch (Throwable t) {
            Wtmi.LOGGER.debug("[WTMI] Cobbreeding pasture timer acceleration skipped: {}", t.getMessage());
        }
    }

    private static boolean hasEmptyEggSlot(Object eggsObj) {
        if (!(eggsObj instanceof List<?> list) || list.isEmpty()) {
            return false;
        }
        for (Object element : list) {
            if (element instanceof ItemStack stack && stack.isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private static boolean ensurePastureBridge() {
        if (pastureBridgeResolved) {
            return pastureBridgeAvailable;
        }
        pastureBridgeResolved = true;
        try {
            Class<?> dataClass = Class.forName(PASTURE_DATA_CLASS);
            Field registryField = dataClass.getField("registry");
            Method getTime = dataClass.getMethod("getTime");
            Method setTime;
            Method getEggs;
            boolean usesIntCountdown;
            if (getTime.getReturnType() == int.class) {
                // Cobbreeding 1.7.x (MC 1.20.1): int countdown, setTime(int), getEgg()
                setTime = dataClass.getMethod("setTime", int.class);
                getEggs = dataClass.getMethod("getEgg");
                usesIntCountdown = true;
            } else {
                // Cobbreeding 2.x fallback: long startTime, setTime(long), getEggs()
                setTime = dataClass.getMethod("setTime", long.class);
                getEggs = dataClass.getMethod("getEggs");
                usesIntCountdown = false;
            }

            pastureRegistryField = registryField;
            pastureGetTimeMethod = getTime;
            pastureSetTimeMethod = setTime;
            pastureGetEggsMethod = getEggs;
            pastureUsesIntCountdown = usesIntCountdown;
            pastureBridgeAvailable = true;
        } catch (Throwable t) {
            pastureBridgeAvailable = false;
            Wtmi.LOGGER.warn(
                    "[WTMI] Cobbreeding PastureBreedingData bridge unavailable (pasture egg-rate boost disabled; hatch speed still active): {}",
                    t.getMessage()
            );
        }
        return pastureBridgeAvailable;
    }

    private static void accelerateInventory(ServerPlayerEntity player, int extraDecrement) {
        try {
            for (ItemStack stack : player.getInventory().main) {
                accelerateStack(stack, extraDecrement);
            }
            for (ItemStack stack : player.getInventory().offHand) {
                accelerateStack(stack, extraDecrement);
            }
        } catch (Throwable t) {
            Wtmi.LOGGER.debug("[WTMI] Cobbreeding egg timer acceleration skipped: {}", t.getMessage());
        }
    }

    private static void accelerateStack(ItemStack stack, int extraDecrement) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        if (!POKEMON_EGG_ID.equals(Registries.ITEM.getId(stack.getItem()))) {
            return;
        }
        NbtCompound nbt = stack.getNbt();
        if (nbt != null && nbt.contains(TIMER_NBT_KEY, NbtElement.INT_TYPE)) {
            int currentTimer = nbt.getInt(TIMER_NBT_KEY);
            if (currentTimer > 20) {
                int updated = Math.max(1, currentTimer - extraDecrement);
                nbt.putInt(TIMER_NBT_KEY, updated);
            }
        }
    }
}
