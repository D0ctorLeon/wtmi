package de.zeroskill.wtmi.cobblemon.spawning;

import com.cobblemon.mod.common.api.spawning.SpawnBucket;
import com.cobblemon.mod.common.api.spawning.context.SpawningContext;
import com.cobblemon.mod.common.api.spawning.context.calculators.SpawningContextCalculator;
import com.cobblemon.mod.common.api.spawning.detail.PokemonSpawnAction;
import com.cobblemon.mod.common.api.spawning.detail.SpawnAction;
import com.cobblemon.mod.common.api.spawning.detail.SpawnDetail;
import com.cobblemon.mod.common.api.spawning.influence.SpawningInfluence;
import de.zeroskill.wtmi.calculator.CalcElementType;
import net.minecraft.entity.Entity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Player-scoped Cobblemon 1.5.2 {@link SpawningInfluence} attached to each player's {@code PlayerSpawner}.
 * Stores ONLY the player's {@link UUID} (never leaks {@code ServerPlayerEntity}).
 * <p>
 * Coordinates wild-spawn Meal Powers without any Mixins:
 * <ol>
 *   <li><b>Encounter Power</b>: when {@link WtmiEncounterSelector} enters a forced-type pass,
 *       {@link #affectSpawnable} filters candidates strictly by concrete form types.</li>
 *   <li><b>Sparkling Power guard</b>: {@link #affectAction} records in {@link WildSpawnContext}
 *       whether {@code props.shiny == null} right before {@code PokemonSpawnAction.createEntity()} runs
 *       so {@code ShinyPowerEventHandler} (on {@code POKEMON_ENTITY_SPAWN}) never overrides explicit
 *       {@code shiny=true/false} spawn details.</li>
 * </ol>
 */
public final class WtmiSpawningInfluence implements SpawningInfluence {
    private final UUID playerId;
    private final ThreadLocal<CalcElementType> enforcedEncounterType = new ThreadLocal<>();

    public WtmiSpawningInfluence(UUID playerId) {
        this.playerId = playerId;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public void setEnforcedEncounterType(CalcElementType type) {
        if (type == null) {
            this.enforcedEncounterType.remove();
        } else {
            this.enforcedEncounterType.set(type);
        }
    }

    public void clearEnforcedEncounterType() {
        this.enforcedEncounterType.remove();
    }

    @Override
    public boolean isExpired() {
        return false;
    }

    @Override
    public boolean affectSpawnable(@NotNull SpawnDetail detail, @NotNull SpawningContext ctx) {
        CalcElementType target = this.enforcedEncounterType.get();
        if (target == null) {
            return true;
        }
        return WtmiSpawnTypeResolver.matchesType(detail, target);
    }

    @Override
    public float affectWeight(@NotNull SpawnDetail detail, @NotNull SpawningContext ctx, float weight) {
        return weight;
    }

    @Override
    public void affectAction(@NotNull SpawnAction<?> action) {
        if (action instanceof PokemonSpawnAction psa) {
            WildSpawnContext.setWildSpawnPlayer(playerId);
            WildSpawnContext.setExplicitShinyWasNull(psa.getProps().getShiny() == null);
            WildSpawnContext.setSpawningContext(action.getCtx());
        }
    }

    @Override
    public void affectSpawn(@NotNull Entity entity) {
        WildSpawnContext.clear();
    }

    @Override
    public float affectBucketWeight(@NotNull SpawnBucket bucket, float weight) {
        return weight;
    }

    @Override
    public boolean isAllowedPosition(@NotNull ServerWorld world, @NotNull BlockPos pos, @NotNull SpawningContextCalculator<?, ?> contextCalculator) {
        return true;
    }
}
