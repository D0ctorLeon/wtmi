package de.zeroskill.wtmi;

import com.cobblemon.mod.common.api.Priority;
import de.zeroskill.wtmi.cobblemon.event.BattlePowerEventHandler;
import de.zeroskill.wtmi.cobblemon.event.ItemDropPowerEventHandler;
import de.zeroskill.wtmi.cobblemon.event.ShinyPowerEventHandler;
import de.zeroskill.wtmi.cobblemon.event.SpawnPowerEventHandler;
import de.zeroskill.wtmi.command.EncounterPowerCommand;
import de.zeroskill.wtmi.config.ConfigManager;
import de.zeroskill.wtmi.event.PlayerHooks;
import de.zeroskill.wtmi.event.ServerLifecycleHooks;
import de.zeroskill.wtmi.init.*;
import de.zeroskill.wtmi.net.WtmiNetworking;
import de.zeroskill.wtmi.util.EncounterPowerEventHandler;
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
        // Do not use getLogger() since the Config isnt loaded jet
        LOGGER.info("Initializing WTMI");
        // Initialize the ConfigManager.  IMPORTANT!
        configManager = ConfigManager.getInstance(); // Initialize the manager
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
        PlayerHooks.register();
        ServerLifecycleHooks.register();
        EncounterPowerEventHandler.register();
        BattlePowerEventHandler.register(Priority.HIGHEST);
        ItemDropPowerEventHandler.register(Priority.HIGHEST);
        ShinyPowerEventHandler.register(Priority.HIGHEST);
        SpawnPowerEventHandler.register(Priority.HIGHEST);
        LOGGER.info("WTMI Initialized");
        // Write common init code here.
    }

    public static void postInit() {
        //Wtmi.getLogger().info("WTMI Post Initialization started");
        ItemsInit.addItemsToItemGroup();
        //Wtmi.getLogger().info("WTMI Post Initialization completed");
    }

    public static void reloadConfig() {
        configData = configManager.getConfigData(); // Reload and update configData
        //Wtmi.getLogger().info("WTMI Config reloaded");
    }


    public static String createStringID(String name) {
        return MOD_ID + ":" + name;
    }

    /**
     * Returns the logger for this mod.  The log level is dynamically adjusted based on the `debugMode` setting
     * in the configuration.
     *
     * <p><b>General Information:</b> Use .info() for general messages about the mod's state, initialization,
     * or significant events.  These messages are always displayed unless the user has explicitly disabled informational
     * logging (which is rare).  Examples include "Initializing WTMI", "WTMI Config reloaded", or "Registering
     * Cobblemon Event Listeners".</p>
     *
     * <p><b>Debug Information:</b> Use .debug() for detailed, step-by-step information that is primarily useful
     * for developers or advanced users trying to diagnose problems.  These messages are *only* visible when
     * `debugMode` is set to `true` in the mod's configuration file. Examples include the specific priority of
     * an event handler ("Registering PokemonCatchRateEvent with HIGHEST priority"), or the addition of a
     * component to a system ("Added EncounterPowerWeightSpawningInfluence to PlayerSpawnerFactory").</p>
     *
     * <p>The logger automatically switches between INFO and DEBUG levels based on the config, so you don't need
     * to use conditional `if (configData.debugMode)` checks before each log statement.  Just call
     * `//Wtmi.getLogger().info(...)` or `//Wtmi.getLogger().debug(...)` as appropriate.</p>
     *
     * @return The logger instance, configured to either INFO or DEBUG level.
     */
    public static Logger getLogger() {
        if (configData.debugMode) {
            Configurator.setLevel(MOD_ID, Level.DEBUG);  // Set the log level to DEBUG for this logger
        } else {
            Configurator.setLevel(MOD_ID, Level.INFO);   // Set the log level to INFO for this logger
        }
        return LOGGER;
    }

    public static void registerCommands() {
        CommandRegistrationEvent.EVENT.register((dispatcher, registryAccess, environment) -> EncounterPowerCommand.register(dispatcher, registryAccess));
        Wtmi.getLogger().debug("Start registering commands");
    }
}