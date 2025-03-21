package de.zeroskill.wtmi.cobblemon.influence;

import com.cobblemon.mod.common.api.spawning.SpawnBucket;
import com.cobblemon.mod.common.api.spawning.context.SpawningContext;
import com.cobblemon.mod.common.api.spawning.context.calculators.SpawningContextCalculator;
import com.cobblemon.mod.common.api.spawning.detail.SpawnAction;
import com.cobblemon.mod.common.api.spawning.detail.SpawnDetail;
import com.cobblemon.mod.common.api.spawning.influence.SpawningInfluence;
import com.cobblemon.mod.common.api.spawning.spawner.Spawner;
import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.NotNull;

public class SpawningInfluences implements SpawningInfluence {
    protected final ServerPlayerEntity player;

    public SpawningInfluences(ServerPlayerEntity player) {
        this.player = player;
    }

    /**
     * Affects the spawn action prior to it generating the entity.
     */
    @Override
    public void affectAction(@NotNull SpawnAction<?> spawnAction) {
    }

    /**
     * Whether this influence has passed and should be removed.
     */
    @Override
    public boolean isExpired() {
        return false;
    }

    /**
     * Returns true if the given spawn detail is able to spawn under this influence.
     */
    @Override
    public boolean affectSpawnable(@NotNull SpawnDetail spawnDetail, @NotNull SpawningContext spawningContext) {
        return true;
    }

    /**
     * Returns the effective weight of spawning under this influence. This is after typical weight multipliers.
     */
    @Override
    public float affectWeight(@NotNull SpawnDetail spawnDetail, @NotNull SpawningContext spawningContext, float weight) {
        return weight;
    }

    /**
     * Applies some influence over the entity that's been spawned.
     */
    @Override
    public void affectSpawn(@NotNull Entity entity) {
    }

    /**
     * Applies some influence over the weight of spawn buckets.
     */
    @Override
    public float affectBucketWeight(@NotNull SpawnBucket spawnBucket, float weight) {
        return weight;
    }

    /**
     * Filters positions that could be usable for a spawning context calculator
     */
    @Override
    public boolean isAllowedPosition(@NotNull ServerWorld serverWorld, @NotNull BlockPos blockPos, @NotNull SpawningContextCalculator<?, ?> spawningContextCalculator) {
        return true;
    }

}
