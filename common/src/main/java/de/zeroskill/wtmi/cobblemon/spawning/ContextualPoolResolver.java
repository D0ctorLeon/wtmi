package de.zeroskill.wtmi.cobblemon.spawning;

import com.cobblemon.mod.common.api.spawning.SpawnBucket;
import com.cobblemon.mod.common.api.spawning.detail.SpawnDetail;
import com.cobblemon.mod.common.api.spawning.position.SpawnablePosition;
import com.cobblemon.mod.common.api.spawning.position.SpawnablePositionType;
import net.minecraft.util.Identifier;

import java.util.*;

public final class ContextualPoolResolver {

    private ContextualPoolResolver() {}

    public static List<SpawnDetail> resolveForPosition(
            BasePools basePools,
            SpawnBucket bucket,
            SpawnablePosition position
    ) {
        if (basePools == null || bucket == null || position == null) return List.of();

        Identifier biome = position.getBiomeHolder().getKey().map(k -> k.getValue()).orElse(null);
        if (biome == null) return List.of();

        SpawnablePositionType<?> type = SpawnablePosition.Companion.getByClass(position);
        if (type == null) return List.of();

        List<SpawnDetail> base = basePools.get(biome, bucket, type);
        if (base.isEmpty()) return List.of();

        ArrayList<SpawnDetail> out = new ArrayList<>(base.size());
        for (SpawnDetail d : base) {
            if (d != null && d.isSatisfiedBy(position)) out.add(d);
        }

        return out;
    }

    public static SpawnablePositionType<?> getPositionType(SpawnablePosition position) {
        if (position == null) return null;
        return SpawnablePosition.Companion.getByClass(position);
    }
}
