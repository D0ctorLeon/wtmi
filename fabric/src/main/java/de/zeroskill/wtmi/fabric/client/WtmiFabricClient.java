package de.zeroskill.wtmi.fabric.client;

import de.zeroskill.wtmi.client.screen.SandwichScreen;
import de.zeroskill.wtmi.init.ScreenInit;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.gui.screen.ingame.HandledScreens;

public final class WtmiFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // This entrypoint is suitable for setting up client-specific logic, such as rendering.
        HandledScreens.register(ScreenInit.SANDWICH_SCREEN_HANDLER_SCREEN_HANDLER_TYPE, SandwichScreen::new);

    }
}
