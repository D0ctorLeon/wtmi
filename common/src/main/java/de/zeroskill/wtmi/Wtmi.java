package de.zeroskill.wtmi;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.spawning.spawner.PlayerSpawnerFactory;
import de.zeroskill.wtmi.cobblemon.event.CatchRateEvent;
import de.zeroskill.wtmi.cobblemon.event.DroppedLootEvent;
import de.zeroskill.wtmi.cobblemon.event.ExperienceEvents;
import de.zeroskill.wtmi.cobblemon.event.PokemonSpawnEvent;
import de.zeroskill.wtmi.cobblemon.influence.EncounterPowerWeightSpawningInfluence;
import de.zeroskill.wtmi.cobblemon.influence.SparklingPowerSpawningInfluence;
import de.zeroskill.wtmi.config.ConfigManager;
import de.zeroskill.wtmi.init.*;
import de.zeroskill.wtmi.net.WtmiNetworking;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public final class Wtmi {
    public static final String MOD_ID = "wtmi";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static ConfigManager configManager;
    public static ConfigManager.ConfigData configData = configManager.getConfigData();

    public static void init() {
        ItemsInit.init();
        BlockInit.init();
        BlockEntitesInit.init();
        StatusEffectInit.registerStatusEffects();
        ScreenInit.init();
        WtmiNetworking.registerPackets();
        PointOfInterestTypesInit.init();
        VillagerProfessionsInit.init();
        registerCobblemonEventListener();
        registerSpawningInfluences();
        // Initialize the ConfigManager.  IMPORTANT!
        configManager = ConfigManager.getInstance(); // Initialize the manager
        reloadConfig();
        // Write common init code here.
    }

    public static void postInit() {
        ItemGroupsInit.init();
        ItemsInit.addItemsToItemGroup();
    }
    public static void reloadConfig() {
        configData = configManager.getConfigData(); // Reload and update configData
    }
    public static void registerCobblemonEventListener() {
        CatchRateEvent.registerPokemonCatchRateEvent(Priority.HIGHEST);
        PokemonSpawnEvent.registerPokemonSpawnEvent(Priority.HIGHEST);
        ExperienceEvents.registerAllExperienceEvents(Priority.HIGHEST);
        DroppedLootEvent.registerDroppedLootEvent(Priority.HIGHEST);
    }

    public static void registerSpawningInfluences() {
        PlayerSpawnerFactory.INSTANCE.getInfluenceBuilders().add(EncounterPowerWeightSpawningInfluence::new);
        PlayerSpawnerFactory.INSTANCE.getInfluenceBuilders().add(SparklingPowerSpawningInfluence::new);
    }

    public static String createStringID(String name) {
        return MOD_ID + ":" + name;
    }
}
