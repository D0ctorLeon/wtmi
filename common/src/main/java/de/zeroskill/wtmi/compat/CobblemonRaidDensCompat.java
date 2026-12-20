package de.zeroskill.wtmi.compat;

import com.cobblemon.mod.common.api.Priority;
import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.calculator.CalcElementType;
import de.zeroskill.wtmi.calculator.CalcPowerType;
import de.zeroskill.wtmi.data.PowerSettings;
import de.zeroskill.wtmi.data.WtmiDataManager;
import de.zeroskill.wtmi.meal.ActiveMealManager;
import kotlin.Unit;
import kotlin.jvm.functions.Function1;
import net.minecraft.component.ComponentType;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Optional, zero-compile-dependency Raid Power integration for Cobblemon Raid Dens ({@code cobblemonraiddens}).
 * <p>
 * Reflectively hooks {@code com.necro.raid.dens.common.events.RaidEvents.OPEN_POUCH} ({@code OpenPouchEvent})
 * and appends {@code +1/+2/+3} extra reward stacks (from {@link PowerSettings#raidExtraRewards(int)})
 * when the pouch's {@code RaidType} matches the player's active {@link CalcPowerType#RAID_POWER}.
 */
public final class CobblemonRaidDensCompat {
    private static final String RAID_EVENTS_CLASS = "com.necro.raid.dens.common.events.RaidEvents";
    private static final String MOD_COMPONENTS_CLASS = "com.necro.raid.dens.common.components.ModComponents";

    private record OpenPouchHandles(
            Method getPlayer,
            Method getPouch,
            Method getRewards,
            Method addReward
    ) {}

    private static volatile OpenPouchHandles cachedHandles;
    private static volatile ComponentType<?> cachedTypeComponent;
    private static volatile boolean typeComponentLookedUp = false;

    private CobblemonRaidDensCompat() {
    }

    static boolean tryRegister() {
        try {
            Class<?> raidEventsClass = Class.forName(RAID_EVENTS_CLASS);
            Field openPouchField = raidEventsClass.getField("OPEN_POUCH");
            Object openPouchObservable = openPouchField.get(null);
            if (openPouchObservable == null) {
                return false;
            }

            Function1<Object, Unit> listener = event -> {
                handleOpenPouch(event);
                return Unit.INSTANCE;
            };

            // Cobblemon observables expose subscribe(Priority, Function1)
            Method subscribeWithPriority = findSubscribeMethod(openPouchObservable.getClass(), Priority.class, Function1.class);
            if (subscribeWithPriority != null) {
                subscribeWithPriority.invoke(openPouchObservable, Priority.NORMAL, listener);
                return true;
            }

            Method subscribeSimple = findSubscribeMethod(openPouchObservable.getClass(), Function1.class);
            if (subscribeSimple != null) {
                subscribeSimple.invoke(openPouchObservable, listener);
                return true;
            }
            return false;
        } catch (Throwable t) {
            Wtmi.LOGGER.debug("[WTMI] Cobblemon Raid Dens hook skipped: {}", t.getMessage());
            return false;
        }
    }

    private static Method findSubscribeMethod(Class<?> clazz, Class<?>... params) {
        try {
            return clazz.getMethod("subscribe", params);
        } catch (NoSuchMethodException ignored) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private static void handleOpenPouch(Object event) {
        if (event == null) {
            return;
        }
        try {
            OpenPouchHandles handles = cachedHandles;
            if (handles == null) {
                Class<?> eventClass = event.getClass();
                Method getPlayer = eventClass.getMethod("getPlayer");
                Method getPouch = eventClass.getMethod("getPouch");
                Method getRewards = eventClass.getMethod("getRewards");
                Method addReward = eventClass.getMethod("addReward", ItemStack.class);
                handles = new OpenPouchHandles(getPlayer, getPouch, getRewards, addReward);
                cachedHandles = handles;
            }

            Object playerObj = handles.getPlayer().invoke(event);
            if (!(playerObj instanceof ServerPlayerEntity player)) {
                return;
            }

            Object pouchObj = handles.getPouch().invoke(event);
            if (!(pouchObj instanceof ItemStack pouch) || pouch.isEmpty()) {
                return;
            }

            CalcElementType raidType = resolvePouchRaidType(pouch);
            if (raidType == null) {
                return;
            }

            PowerSettings settings = WtmiDataManager.getEffectivePowerSettings();
            int level = ActiveMealManager.getPowerLevel(
                    player.getUuid(),
                    CalcPowerType.RAID_POWER,
                    raidType,
                    null,
                    settings
            );
            if (level <= 0) {
                return;
            }

            int extraRewards = settings.raidExtraRewards(level);
            if (extraRewards <= 0) {
                return;
            }

            Object rewardsObj = handles.getRewards().invoke(event);
            if (!(rewardsObj instanceof List<?> rawRewards) || rawRewards.isEmpty()) {
                return;
            }

            List<ItemStack> rewards = (List<ItemStack>) rawRewards;
            int poolSize = rewards.size();
            ThreadLocalRandom rng = ThreadLocalRandom.current();
            for (int i = 0; i < extraRewards; i++) {
                ItemStack template = rewards.get(rng.nextInt(poolSize));
                if (template != null && !template.isEmpty()) {
                    handles.addReward().invoke(event, template.copyWithCount(1));
                }
            }
        } catch (Throwable t) {
            Wtmi.LOGGER.debug("[WTMI] Error in optional Raid Dens OpenPouchEvent handler: {}", t.getMessage());
        }
    }

    private static CalcElementType resolvePouchRaidType(ItemStack pouch) {
        ComponentType<?> typeComp = resolveTypeComponent();
        if (typeComp == null) {
            return null;
        }
        Object value = pouch.get(typeComp);
        if (value == null) {
            return null;
        }
        String rawName = value instanceof Enum<?> e ? e.name() : value.toString();
        if (rawName == null || rawName.isBlank()) {
            return null;
        }
        String normalized = rawName.trim().toLowerCase(Locale.ROOT);
        if ("none".equals(normalized) || "stellar".equals(normalized)) {
            return null;
        }
        try {
            return CalcElementType.fromId(normalized);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static ComponentType<?> resolveTypeComponent() {
        if (typeComponentLookedUp) {
            return cachedTypeComponent;
        }
        typeComponentLookedUp = true;

        // 1. Try public ModComponents.TYPE_COMPONENT field first (may be ComponentType or RegistryEntry/Holder)
        try {
            Class<?> modComponents = Class.forName(MOD_COMPONENTS_CLASS);
            Field field = modComponents.getField("TYPE_COMPONENT");
            Object obj = field.get(null);
            if (obj instanceof ComponentType<?> ct) {
                cachedTypeComponent = ct;
                return cachedTypeComponent;
            }
            if (obj instanceof RegistryEntry<?> re && re.value() instanceof ComponentType<?> ct) {
                cachedTypeComponent = ct;
                return cachedTypeComponent;
            }
        } catch (Throwable ignored) {
        }

        // 2. Fallback: look up standard component IDs in Registries.DATA_COMPONENT_TYPE
        String[] candidates = {"raid_type", "type"};
        for (String path : candidates) {
            Optional<ComponentType<?>> opt = Registries.DATA_COMPONENT_TYPE.getOrEmpty(
                    Identifier.of(WtmiOptionalCompat.MOD_RAID_DENS, path)
            );
            if (opt.isPresent()) {
                cachedTypeComponent = opt.get();
                return cachedTypeComponent;
            }
        }
        return null;
    }
}
