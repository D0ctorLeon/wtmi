package de.zeroskill.wtmi.neoforge.client;

import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.client.screen.SandwichScreen;
import de.zeroskill.wtmi.init.ScreenInit;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

import static de.zeroskill.wtmi.Wtmi.MOD_ID;

@EventBusSubscriber(modid = MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class WtmiNeoForgeClient {

    @SubscribeEvent
    public static void clientInit(final FMLClientSetupEvent event) {
    }

    @SubscribeEvent
    public static void onRegisterMenuScreens(RegisterMenuScreensEvent event) {
        event.register(ScreenInit.SANDWICH_SCREEN_HANDLER_SCREEN_HANDLER_TYPE, SandwichScreen::new);
    }

}