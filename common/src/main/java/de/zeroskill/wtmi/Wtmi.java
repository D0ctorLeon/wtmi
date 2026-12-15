package de.zeroskill.wtmi;

import com.cobblemon.mod.common.api.Priority;
import de.zeroskill.wtmi.cobblemon.event.BattlePowerEventHandler;
import de.zeroskill.wtmi.cobblemon.event.ItemDropPowerEventHandler;
import de.zeroskill.wtmi.cobblemon.event.ShinyPowerEventHandler;
import de.zeroskill.wtmi.cobblemon.spawning.WtmiSpawning;
import de.zeroskill.wtmi.command.WtmiCommand;
import de.zeroskill.wtmi.compat.WtmiOptionalCompat;
import de.zeroskill.wtmi.config.ConfigManager;
import de.zeroskill.wtmi.data.WtmiDataManager;
import de.zeroskill.wtmi.event.PlayerHooks;
import de.zeroskill.wtmi.event.ServerLifecycleHooks;
import de.zeroskill.wtmi.init.BlockEntitesInit;
import de.zeroskill.wtmi.init.BlockInit;
import de.zeroskill.wtmi.init.ItemGroupsInit;
import de.zeroskill.wtmi.init.ItemsInit;
import de.zeroskill.wtmi.init.PointOfInterestTypesInit;
import de.zeroskill.wtmi.init.ScreenInit;
import de.zeroskill.wtmi.init.StatusEffectInit;
import de.zeroskill.wtmi.init.VillagerProfessionsInit;
import de.zeroskill.wtmi.meal.ActiveMealManager;
import de.zeroskill.wtmi.net.WtmiNetworking;
import dev.architectury.event.events.common.CommandRegistrationEvent;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.core.config.Configurator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Wtmi {
    public static final String MOD_ID = "wtmi";
    public static final Logger LOGGER = LoggerFactory.getLogger("WayTooManyIngredients");
    public static ConfigManager configManager;
    public static ConfigManager.ConfigData configData;

    public static void init() {
        LOGGER.info("Initializing WTMI");
        configManager = ConfigManager.getInstance();
        reloadConfig();

        ItemsInit.init();
        BlockInit.init();
        BlockEntitesInit.init();
        StatusEffectInit.registerStatusEffects();
        ScreenInit.init();
        WtmiNetworking.registerPackets();
        PointOfInterestTypesInit.init();
        VillagerProfessionsInit.init();
        ItemGroupsInit.init();

        registerCommands();
        WtmiDataManager.register();
        ActiveMealManager.register();
        PlayerHooks.register();
        ServerLifecycleHooks.register();

        // Native Cobblemon 1.5.2 Meal Power adapters (0 Mixins)
        WtmiSpawning.register();
        BattlePowerEventHandler.register(Priority.NORMAL);
        ItemDropPowerEventHandler.register(Priority.NORMAL);
        ShinyPowerEventHandler.register(Priority.NORMAL);

        // Optional zero-mandatory-dependency addon integrations (Raid Dens, Cobbreeding)
        WtmiOptionalCompat.init();

        // Wire Admin Settings Chest GUI into /wtmi settings
        de.zeroskill.wtmi.admin.WtmiSettingsMenu.init();
        WtmiCommand.setSettingsOpener(de.zeroskill.wtmi.admin.WtmiSettingsMenu::open);

        LOGGER.info("WTMI Initialized");
    }

    public static void postInit() {
        ItemsInit.addItemsToItemGroup();
    }

    public static void reloadConfig() {
        configData = configManager.getConfigData();
    }

    public static String createStringID(String name) {
        return MOD_ID + ":" + name;
    }

    public static Logger getLogger() {
        if (configData != null && configData.debugMode) {
            Configurator.setLevel(MOD_ID, Level.DEBUG);
        } else {
            Configurator.setLevel(MOD_ID, Level.INFO);
        }
        return LOGGER;
    }

    public static void registerCommands() {
        CommandRegistrationEvent.EVENT.register((dispatcher, registryAccess, environment) ->
                WtmiCommand.register(dispatcher, registryAccess));
    }
}