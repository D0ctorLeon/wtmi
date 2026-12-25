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
import java.net.JarURLConnection;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.CodeSource;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.stream.Collectors;
import java.util.stream.Stream;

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
            collectFromResourceManager(manager, WtmiDataLoader.DIR_WTMI_POWER_SETTINGS, raw.powerSettings, raw);
            collectFromResourceManager(manager, WtmiDataLoader.DIR_VILLAGER_TRADES, raw.villagerTrades, raw);
            collectFromResourceManager(manager, WtmiDataLoader.DIR_WTMI_VILLAGER_TRADES, raw.villagerTrades, raw);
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
            String relPath = id.getPath();
            String prefix = directory + "/";
            if (relPath.startsWith(prefix)) {
                relPath = relPath.substring(prefix.length());
            }
            if (relPath.endsWith(".json")) {
                relPath = relPath.substring(0, relPath.length() - ".json".length());
            }
            String canonicalId = id.getNamespace() + ":" + relPath;
            String content;
            try (InputStream in = resource.getInputStream();
                 BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                content = reader.lines().collect(Collectors.joining("\n"));
            }

            if (WtmiDataLoader.DIR_VILLAGER_TRADES.equals(directory)
                    && WtmiDataLoader.isForeignVillagerTradesFile(id.getNamespace(), content)) {
                Wtmi.LOGGER.debug("[WTMI] Skipping foreign villager_trades resource: {}", id);
                continue;
            }
            if (WtmiDataLoader.DIR_POWER_SETTINGS.equals(directory)
                    && WtmiDataLoader.isForeignPowerSettingsFile(id.getNamespace(), content)) {
                Wtmi.LOGGER.debug("[WTMI] Skipping foreign power_settings resource: {}", id);
                continue;
            }

            String packId = resource.getPackId();
            if (packId != null && !packId.contains(Wtmi.MOD_ID) && !packId.equals("mod_resources")) {
                raw.modifiedFromDefault = true;
            }
            if (!Wtmi.MOD_ID.equals(id.getNamespace())) {
                raw.modifiedFromDefault = true;
            }
            target.put(canonicalId, content);
        }
    }

    private static void ensureDefaultSnapshotLoaded() {
        if (SERVER_SNAPSHOT.get() != null) {
            return;
        }
        WtmiDataSnapshot bundled = loadBundledDefaultSnapshot();
        if (bundled != null) {
            SERVER_SNAPSHOT.compareAndSet(null, bundled);
            return;
        }
        // Last-resort empty fallback only if bundled classpath data could not be read at all.
        PowerSettings defaults = PowerSettings.scarletVioletDefault();
        SandwichCatalog emptyCatalog = new SandwichCatalog(
                Collections.emptyMap(),
                Collections.emptyMap(),
                Collections.emptyList(),
                defaults.calculatorRules()
        );
        SERVER_SNAPSHOT.compareAndSet(null, new WtmiDataSnapshot(emptyCatalog, defaults, Collections.emptyMap(), false));
    }

    /**
     * Loads WTMI's bundled SV default JSONs directly from the classpath (supporting both
     * unpacked dev/test resource directories and packaged Fabric/NeoForge mod JARs) so the
     * catalog always contains all 35 fillings, 23 condiments, and 151 recipes immediately
     * at startup, even before {@link ResourceManager} fires.
     */
    public static WtmiDataSnapshot loadBundledDefaultSnapshot() {
        WtmiDataLoader.RawDatapackInputs raw = new WtmiDataLoader.RawDatapackInputs();
        raw.modifiedFromDefault = false;

        try {
            URL anchor = WtmiDataManager.class.getClassLoader().getResource("data/wtmi/power_settings/default.json");
            if (anchor != null) {
                if ("jar".equals(anchor.getProtocol())) {
                    JarURLConnection conn = (JarURLConnection) anchor.openConnection();
                    try (JarFile jarFile = conn.getJarFile()) {
                        collectBundledFromJar(jarFile, raw);
                    }
                } else {
                    try {
                        Path anchorPath = Path.of(anchor.toURI());
                        Path wtmiDataDir = anchorPath.getParent().getParent();
                        if (wtmiDataDir != null && Files.isDirectory(wtmiDataDir)) {
                            collectBundledFromDirectory(wtmiDataDir, raw);
                        }
                    } catch (Exception ignored) {
                        // Fall through to CodeSource fallback below
                    }
                }
            }

            if (raw.recipes.isEmpty()) {
                CodeSource codeSource = WtmiDataManager.class.getProtectionDomain().getCodeSource();
                if (codeSource != null && codeSource.getLocation() != null) {
                    Path loc = Path.of(codeSource.getLocation().toURI());
                    if (Files.isRegularFile(loc)) {
                        try (JarFile jarFile = new JarFile(loc.toFile())) {
                            collectBundledFromJar(jarFile, raw);
                        }
                    } else if (Files.isDirectory(loc)) {
                        Path wtmiDataDir = loc.resolve("data/wtmi");
                        if (Files.isDirectory(wtmiDataDir)) {
                            collectBundledFromDirectory(wtmiDataDir, raw);
                        }
                    }
                }
            }

            if (!raw.ingredients.isEmpty() && !raw.condiments.isEmpty()) {
                WtmiDataLoader.LoadResult result = WtmiDataLoader.parseAndValidate(raw);
                if (result.isSuccess()) {
                    WtmiDataSnapshot snap = result.snapshot().orElseThrow();
                    Wtmi.LOGGER.info("[WTMI] Initialized bundled default snapshot: {} fillings, {} condiments, {} recipes.",
                            snap.catalog().ingredientsById().size(),
                            snap.catalog().condimentsById().size(),
                            snap.catalog().recipes().size());
                    return snap;
                } else {
                    Wtmi.LOGGER.warn("[WTMI] Bundled default snapshot validation failed: {}", result.errors());
                }
            }
        } catch (IOException | URISyntaxException e) {
            Wtmi.LOGGER.warn("[WTMI] Could not load bundled default snapshot from classpath: {}", e.getMessage());
        }
        return null;
    }

    private static void collectBundledFromDirectory(Path wtmiDataDir, WtmiDataLoader.RawDatapackInputs raw) throws IOException {
        collectDirJson(wtmiDataDir.resolve(WtmiDataLoader.DIR_INGREDIENTS), raw.ingredients);
        collectDirJson(wtmiDataDir.resolve(WtmiDataLoader.DIR_CONDIMENTS), raw.condiments);
        collectDirJson(wtmiDataDir.resolve(WtmiDataLoader.DIR_RECIPES), raw.recipes);
        collectDirJson(wtmiDataDir.resolve(WtmiDataLoader.DIR_POWER_SETTINGS), raw.powerSettings);
        collectDirJson(wtmiDataDir.resolve(WtmiDataLoader.DIR_VILLAGER_TRADES), raw.villagerTrades);
    }

    private static void collectDirJson(Path dir, Map<String, String> target) throws IOException {
        if (!Files.isDirectory(dir)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            List<Path> files = walk
                    .filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().endsWith(".json"))
                    .sorted()
                    .toList();
            for (Path file : files) {
                String rel = dir.relativize(file).toString().replace('\\', '/');
                String pathWithoutExt = rel.substring(0, rel.length() - ".json".length());
                target.put(Wtmi.MOD_ID + ":" + pathWithoutExt, Files.readString(file, StandardCharsets.UTF_8));
            }
        }
    }

    private static void collectBundledFromJar(JarFile jarFile, WtmiDataLoader.RawDatapackInputs raw) throws IOException {
        final String base = "data/wtmi/";
        Enumeration<JarEntry> entries = jarFile.entries();
        while (entries.hasMoreElements()) {
            JarEntry entry = entries.nextElement();
            if (entry.isDirectory()) {
                continue;
            }
            String name = entry.getName();
            if (!name.startsWith(base) || !name.endsWith(".json")) {
                continue;
            }
            String sub = name.substring(base.length());
            int slash = sub.indexOf('/');
            if (slash <= 0) {
                continue;
            }
            String dir = sub.substring(0, slash);
            String rel = sub.substring(slash + 1, sub.length() - ".json".length());
            Map<String, String> target = switch (dir) {
                case WtmiDataLoader.DIR_INGREDIENTS -> raw.ingredients;
                case WtmiDataLoader.DIR_CONDIMENTS -> raw.condiments;
                case WtmiDataLoader.DIR_RECIPES -> raw.recipes;
                case WtmiDataLoader.DIR_POWER_SETTINGS -> raw.powerSettings;
                case WtmiDataLoader.DIR_VILLAGER_TRADES -> raw.villagerTrades;
                default -> null;
            };
            if (target == null) {
                continue;
            }
            try (InputStream in = jarFile.getInputStream(entry);
                 BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                target.put(Wtmi.MOD_ID + ":" + rel, reader.lines().collect(Collectors.joining("\n")));
            }
        }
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
