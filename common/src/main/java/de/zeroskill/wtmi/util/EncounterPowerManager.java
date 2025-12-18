package de.zeroskill.wtmi.util;

import com.cobblemon.mod.common.PlayerSpawnerAccessor;
import com.cobblemon.mod.common.api.spawning.selection.SpawningSelector;
import com.cobblemon.mod.common.api.spawning.spawner.PlayerSpawner;
import com.cobblemon.mod.common.api.spawning.spawner.Spawner;
import com.cobblemon.mod.common.api.types.ElementalType;
import com.cobblemon.mod.common.util.PlayerExtensionsKt;
import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.cobblemon.spawning.selection.EncounterPowerSelector;
import de.zeroskill.wtmi.enums.PowerType;
import de.zeroskill.wtmi.statuseffect.SandwichPowerEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

public class EncounterPowerManager {

    public static void scheduleRefresh(ServerPlayerEntity player) {
        MinecraftServer server = player.getServer();
        if (server == null) return;

        // Always run next tick – prevents spawner not built yet
        server.execute(() -> refreshPowers(player));
    }

    public static void refreshPowers(ServerPlayerEntity player) {

        Spawner spawner = PlayerExtensionsKt.getSpawner(player); // ← Correct spawner in all situations

        if (spawner == null) {
            Wtmi.getLogger().warn("[EncounterPower] No active spawner found for player!");
            return;
        }

        Map<ElementalType, Integer> activePowers = collectActivePowers(player);

        if (!activePowers.isEmpty()) {
            String debugInfo = activePowers.entrySet().stream()
                    .map(e -> e.getKey().getName() + " Lv" + e.getValue())
                    .collect(Collectors.joining(", "));
            Wtmi.getLogger().debug("[EncounterPower] Active: " + debugInfo);
        }

        updateSelector(player, activePowers);
    }


    private static Map<ElementalType, Integer> collectActivePowers(ServerPlayerEntity player) {
        Map<ElementalType, Integer> active = new HashMap<>();

        for (StatusEffectInstance instance : player.getStatusEffects()) {
            if (instance.getEffectType() instanceof SandwichPowerEffect effect &&
                    effect.getPowerType() == PowerType.ENCOUNTER_POWER) {

                ElementalType type = effect.getElementalType();
                int level = instance.getAmplifier() + 1;

                active.merge(type, level, Math::max);
            }
        }

        return active;
    }

    private static void updateSelector(ServerPlayerEntity player, Map<ElementalType, Integer> active) {
        Spawner spawner = PlayerExtensionsKt.getSpawner(player);
        if (spawner == null) return;

        if (WtmiSpawnInit.BASE_POOLS == null) {
            Wtmi.getLogger().warn("[EncounterPower] Base pools not ready yet.");
            return;
        }

        if (active.isEmpty()) {
            spawner.setSelector(SpawningSelector.DEFAULT);
            return;
        }

        var state = de.zeroskill.wtmi.cobblemon.spawning.weights.EncounterTypeWeightState.buildTypeWeightState(active);
        spawner.setSelector(new de.zeroskill.wtmi.cobblemon.spawning.selection.WtmiEncounterSelector(
                WtmiSpawnInit.BASE_POOLS,
                state
        ));

        Wtmi.getLogger().debug("[EncounterPower] Selector replaced for: " + player.getName().getString());
    }




}
