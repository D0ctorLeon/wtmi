package de.zeroskill.wtmi.cobblemon.spawning.precalc;

import com.cobblemon.mod.common.api.spawning.SpawnBucket;
import com.cobblemon.mod.common.api.spawning.condition.BiomePrecalculation;
import com.cobblemon.mod.common.api.spawning.condition.BucketPrecalculation;
import com.cobblemon.mod.common.api.spawning.condition.PrecalculationResult;
import com.cobblemon.mod.common.api.spawning.condition.SpawnablePositionTypePrecalculation;
import com.cobblemon.mod.common.api.spawning.detail.SpawnDetail;
import com.cobblemon.mod.common.api.spawning.detail.SpawnPool;
import com.cobblemon.mod.common.api.spawning.position.SpawnablePosition;
import com.cobblemon.mod.common.api.spawning.position.SpawnablePositionType;
import net.minecraft.util.Identifier;

import java.util.*;

/**
 * Immutable base pool index:
 * biome -> bucket -> spawnablePositionType -> list<SpawnDetail>
 */
public final class WtmiBasePools {

    public record Key(Identifier biome, SpawnBucket bucket, SpawnablePositionType<?> positionType) {}

    private final Map<Identifier, Map<SpawnBucket, Map<SpawnablePositionType<?>, List<SpawnDetail>>>> index;

    public WtmiBasePools(Map<Identifier, Map<SpawnBucket, Map<SpawnablePositionType<?>, List<SpawnDetail>>>> index) {
        this.index = deepUnmodifiable(index);
    }

    public List<SpawnDetail> get(Identifier biome, SpawnBucket bucket, SpawnablePositionType<?> type) {
        return index.getOrDefault(biome, Map.of())
                .getOrDefault(bucket, Map.of())
                .getOrDefault(type, List.of());
    }

    public Map<Identifier, Map<SpawnBucket, Map<SpawnablePositionType<?>, List<SpawnDetail>>>> raw() {
        return index;
    }

    private static Map<Identifier, Map<SpawnBucket, Map<SpawnablePositionType<?>, List<SpawnDetail>>>> deepUnmodifiable(
            Map<Identifier, Map<SpawnBucket, Map<SpawnablePositionType<?>, List<SpawnDetail>>>> in
    ) {
        Map<Identifier, Map<SpawnBucket, Map<SpawnablePositionType<?>, List<SpawnDetail>>>> out = new HashMap<>();
        for (var eBiome : in.entrySet()) {
            Map<SpawnBucket, Map<SpawnablePositionType<?>, List<SpawnDetail>>> buckets = new HashMap<>();
            for (var eBucket : eBiome.getValue().entrySet()) {
                Map<SpawnablePositionType<?>, List<SpawnDetail>> types = new HashMap<>();
                for (var eType : eBucket.getValue().entrySet()) {
                    types.put(eType.getKey(), List.copyOf(eType.getValue()));
                }
                buckets.put(eBucket.getKey(), Collections.unmodifiableMap(types));
            }
            out.put(eBiome.getKey(), Collections.unmodifiableMap(buckets));
        }
        return Collections.unmodifiableMap(out);
    }

    /**
     * Builds immutable base pools using Cobblemon precalculations.
     * This does NOT evaluate dynamic isSatisfiedBy(position) (must be done at runtime).
     */
    public static WtmiBasePools precalculateBaseSpawnPools(SpawnPool worldPool, net.minecraft.server.MinecraftServer server) {
        // Ensure SpawnDetails compute validBiomes etc.
        List<SpawnDetail> all = new ArrayList<>(worldPool.getDetails());
        for (SpawnDetail d : all) {
            d.onServerLoad(server);
            d.autoLabel(); // important for label-based type matching
        }

        // Generate the precalc tree (SpawnablePosType -> Bucket -> Biome)
        // Note: Cobblemon's SpawnPool already has these precalculators, but we build our own resolved index.
        var precalculators = List.of(
                SpawnablePositionTypePrecalculation.INSTANCE,
                BucketPrecalculation.INSTANCE,
                BiomePrecalculation.INSTANCE
        );

        PrecalculationResult<?> root = precalculators.get(0).generate(all, precalculators.subList(1, precalculators.size()));

        // We cannot iterate PrecalculationResult mapping directly from Java reliably,
        // so we reconstruct index by iterating biomes/buckets/types and querying via a synthetic SpawnablePosition.
        //
        // To avoid "fake positions", we instead build using SpawnDetail fields:
        // - validBiomes (BiomePrecalculation)
        // - detail.bucket
        // - detail.spawnablePositionType
        //
        // That is equivalent to the same precalc keys used in the chain.
        Map<Identifier, Map<SpawnBucket, Map<SpawnablePositionType<?>, List<SpawnDetail>>>> idx = new HashMap<>();

        for (SpawnDetail d : all) {
            if (!d.isValid()) continue;
            SpawnBucket bucket = d.getBucket();
            SpawnablePositionType<?> type = d.getSpawnablePositionType();

            for (Identifier biome : d.getValidBiomes()) {
                idx.computeIfAbsent(biome, b -> new HashMap<>())
                        .computeIfAbsent(bucket, b -> new HashMap<>())
                        .computeIfAbsent(type, t -> new ArrayList<>())
                        .add(d);
            }
        }

        return new WtmiBasePools(idx);
    }
}
