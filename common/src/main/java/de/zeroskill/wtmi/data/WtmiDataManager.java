package de.zeroskill.wtmi.data;

import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.calculator.SandwichCatalog;
import de.zeroskill.wtmi.net.SyncWtmiDataPacket;
import de.zeroskill.wtmi.tradeoffers.TradeOfferUtil;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.networking.NetworkManager;
import dev.architectury.platform.Platform;
import dev.architectury.registry.ReloadListenerRegistry;
import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourceManager;
import net.minecraft.resource.ResourceType;
import net.minecraft.resource.SynchronousResourceReloader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

/**
 * Atomic, fail-closed datapack manager for WTMI.
 * Loads ingredients, condiments, 151+ fixed recipes, power settings, and villager trades
 * from Minecraft's {@link ResourceManager} on server start and {@code /reload},
 * layers {@link WtmiRuntimeOverrides}, refreshes villager trades without duplication,
 * and syncs the active snapshot to connected clients.
 */
public final class WtmiDataManager {
    private static final Identifier RELOAD_LISTENER_ID = Identifier.of(Wtmi.MOD_ID, "datapack_loader");

    private static final AtomicReference<WtmiDataSnapshot> SERVER_SNAPSHOT = new AtomicReference<>();
    private static final AtomicReference<WtmiDataSnapshot> CLIENT_SYNCED_SNAPSHOT = new AtomicReference<>();
    private static final WtmiRuntimeOverrides RUNTIME_OVERRIDES = new WtmiRuntimeOverrides();

    private static volatile MinecraftServer activeServer;
    private static volatile boolean registered = false;

    private WtmiDataManager() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        loadRuntimeOverridesSafe();
        ensureDefaultSnapshotLoaded();

        ReloadListenerRegistry.register(
                ResourceType.SERVER_DATA,
                (SynchronousResourceReloader) WtmiDataManager::reloadFromResourceManager,
                RELOAD_LISTENER_ID
        );

        LifecycleEvent.SERVER_STARTING.register(server -> activeServer = server);
        LifecycleEvent.SERVER_STOPPING.register(server -> {
            activeServer = null;
            CLIENT_SYNCED_SNAPSHOT.set(null);
        });

        PlayerEvent.PLAYER_JOIN.register(WtmiDataManager::syncToPlayer);
    }

    public static WtmiDataSnapshot getSnapshot() {
        WtmiDataSnapshot client = CLIENT_SYNCED_SNAPSHOT.get();
        if (client != null && activeServer == null) {
            return client;
        }
        WtmiDataSnapshot server = SERVER_SNAPSHOT.get();
        if (server == null) {
            ensureDefaultSnapshotLoaded();
            server = SERVER_SNAPSHOT.get();
        }
        return server;
    }

    public static SandwichCatalog getCatalog() {
        return getSnapshot().catalog();
    }

    public static PowerSettings getEffectivePowerSettings() {
        PowerSettings base = getSnapshot().powerSettings();
        return RUNTIME_OVERRIDES.applyTo(base);
    }

    public static WtmiRuntimeOverrides getRuntimeOverrides() {
        return RUNTIME_OVERRIDES;
    }

    public static void saveRuntimeOverrides() {
        try {
            RUNTIME_OVERRIDES.save(getOverridesFile());
            syncToAllPlayers();
        } catch (IOException e) {
            Wtmi.LOGGER.error("[WTMI] Failed to save runtime overrides to {}", getOverridesFile(), e);
        }
    }

    public static void resetRuntimeOverrides() {
        RUNTIME_OVERRIDES.clear();
        saveRuntimeOverrides();
    }

    public static void applyClientSyncedSnapshot(WtmiDataSnapshot snapshot) {
        if (snapshot != null) {
            CLIENT_SYNCED_SNAPSHOT.set(snapshot);
            Wtmi.LOGGER.info("[WTMI] Applied server-synced datapack snapshot ({} ingredients, {} condiments, {} recipes).",
                    snapshot.catalog().ingredientsById().size(),
                    snapshot.catalog().condimentsById().size(),
                    snapshot.catalog().recipes().size());
        }
    }

    public static void clearClientSyncedSnapshot() {
        CLIENT_SYNCED_SNAPSHOT.set(null);
    }

    /**
     * Atomically reloads all WTMI data from Minecraft's {@link ResourceManager}.
     * Fail-closed: if validation fails, logs every path and reason and preserves the previous snapshot.
     */
    public static boolean reloadFromResourceManager(ResourceManager manager) {
        WtmiDataLoader.RawDatapackInputs raw = new WtmiDataLoader.RawDatapackInputs();
        try {
            collectFromResourceManager(manager, WtmiDataLoader.DIR_INGREDIENTS, raw.ingredients, raw);
            collectFromResourceManager(manager, WtmiDataLoader.DIR_CONDIMENTS, raw.condiments, raw);
            collectFromResourceManager(manager, WtmiDataLoader.DIR_RECIPES, raw.recipes, raw);
            collectFromResourceManager(manager, WtmiDataLoader.DIR_POWER_SETTINGS, raw.powerSettings, raw);
            collectFromResourceManager(manager, WtmiDataLoader.DIR_VILLAGER_TRADES, raw.villagerTrades, raw);
        } catch (Exception e) {
            Wtmi.LOGGER.error("[WTMI] Failed reading datapack resources; keeping previous valid snapshot.", e);
            return false;
        }

        WtmiDataLoader.LoadResult result = WtmiDataLoader.parseAndValidate(raw);
        if (!result.isSuccess()) {
            Wtmi.LOGGER.error("[WTMI] Datapack reload rejected with {} validation error(s); keeping previous valid snapshot:", result.errors().size());
            for (WtmiDataLoader.ValidationError err : result.errors()) {
                Wtmi.LOGGER.error("  - {}", err);
            }
            return false;
        }

        WtmiDataSnapshot next = result.snapshot().orElseThrow();
        SERVER_SNAPSHOT.set(next);
        de.zeroskill.wtmi.cobblemon.spawning.WtmiSpawnTypeResolver.clearCache();
        TradeOfferUtil.applySnapshot(next);
        syncToAllPlayers();

        Wtmi.LOGGER.info("[WTMI] Loaded datapack snapshot: {} fillings, {} condiments, {} recipes ({} enabled), {} trades ({} enabled){}",
                next.catalog().ingredientsById().size(),
                next.catalog().condimentsById().size(),
                next.catalog().recipes().size(),
                next.catalog().enabledRecipes().size(),
                next.tradesById().size(),
                next.enabledTrades().size(),
                next.isModifiedFromDefault() ? " [custom datapack active]" : " [SV default profile]");
        return true;
    }

    /**
     * Atomically replaces the active snapshot only if the candidate {@link WtmiDataLoader.LoadResult} succeeded.
     * Useful for programmatic reloads and unit tests.
     */
    public static boolean tryApplyResult(WtmiDataLoader.LoadResult result) {
        if (result == null || !result.isSuccess()) {
            return false;
        }
        SERVER_SNAPSHOT.set(result.snapshot().orElseThrow());
        return true;
    }

    public static void syncToPlayer(ServerPlayerEntity player) {
        if (player == null) {
            return;
        }
        try {
            WtmiDataSnapshot base = getSnapshot();
            WtmiDataSnapshot effective = new WtmiDataSnapshot(
                    base.catalog(),
                    getEffectivePowerSettings(),
                    Collections.emptyMap(),
                    base.isModifiedFromDefault() || !RUNTIME_OVERRIDES.isEmpty()
            );
            NetworkManager.sendToPlayer(player, SyncWtmiDataPacket.fromSnapshot(effective));
        } catch (Exception e) {
            Wtmi.LOGGER.warn("[WTMI] Failed to sync datapack snapshot to player {}", player.getName().getString(), e);
        }
    }

    public static void syncToAllPlayers() {
        MinecraftServer server = activeServer;
        if (server == null) {
            return;
        }
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            syncToPlayer(player);
        }
    }

    private static void collectFromResourceManager(
            ResourceManager manager,
            String directory,
            Map<String, String> target,
            WtmiDataLoader.RawDatapackInputs raw
    ) throws IOException {
        Map<Identifier, Resource> resources = manager.findResources(directory, id -> id.getPath().endsWith(".json"));
        for (Map.Entry<Identifier, Resource> entry : resources.entrySet()) {
            Identifier id = entry.getKey();
            Resource resource = entry.getValue();
            String packId = resource.getPackId();
            if (packId != null && !packId.contains(Wtmi.MOD_ID) && !packId.equals("mod_resources")) {
                raw.modifiedFromDefault = true;
            }
            if (!Wtmi.MOD_ID.equals(id.getNamespace())) {
                raw.modifiedFromDefault = true;
            }
            String relPath = id.getPath();
            String prefix = directory + "/";
            if (relPath.startsWith(prefix)) {
                relPath = relPath.substring(prefix.length());
            }
            if (relPath.endsWith(".json")) {
                relPath = relPath.substring(0, relPath.length() - ".json".length());
            }
            String canonicalId = id.getNamespace() + ":" + relPath;
            try (InputStream in = resource.getInputStream();
                 BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                target.put(canonicalId, reader.lines().collect(Collectors.joining("\n")));
            }
        }
    }

    private static void ensureDefaultSnapshotLoaded() {
        if (SERVER_SNAPSHOT.get() != null) {
            return;
        }
        // Minimal safe fallback snapshot until ResourceManager fires on server start;
        // real bundled JSONs are always loaded by ResourceManager on world/server start.
        PowerSettings defaults = PowerSettings.scarletVioletDefault();
        SandwichCatalog emptyCatalog = new SandwichCatalog(
                Collections.emptyMap(),
                Collections.emptyMap(),
                Collections.emptyList(),
                defaults.calculatorRules()
        );
        SERVER_SNAPSHOT.compareAndSet(null, new WtmiDataSnapshot(emptyCatalog, defaults, Collections.emptyMap(), false));
    }

    private static Path getOverridesFile() {
        return Platform.getConfigFolder().resolve("wtmi_overrides.json");
    }

    private static void loadRuntimeOverridesSafe() {
        try {
            RUNTIME_OVERRIDES.load(getOverridesFile());
        } catch (Exception e) {
            Wtmi.LOGGER.warn("[WTMI] Failed to load runtime overrides from {}: {}", getOverridesFile(), e.getMessage());
        }
    }
}
