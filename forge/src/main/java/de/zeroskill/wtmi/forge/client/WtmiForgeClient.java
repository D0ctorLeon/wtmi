package de.zeroskill.wtmi.forge.client;

import de.zeroskill.wtmi.client.screen.SandwichScreen;
import de.zeroskill.wtmi.init.ScreenInit;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

public final class WtmiForgeClient {

    private WtmiForgeClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(WtmiForgeClient::onClientSetup);
    }

    private static void onClientSetup(final FMLClientSetupEvent event) {
        event.enqueueWork(() ->
                HandledScreens.register(ScreenInit.SANDWICH_SCREEN_HANDLER_SCREEN_HANDLER_TYPE, SandwichScreen::new));
    }
}
