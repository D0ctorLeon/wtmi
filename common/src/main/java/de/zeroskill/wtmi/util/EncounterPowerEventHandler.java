package de.zeroskill.wtmi.util;

import de.zeroskill.wtmi.enums.PowerType;
import de.zeroskill.wtmi.statuseffect.SandwichPowerEffect;
import dev.architectury.event.events.common.PlayerEvent;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.server.network.ServerPlayerEntity;

public class EncounterPowerEventHandler {

    private static boolean registered = false;

    public static void register() {
        if (registered) return; // safety guard
        registered = true;

        PlayerEvent.PLAYER_JOIN.register(player -> restoreEncounterPower(player.networkHandler.getPlayer()));
        PlayerEvent.PLAYER_CLONE.register((oldPlayer, newPlayer, alive) -> restoreEncounterPower(newPlayer));
    }

    private static void restoreEncounterPower(ServerPlayerEntity player) {
        if (player == null) return;

        for (StatusEffectInstance instance : player.getStatusEffects()) {
            if (instance.getEffectType() instanceof SandwichPowerEffect effect &&
                    effect.getPowerType() == PowerType.ENCOUNTER_POWER) {

                // Restore spawner state on login
                EncounterPowerManager.scheduleRefresh(player);
                return;
            }
        }

        // No effect → still refresh once to remove stale selectors
        EncounterPowerManager.scheduleRefresh(player);
    }
}
