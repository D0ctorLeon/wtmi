package de.zeroskill.wtmi.cobblemon.spawning;

import com.cobblemon.mod.common.api.spawning.context.SpawningContext;

import java.lang.ref.WeakReference;
import java.util.UUID;

/**
 * Thread-local wild-spawn guard set in {@link WtmiSpawningInfluence#affectAction} right before
 * Cobblemon executes {@code PokemonSpawnAction.createEntity()} / {@code PokemonProperties.roll(...)},
 * and cleared in {@code ShinyPowerEventHandler} and {@link WtmiSpawningInfluence#affectSpawn}
 * (and defensively at end of server tick).
 * <p>
 * This ensures Sparkling Power applies ONLY to wild {@code PlayerSpawner} spawns and never to
 * starters, gifts, eggs, fossils, or commands that also pass a non-null {@code ServerPlayerEntity}.
 */
public final class WildSpawnContext {
    private static final ThreadLocal<UUID> WILD_SPAWN_PLAYER = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> EXPLICIT_SHINY_WAS_NULL = new ThreadLocal<>();
    private static final ThreadLocal<WeakReference<SpawningContext>> SPAWNING_CONTEXT = new ThreadLocal<>();

    private WildSpawnContext() {
    }

    public static void setWildSpawnPlayer(UUID playerId) {
        if (playerId == null) {
            WILD_SPAWN_PLAYER.remove();
        } else {
            WILD_SPAWN_PLAYER.set(playerId);
        }
    }

    public static boolean isWildSpawnFor(UUID playerId) {
        if (playerId == null) {
            return false;
        }
        return playerId.equals(WILD_SPAWN_PLAYER.get());
    }

    public static void setExplicitShinyWasNull(boolean wasNull) {
        EXPLICIT_SHINY_WAS_NULL.set(wasNull);
    }

    public static boolean wasExplicitShinyNull() {
        return Boolean.TRUE.equals(EXPLICIT_SHINY_WAS_NULL.get());
    }

    public static void setSpawningContext(SpawningContext ctx) {
        if (ctx == null) {
            SPAWNING_CONTEXT.remove();
        } else {
            SPAWNING_CONTEXT.set(new WeakReference<>(ctx));
        }
    }

    public static SpawningContext getSpawningContext() {
        WeakReference<SpawningContext> ref = SPAWNING_CONTEXT.get();
        return ref != null ? ref.get() : null;
    }

    public static void clear() {
        WILD_SPAWN_PLAYER.remove();
        EXPLICIT_SHINY_WAS_NULL.remove();
        SPAWNING_CONTEXT.remove();
    }
}
