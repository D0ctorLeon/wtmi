package de.zeroskill.wtmi.forge;

import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.forge.client.WtmiForgeClient;
import de.zeroskill.wtmi.init.PointOfInterestTypesInit;
import de.zeroskill.wtmi.init.VillagerProfessionsInit;
import de.zeroskill.wtmi.platform.forge.RegistryHelperImpl;
import dev.architectury.platform.forge.EventBuses;
import net.minecraft.item.ItemGroup;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(Wtmi.MOD_ID)
public final class WtmiForge {

    public WtmiForge() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        EventBuses.registerModEventBus(Wtmi.MOD_ID, modEventBus);

        Wtmi.init();

        RegistryHelperImpl.BLOCKS.register(modEventBus);
        RegistryHelperImpl.ITEMS.register(modEventBus);
        RegistryHelperImpl.TILE_ENTITIES.register(modEventBus);
        RegistryHelperImpl.CREATIVE_TABS.register(modEventBus);
        RegistryHelperImpl.MENUS.register(modEventBus);
        RegistryHelperImpl.POINT_OF_INTEREST_TYPES.register(modEventBus);
        RegistryHelperImpl.VILLAGER_PROFESSIONS.register(modEventBus);
        RegistryHelperImpl.STATUS_EFFECTS.register(modEventBus);

        modEventBus.addListener(WtmiForge::onCommonSetup);
        modEventBus.addListener(WtmiForge::addItemsToTabs);

        DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> () -> WtmiForgeClient.register(modEventBus));
    }

    private static void onCommonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(Wtmi::postInit);
        event.enqueueWork(VillagerProfessionsInit::registerTrades);
        event.enqueueWork(PointOfInterestTypesInit::postInit);
    }

    public static void addItemsToTabs(BuildCreativeModeTabContentsEvent event) {
        RegistryHelperImpl.ITEMS_TO_ADD.forEach((itemGroup, items) -> {
            if (event.getTabKey() == itemGroup) {
                items.forEach(item -> event.add(item.getDefaultStack(), ItemGroup.StackVisibility.PARENT_AND_SEARCH_TABS));
            }
        });
    }
}
