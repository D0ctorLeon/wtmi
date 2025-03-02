package de.zeroskill.wtmi.neoforge;

import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.init.VillagerProfessionsInit;
import de.zeroskill.wtmi.platform.neoforge.RegistryHelperImpl;
import net.minecraft.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

import static de.zeroskill.wtmi.Wtmi.MOD_ID;

@Mod(MOD_ID)
public final class WtmiNeoForge {

    public WtmiNeoForge(IEventBus modEventBus, ModContainer container) {
        // Initialize the mod
        Wtmi.init();

        // Register game object registries
        RegistryHelperImpl.BLOCKS.register(modEventBus);
        RegistryHelperImpl.ITEMS.register(modEventBus);
        RegistryHelperImpl.TILE_ENTITIES.register(modEventBus);
        RegistryHelperImpl.CREATIVE_TABS.register(modEventBus);
        RegistryHelperImpl.MENUS.register(modEventBus);
        RegistryHelperImpl.POINT_OF_INTEREST_TYPES.register(modEventBus);
        RegistryHelperImpl.VILLAGER_PROFESSIONS.register(modEventBus);

        // Register the professions during the appropriate lifecycle event
        modEventBus.addListener(this::onCommonSetup);
        modEventBus.addListener(this::onBuildCreativeModeTabs);

        NeoForge.EVENT_BUS.register(this);
    }

    private void onCommonSetup(final FMLCommonSetupEvent event) {
        // Ensure the registration happens during common setup
        event.enqueueWork(VillagerProfessionsInit::registerTrades);
    }



    @SubscribeEvent
    public void onServerAboutToStart(ServerAboutToStartEvent event) {
        // Server-specific initialization if needed
    }

    @SubscribeEvent
    public void onRegisterResourceReloader(AddReloadListenerEvent event) {
        // Register resource reloaders if necessary
    }

    public void onBuildCreativeModeTabs(BuildCreativeModeTabContentsEvent event) {
        // Add items to creative mode tabs using event.accept
        RegistryHelperImpl.ITEMS_TO_ADD.forEach((itemGroup, itemPairs) -> {
            if (event.getTabKey().equals(itemGroup)) {
                itemPairs.forEach(item -> event.add(new ItemStack(item)));
            }
        });
    }
}
