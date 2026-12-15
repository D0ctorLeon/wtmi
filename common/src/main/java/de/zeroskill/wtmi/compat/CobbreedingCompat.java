package de.zeroskill.wtmi.compat;

import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.calculator.CalcPowerType;
import de.zeroskill.wtmi.data.PowerSettings;
import de.zeroskill.wtmi.data.WtmiDataManager;
import de.zeroskill.wtmi.meal.ActiveMealManager;
import net.minecraft.component.ComponentType;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

import java.util.Optional;
import java.util.UUID;

/**
 * Optional, zero-compile-dependency Egg Power hatch-speed integration for Cobbreeding ({@code cobbreeding}).
 * <p>
 * Looks up {@code cobbreeding:timer} ({@code ComponentType<Integer>}) from Minecraft's public
 * {@link Registries#DATA_COMPONENT_TYPE} without copying or depending on any Cobbreeding code.
 * Every 20 server ticks, iterates ONLY players with an active meal in {@link ActiveMealManager}
 * (zero world scans) and reduces egg timers in their inventory proportionally to
 * {@link PowerSettings#eggHatchSpeedMultiplier(int)}, clamping to {@code >= 1} so Cobbreeding's own
 * {@code PokemonEgg.inventoryTick} performs the actual hatch and fires Cobblemon's {@code HatchEggEvent}.
 */
public final class CobbreedingCompat {
    private static final Identifier TIMER_COMPONENT_ID = Identifier.of(WtmiOptionalCompat.MOD_COBBREEDING, "timer");

    private static volatile boolean enabled = false;
    private static volatile boolean resolved = false;
    private static volatile ComponentType<Integer> timerComponent;

    private CobbreedingCompat() {
    }

    static boolean tryInit() {
        enabled = true;
        resolved = false;
        timerComponent = null;
        return true;
    }

    /**
     * Called once every 20 server ticks from {@link ActiveMealManager#onServerTick(MinecraftServer)}.
     */
    public static void tickEggPower(MinecraftServer server) {
        if (!enabled || server == null) {
            return;
        }
        ComponentType<Integer> comp = getTimerComponent();
        if (comp == null) {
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

            accelerateInventory(player, comp, extraDecrement);
        }
    }

    private static void accelerateInventory(ServerPlayerEntity player, ComponentType<Integer> comp, int extraDecrement) {
        try {
            for (ItemStack stack : player.getInventory().main) {
                accelerateStack(stack, comp, extraDecrement);
            }
            for (ItemStack stack : player.getInventory().offHand) {
                accelerateStack(stack, comp, extraDecrement);
            }
        } catch (Throwable t) {
            Wtmi.LOGGER.debug("[WTMI] Cobbreeding egg timer acceleration skipped: {}", t.getMessage());
        }
    }

    private static void accelerateStack(ItemStack stack, ComponentType<Integer> comp, int extraDecrement) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        Integer currentTimer = stack.get(comp);
        if (currentTimer != null && currentTimer > 20) {
            int updated = Math.max(1, currentTimer - extraDecrement);
            stack.set(comp, updated);
        }
    }

    @SuppressWarnings("unchecked")
    private static ComponentType<Integer> getTimerComponent() {
        if (resolved) {
            return timerComponent;
        }
        resolved = true;
        Optional<ComponentType<?>> opt = Registries.DATA_COMPONENT_TYPE.getOrEmpty(TIMER_COMPONENT_ID);
        if (opt.isPresent()) {
            timerComponent = (ComponentType<Integer>) opt.get();
        } else {
            timerComponent = null;
        }
        return timerComponent;
    }
}
