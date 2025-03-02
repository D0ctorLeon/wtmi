package de.zeroskill.wtmi.init;

import de.zeroskill.wtmi.client.screen.SandwichScreenHandler;
import de.zeroskill.wtmi.platform.RegistryHelper;
import net.minecraft.resource.featuretoggle.FeatureFlags;
import net.minecraft.screen.ScreenHandlerType;

public class ScreenInit {

    public static void init() {
    }    public static final ScreenHandlerType<SandwichScreenHandler> SANDWICH_SCREEN_HANDLER_SCREEN_HANDLER_TYPE = new ScreenHandlerType<>(SandwichScreenHandler::new, FeatureFlags.VANILLA_FEATURES);

    static {
        RegistryHelper.registerScreenHandlerType("sandwich_table_screen_handler", SANDWICH_SCREEN_HANDLER_SCREEN_HANDLER_TYPE);
    }


}