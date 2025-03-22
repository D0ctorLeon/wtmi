package de.zeroskill.wtmi.init;

import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.enums.ElementType;
import de.zeroskill.wtmi.enums.PowerType;
import de.zeroskill.wtmi.platform.RegistryHelper;
import de.zeroskill.wtmi.statuseffect.SandwichPowerEffect;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

import static de.zeroskill.wtmi.Wtmi.MOD_ID;

public class StatusEffectInit {
    public static final Map<Identifier, Supplier<SandwichPowerEffect>> STATUS_EFFECTS = new HashMap<>();

    public static void registerStatusEffects() {
        for (PowerType powerType : PowerType.values()) {
            for (ElementType elementType : ElementType.values()) {
                String effectName = powerType.name().toLowerCase() + "_" + elementType.name().toLowerCase();
                Identifier effectId = Identifier.of(MOD_ID, effectName);
                Wtmi.getLogger().debug(String.valueOf(effectId));;

                // Register the status effect using the provided method
                Supplier<SandwichPowerEffect> effectSupplier = RegistryHelper.registerStatusEffect(effectName,
                        () -> new SandwichPowerEffect(powerType, elementType));

                // Store the registered effect if needed
                STATUS_EFFECTS.put(effectId, effectSupplier);
            }
        }
    }
}
