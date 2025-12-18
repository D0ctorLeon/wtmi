package de.zeroskill.wtmi.util;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.PersistentState;
import java.util.HashMap;
import java.util.UUID;

public class TableLimitManager extends PersistentState {
    private final HashMap<UUID, Integer> playerTableCounts = new HashMap<>();
    private static final int MAX_TABLES = 5; // Configurable limit

    public static TableLimitManager get(ServerWorld world) {
        return world.getPersistentStateManager().getOrCreate(
                new Type<>(TableLimitManager::new, TableLimitManager::createFromNbt, null),
                "wtmi_table_limits"
        );
    }

    public boolean canPlaceTable(UUID player) {
        return playerTableCounts.getOrDefault(player, 0) < MAX_TABLES;
    }

    public void addTable(UUID player) {
        playerTableCounts.put(player, playerTableCounts.getOrDefault(player, 0) + 1);
        markDirty();
    }

    public void removeTable(UUID player) {
        if (player == null) return;
        int count = playerTableCounts.getOrDefault(player, 0);
        if (count > 0) playerTableCounts.put(player, count - 1);
        markDirty();
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        NbtCompound tables = new NbtCompound();
        playerTableCounts.forEach((uuid, count) -> tables.putInt(uuid.toString(), count));
        nbt.put("Tables", tables);
        return nbt;
    }

    public static TableLimitManager createFromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        TableLimitManager state = new TableLimitManager();
        NbtCompound tables = nbt.getCompound("Tables");
        for (String key : tables.getKeys()) {
            state.playerTableCounts.put(UUID.fromString(key), tables.getInt(key));
        }
        return state;
    }
}