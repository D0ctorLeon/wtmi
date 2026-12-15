package de.zeroskill.wtmi.neoforge;

import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.init.ItemGroupsInit;
import de.zeroskill.wtmi.init.VillagerProfessionsInit;
import de.zeroskill.wtmi.platform.neoforge.RegistryHelperImpl;
import net.minecraft.item.ItemGroup;
import net.minecraft.registry.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(Wtmi.MOD_ID)
public final class WtmiNeoForge {

    public WtmiNeoForge(IEventBus modEventBus) {
        Wtmi.init();

        RegistryHelperImpl.BLOCKS.register(modEventBus);
        RegistryHelperImpl.ITEMS.register(modEventBus);
        RegistryHelperImpl.TILE_ENTITIES.register(modEventBus);
        RegistryHelperImpl.CREATIVE_TABS.register(modEventBus);
        RegistryHelperImpl.MENUS.register(modEventBus);
        RegistryHelperImpl.POINT_OF_INTEREST_TYPES.register(modEventBus);
        RegistryHelperImpl.VILLAGER_PROFESSIONS.register(modEventBus);
        RegistryHelperImpl.STATUS_EFFECTS.register(modEventBus);

        // Register the event listener for creative tab registration
        modEventBus.addListener(this::registerCreativeTabs);

        // Mod-bus-specific listeners (must use modEventBus)
        modEventBus.addListener(WtmiNeoForge::onCommonSetup);
        modEventBus.addListener(WtmiNeoForge::addItemsToTabs); // Correct registration

        // NeoForge-bus-specific listeners  -- KEEP THESE
        NeoForge.EVENT_BUS.addListener(WtmiNeoForge::onServerAboutToStart);
        NeoForge.EVENT_BUS.addListener(WtmiNeoForge::onRegisterResourceReloader);
    }

    private void registerCreativeTabs(RegisterEvent event) {
        // Only register creative tabs when the CREATIVE_MODE_TAB registry is being built.
        //if (event.getRegistryKey().equals(Registries.ITEM_GROUP)) {
        //    ItemGroupsInit.init(); // Register your creative tabs HERE
        //}
    }

    private static void onCommonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(Wtmi::postInit);
        event.enqueueWork(VillagerProfessionsInit::registerTrades);
        event.enqueueWork(de.zeroskill.wtmi.init.PointOfInterestTypesInit::postInit);
    }

    // No @SubscribeEvent here, as it's registered directly in the constructor
    public static void addItemsToTabs(BuildCreativeModeTabContentsEvent event) {
        RegistryHelperImpl.ITEMS_TO_ADD.forEach((itemGroup, itemPairs) -> {
            if (event.getTabKey() == itemGroup) {
                itemPairs.forEach(item -> {
                    event.add(item.getDefaultStack(), ItemGroup.StackVisibility.PARENT_AND_SEARCH_TABS);
                });
            }
        });
    }

    // Registered on NeoForge.EVENT_BUS -- Keep these @SubscribeEvent annotations
    @SubscribeEvent
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        // Server-specific initialization logic
    }

    @SubscribeEvent
    public static void onRegisterResourceReloader(AddReloadListenerEvent event) {
        // Resource reload logic here
    }
}
