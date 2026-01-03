package de.zeroskill.wtmi.cobblemon.spawning;

import com.cobblemon.mod.common.api.spawning.SpawnBucket;
import com.cobblemon.mod.common.api.spawning.detail.SpawnDetail;
import com.cobblemon.mod.common.api.spawning.detail.SpawnPool;
import com.cobblemon.mod.common.api.spawning.position.SpawnablePositionType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Identifier;

import java.lang.reflect.Method;
import java.util.*;

public final class BasePools {
    private final Map<Identifier, Map<SpawnBucket, Map<SpawnablePositionType<?>, List<SpawnDetail>>>> index;

    public BasePools(Map<Identifier, Map<SpawnBucket, Map<SpawnablePositionType<?>, List<SpawnDetail>>>> index) {
        this.index = deepUnmodifiable(index);
    }

    public List<SpawnDetail> get(Identifier biome, SpawnBucket bucket, SpawnablePositionType<?> type) {
        if (biome == null || bucket == null || type == null) return List.of();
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

    public static BasePools precalculate(SpawnPool worldPool, MinecraftServer server) {
        Objects.requireNonNull(worldPool, "worldPool");
        Objects.requireNonNull(server, "server");

        List<SpawnDetail> all = new ArrayList<>(worldPool.getDetails());
        for (SpawnDetail d : all) {
            try {
                d.onServerLoad(server);
            } catch (Throwable ignored) {
            }
            tryInvokeAutoLabel(d);
        }

        Map<Identifier, Map<SpawnBucket, Map<SpawnablePositionType<?>, List<SpawnDetail>>>> idx = new HashMap<>();

        for (SpawnDetail d : all) {
            if (d == null) continue;
            if (!d.isValid()) continue;

            SpawnBucket bucket = d.getBucket();
            SpawnablePositionType<?> type = d.getSpawnablePositionType();
            if (bucket == null || type == null) continue;

            Collection<Identifier> biomes = d.getValidBiomes();
            if (biomes == null || biomes.isEmpty()) continue;

            for (Identifier biome : biomes) {
                if (biome == null) continue;
                idx.computeIfAbsent(biome, b -> new HashMap<>())
                        .computeIfAbsent(bucket, b -> new HashMap<>())
                        .computeIfAbsent(type, t -> new ArrayList<>())
                        .add(d);
            }
        }

        return new BasePools(idx);
    }

    private static void tryInvokeAutoLabel(SpawnDetail detail) {
        if (detail == null) return;
        try {
            Method m = detail.getClass().getMethod("autoLabel");
            m.setAccessible(true);
            m.invoke(detail);
        } catch (Throwable ignored) {
        }
    }
}
