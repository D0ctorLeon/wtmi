package de.zeroskill.wtmi.meal;

import com.cobblemon.mod.common.api.types.ElementalType;
import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.calculator.CalcElementType;
import de.zeroskill.wtmi.calculator.CalcPowerType;
import de.zeroskill.wtmi.calculator.CalculatedPower;
import de.zeroskill.wtmi.cobblemon.spawning.WildSpawnContext;
import de.zeroskill.wtmi.cobblemon.spawning.WtmiSpawning;
import de.zeroskill.wtmi.compat.CobbreedingCompat;
import de.zeroskill.wtmi.data.PowerSettings;
import de.zeroskill.wtmi.data.WtmiDataManager;
import de.zeroskill.wtmi.statuseffect.SandwichPowerEffect;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-authoritative manager for active player Meal Powers.
 * <ul>
 *   <li>Stores ONLY {@link UUID} keys — never holds {@link ServerPlayerEntity} references.</li>
 *   <li>Ticks in O(active meals) on {@link TickEvent#SERVER_POST} — zero world/spawn scans.</li>
 *   <li>By default ({@code persistAcrossRestart = false}), active meals live strictly in server memory
 *       and stale {@link SandwichPowerEffect} NBT from previous sessions is stripped on player join.</li>
 *   <li>Mirrors active powers to vanilla {@link SandwichPowerEffect} status effects for HUD display,
 *       and re-syncs across dimension changes and death/respawn (when {@code persistAcrossDeath = true}).</li>
 * </ul>
 */
public final class ActiveMealManager {
    private static final ConcurrentHashMap<UUID, ActiveMeal> ACTIVE_MEALS = new ConcurrentHashMap<>();
    private static final ThreadLocal<Integer> SYNCING_HUD = ThreadLocal.withInitial(() -> 0);
    private static volatile boolean registered = false;
    private static int tickCounter = 0;

    private ActiveMealManager() {
    }

    public static boolean isSyncingHud() {
        return SYNCING_HUD.get() > 0;
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        TickEvent.SERVER_POST.register(ActiveMealManager::onServerTick);
        LifecycleEvent.SERVER_STOPPING.register(server -> {
            clearAll();
            tickCounter = 0;
        });
    }

    // ---- Pure UUID-based API (directly unit-testable without MinecraftServer) ----

    public static void applyMeal(UUID playerId, List<CalculatedPower> powers, int durationTicks, boolean replaceExisting) {
        if (playerId == null || powers == null || powers.isEmpty() || durationTicks <= 0) {
            return;
        }
        if (replaceExisting || !ACTIVE_MEALS.containsKey(playerId)) {
            ACTIVE_MEALS.put(playerId, new ActiveMeal(powers, durationTicks));
            return;
        }
        // Non-replace mode: append up to MAX_POWERS without duplicating identical power types
        ActiveMeal current = ACTIVE_MEALS.get(playerId);
        if (current == null || current.isExpired()) {
            ACTIVE_MEALS.put(playerId, new ActiveMeal(powers, durationTicks));
            return;
        }
        List<CalculatedPower> merged = new ArrayList<>(current.powers());
        for (CalculatedPower next : powers) {
            if (merged.size() >= ActiveMeal.MAX_POWERS) {
                break;
            }
            boolean exists = false;
            for (int i = 0; i < merged.size(); i++) {
                CalculatedPower existing = merged.get(i);
                if (existing.powerType() == next.powerType() && existing.elementType() == next.elementType()) {
                    merged.set(i, next.level() >= existing.level() ? next : existing);
                    exists = true;
                    break;
                }
            }
            if (!exists) {
                merged.add(next);
            }
        }
        ACTIVE_MEALS.put(playerId, new ActiveMeal(merged, Math.max(current.remainingTicks(), durationTicks)));
    }

    public static void addOrUpdateExternalPower(UUID playerId, CalculatedPower power, int durationTicks) {
        if (playerId == null || power == null || durationTicks <= 0) {
            return;
        }
        ActiveMeal current = ACTIVE_MEALS.get(playerId);
        if (current == null || current.isExpired()) {
            ACTIVE_MEALS.put(playerId, new ActiveMeal(List.of(power), durationTicks));
            return;
        }
        List<CalculatedPower> merged = new ArrayList<>(current.powers());
        boolean replaced = false;
        for (int i = 0; i < merged.size(); i++) {
            CalculatedPower existing = merged.get(i);
            if (existing.powerType() == power.powerType() && Objects.equals(existing.elementType(), power.elementType())) {
                merged.set(i, power);
                replaced = true;
                break;
            }
        }
        if (!replaced) {
            if (merged.size() >= ActiveMeal.MAX_POWERS) {
                merged.remove(0);
            }
            merged.add(power);
        }
        ACTIVE_MEALS.put(playerId, new ActiveMeal(merged, Math.max(current.remainingTicks(), durationTicks)));
    }

    public static void removePower(UUID playerId, CalcPowerType powerType, CalcElementType elementType) {
        if (playerId == null || powerType == null) {
            return;
        }
        ActiveMeal current = ACTIVE_MEALS.get(playerId);
        if (current == null || current.isExpired()) {
            ACTIVE_MEALS.remove(playerId);
            return;
        }
        CalcElementType normalizedElement = powerType.isTypeless() ? null : elementType;
        List<CalculatedPower> remaining = new ArrayList<>(current.powers().size());
        for (CalculatedPower existing : current.powers()) {
            if (existing.powerType() == powerType && Objects.equals(existing.elementType(), normalizedElement)) {
                continue;
            }
            remaining.add(existing);
        }
        if (remaining.isEmpty()) {
            ACTIVE_MEALS.remove(playerId);
        } else if (remaining.size() != current.powers().size()) {
            ACTIVE_MEALS.put(playerId, new ActiveMeal(remaining, current.remainingTicks()));
        }
    }

    public static void clearMeal(UUID playerId) {
        if (playerId != null) {
            ACTIVE_MEALS.remove(playerId);
        }
    }

    public static void clearAll() {
        ACTIVE_MEALS.clear();
    }

    public static Optional<ActiveMeal> getActiveMeal(UUID playerId) {
        if (playerId == null) {
            return Optional.empty();
        }
        ActiveMeal meal = ACTIVE_MEALS.get(playerId);
        if (meal == null || meal.isExpired()) {
            return Optional.empty();
        }
        return Optional.of(meal);
    }

    public static Set<UUID> getActivePlayerIds() {
        return Collections.unmodifiableSet(ACTIVE_MEALS.keySet());
    }

    public static int getActiveCount() {
        return ACTIVE_MEALS.size();
    }

    public static int getPowerLevel(UUID playerId, CalcPowerType powerType, PowerSettings settings) {
        ActiveMeal meal = playerId != null ? ACTIVE_MEALS.get(playerId) : null;
        return meal != null ? meal.getPowerLevel(powerType, settings) : 0;
    }

    public static int getPowerLevel(
            UUID playerId,
            CalcPowerType powerType,
            CalcElementType primaryType,
            CalcElementType secondaryType,
            PowerSettings settings
    ) {
        ActiveMeal meal = playerId != null ? ACTIVE_MEALS.get(playerId) : null;
        return meal != null ? meal.getPowerLevel(powerType, primaryType, secondaryType, settings) : 0;
    }

    public static int getPowerLevel(
            UUID playerId,
            CalcPowerType powerType,
            ElementalType primaryType,
            ElementalType secondaryType,
            PowerSettings settings
    ) {
        return getPowerLevel(
                playerId,
                powerType,
                ElementTypeBridge.fromCobblemon(primaryType),
                ElementTypeBridge.fromCobblemon(secondaryType),
                settings
        );
    }

    /**
     * Ticks all active meals by 1 server tick and removes expired meals.
     *
     * @return UUIDs of players whose meals expired on this tick.
     */
    public static List<UUID> tickAll() {
        if (ACTIVE_MEALS.isEmpty()) {
            return Collections.emptyList();
        }
        List<UUID> expired = null;
        Iterator<Map.Entry<UUID, ActiveMeal>> it = ACTIVE_MEALS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, ActiveMeal> entry = it.next();
            if (entry.getValue().tick()) {
                it.remove();
                if (expired == null) {
                    expired = new ArrayList<>(2);
                }
                expired.add(entry.getKey());
            }
        }
        return expired != null ? expired : Collections.emptyList();
    }

    // ---- ServerPlayerEntity integration & HUD mirroring ----

    public static void applyMeal(ServerPlayerEntity player, List<CalculatedPower> powers) {
        PowerSettings settings = WtmiDataManager.getEffectivePowerSettings();
        applyMeal(player, powers, settings.defaultDurationTicks());
    }

    public static void applyMeal(ServerPlayerEntity player, List<CalculatedPower> powers, int durationTicks) {
        if (player == null || powers == null || powers.isEmpty() || durationTicks <= 0) {
            return;
        }
        PowerSettings settings = WtmiDataManager.getEffectivePowerSettings();
        applyMeal(player.getUuid(), powers, durationTicks, settings.replaceActiveMealOnEat());
        syncHudEffects(player);
        try {
            WtmiSpawning.attachToPlayer(player);
        } catch (Throwable t) {
            Wtmi.LOGGER.debug("[WTMI] Could not attach spawning hooks on applyMeal: {}", t.getMessage());
        }
    }

    public static void onExternalEffectApplied(ServerPlayerEntity player, SandwichPowerEffect effect, int amplifier) {
        if (player == null || effect == null || isSyncingHud()) {
            return;
        }
        PowerSettings settings = WtmiDataManager.getEffectivePowerSettings();
        RegistryEntry<StatusEffect> entry = Registries.STATUS_EFFECT.getEntry(effect);
        StatusEffectInstance instance = player.getStatusEffect(entry);
        int durationTicks;
        if (instance != null && instance.isInfinite()) {
            durationTicks = Integer.MAX_VALUE;
        } else if (instance != null && instance.getDuration() > 0) {
            durationTicks = instance.getDuration();
        } else {
            durationTicks = settings.defaultDurationTicks();
        }
        CalcPowerType powerType = ElementTypeBridge.fromLegacy(effect.getPowerType());
        if (powerType == null) {
            return;
        }
        CalcElementType elementType = powerType.isTypeless() ? null : ElementTypeBridge.fromLegacy(effect.getElementType());
        int level = Math.max(1, Math.min(3, amplifier + 1));
        addOrUpdateExternalPower(player.getUuid(), new CalculatedPower(powerType, elementType, level), durationTicks);
        syncHudEffects(player);
        try {
            WtmiSpawning.attachToPlayer(player);
        } catch (Throwable t) {
            Wtmi.LOGGER.debug("[WTMI] Could not attach spawning hooks on external effect apply: {}", t.getMessage());
        }
    }

    public static void clearMeal(ServerPlayerEntity player) {
        if (player == null) {
            return;
        }
        clearMeal(player.getUuid());
        clearHudEffects(player);
    }

    public static void onServerTick(MinecraftServer server) {
        // Defensive cleanup for ThreadLocal wild-spawn context at end of server tick
        WildSpawnContext.clear();

        List<UUID> expired = tickAll();
        if (!expired.isEmpty()) {
            for (UUID playerId : expired) {
                ServerPlayerEntity player = server.getPlayerManager().getPlayer(playerId);
                if (player != null) {
                    clearHudEffects(player);
                }
            }
        }

        tickCounter++;
        if (tickCounter >= 20) {
            tickCounter = 0;
            if (!ACTIVE_MEALS.isEmpty()) {
                for (UUID playerId : new ArrayList<>(ACTIVE_MEALS.keySet())) {
                    ServerPlayerEntity player = server.getPlayerManager().getPlayer(playerId);
                    if (player == null) {
                        continue;
                    }
                    // On MC 1.21.1 StatusEffect.onRemoved does not exist, so detect /effect clear or Milk
                    // when the player is online, alive, and not being removed/respawned.
                    if (player.isAlive() && !player.isRemoved() && !isSyncingHud()) {
                        reconcileRemovedHudEffects(player);
                    }
                    if (ACTIVE_MEALS.containsKey(playerId)) {
                        try {
                            WtmiSpawning.attachToPlayer(player);
                        } catch (Throwable t) {
                            Wtmi.LOGGER.debug("[WTMI] Could not attach spawning hooks on tick: {}", t.getMessage());
                        }
                    }
                }
                if (!ACTIVE_MEALS.isEmpty()) {
                    CobbreedingCompat.tickEggPower(server);
                }
            }
        }
    }

    private static void reconcileRemovedHudEffects(ServerPlayerEntity player) {
        UUID playerId = player.getUuid();
        ActiveMeal meal = ACTIVE_MEALS.get(playerId);
        if (meal == null || meal.isExpired()) {
            return;
        }
        PowerSettings settings = WtmiDataManager.getEffectivePowerSettings();
        for (CalculatedPower power : meal.powers()) {
            if (!settings.isPowerEnabled(power.powerType())) {
                continue;
            }
            Optional<RegistryEntry.Reference<StatusEffect>> entryOpt = getEffectEntry(power);
            if (entryOpt.isPresent() && !player.hasStatusEffect(entryOpt.get())) {
                removePower(playerId, power.powerType(), power.elementType());
            }
        }
    }

    public static void onPlayerJoin(ServerPlayerEntity player) {
        if (player == null) {
            return;
        }
        PowerSettings settings = WtmiDataManager.getEffectivePowerSettings();
        ActiveMeal existing = ACTIVE_MEALS.get(player.getUuid());
        if (existing != null && !existing.isExpired()) {
            syncHudEffects(player);
            return;
        }
        if (!settings.persistAcrossRestart()) {
            // Strip any stale vanilla SandwichPowerEffect NBT loaded from a previous server session
            clearHudEffects(player);
        } else {
            // Reconstruct in-memory ActiveMeal from persisted status effects if enabled by server config
            reconstructMealFromHudEffects(player);
        }
    }

    public static void onPlayerClone(ServerPlayerEntity oldPlayer, ServerPlayerEntity newPlayer, boolean alive) {
        if (newPlayer == null) {
            return;
        }
        if (!alive) {
            PowerSettings settings = WtmiDataManager.getEffectivePowerSettings();
            if (!settings.persistAcrossDeath()) {
                clearMeal(newPlayer);
                return;
            }
        }
        if (ACTIVE_MEALS.containsKey(newPlayer.getUuid())) {
            syncHudEffects(newPlayer);
        }
    }

    public static void onPlayerRespawn(ServerPlayerEntity player) {
        if (player != null && ACTIVE_MEALS.containsKey(player.getUuid())) {
            syncHudEffects(player);
        }
    }

    public static void onPlayerChangeDimension(ServerPlayerEntity player) {
        if (player != null && ACTIVE_MEALS.containsKey(player.getUuid())) {
            syncHudEffects(player);
        }
    }

    public static void syncHudEffects(ServerPlayerEntity player) {
        if (player == null) {
            return;
        }
        int depth = SYNCING_HUD.get();
        SYNCING_HUD.set(depth + 1);
        try {
            clearHudEffects(player);
            ActiveMeal meal = ACTIVE_MEALS.get(player.getUuid());
            if (meal == null || meal.isExpired()) {
                return;
            }
            PowerSettings settings = WtmiDataManager.getEffectivePowerSettings();
            int hudDuration = meal.remainingTicks() == Integer.MAX_VALUE
                    ? StatusEffectInstance.INFINITE
                    : Math.max(1, meal.remainingTicks());
            for (CalculatedPower power : meal.powers()) {
                if (!settings.isPowerEnabled(power.powerType())) {
                    continue;
                }
                Optional<RegistryEntry.Reference<StatusEffect>> entryOpt = getEffectEntry(power);
                if (entryOpt.isPresent()) {
                    StatusEffectInstance instance = new StatusEffectInstance(
                            entryOpt.get(),
                            hudDuration,
                            Math.max(0, power.level() - 1),
                            false,
                            false,
                            true
                    );
                    player.addStatusEffect(instance);
                }
            }
        } finally {
            if (depth <= 0) {
                SYNCING_HUD.remove();
            } else {
                SYNCING_HUD.set(depth);
            }
        }
    }

    public static void clearHudEffects(ServerPlayerEntity player) {
        if (player == null) {
            return;
        }
        int depth = SYNCING_HUD.get();
        SYNCING_HUD.set(depth + 1);
        try {
            List<RegistryEntry<StatusEffect>> toRemove = new ArrayList<>();
            for (StatusEffectInstance inst : player.getStatusEffects()) {
                if (inst.getEffectType().value() instanceof SandwichPowerEffect) {
                    toRemove.add(inst.getEffectType());
                }
            }
            for (RegistryEntry<StatusEffect> entry : toRemove) {
                player.removeStatusEffect(entry);
            }
        } finally {
            if (depth <= 0) {
                SYNCING_HUD.remove();
            } else {
                SYNCING_HUD.set(depth);
            }
        }
    }

    private static Optional<RegistryEntry.Reference<StatusEffect>> getEffectEntry(CalculatedPower power) {
        String elementSuffix = power.elementType() != null ? power.elementType().id() : "normal";
        Identifier effectId = Identifier.of(Wtmi.MOD_ID, power.powerType().id() + "_" + elementSuffix);
        return Registries.STATUS_EFFECT.getEntry(effectId);
    }

    private static void reconstructMealFromHudEffects(ServerPlayerEntity player) {
        List<CalculatedPower> restored = new ArrayList<>(ActiveMeal.MAX_POWERS);
        int maxDuration = 0;
        for (StatusEffectInstance inst : player.getStatusEffects()) {
            if (inst.getEffectType().value() instanceof SandwichPowerEffect spe) {
                if (restored.size() >= ActiveMeal.MAX_POWERS) {
                    break;
                }
                CalcPowerType pt = ElementTypeBridge.fromLegacy(spe.getPowerType());
                CalcElementType et = pt.isTypeless() ? null : ElementTypeBridge.fromLegacy(spe.getElementType());
                int level = Math.max(1, Math.min(3, inst.getAmplifier() + 1));
                restored.add(new CalculatedPower(pt, et, level));
                int dur = inst.isInfinite() ? Integer.MAX_VALUE : inst.getDuration();
                if (dur > maxDuration) {
                    maxDuration = dur;
                }
            }
        }
        if (!restored.isEmpty() && maxDuration > 0) {
            ACTIVE_MEALS.put(player.getUuid(), new ActiveMeal(restored, maxDuration));
        }
    }
}
