package de.zeroskill.wtmi.init;

import de.zeroskill.wtmi.platform.RegistryHelper;
import net.minecraft.block.Block;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.world.poi.PointOfInterestType;
import net.minecraft.world.poi.PointOfInterestTypes;

import java.util.HashMap;
import java.util.function.Supplier;

import static de.zeroskill.wtmi.Wtmi.MOD_ID;

public class PointOfInterestTypesInit {
    public final static Supplier<PointOfInterestType> SANDWICH_BLOCK_POI;
    public final static Supplier<PointOfInterestType> ACACIA_SANDWICH_TABLE_POI;
    public final static Supplier<PointOfInterestType> BAMBOO_SANDWICH_TABLE_POI;
    public final static Supplier<PointOfInterestType> BIRCH_SANDWICH_TABLE_POI;
    public final static Supplier<PointOfInterestType> CHERRY_SANDWICH_TABLE_POI;
    public final static Supplier<PointOfInterestType> CRIMSON_SANDWICH_TABLE_POI;
    public final static Supplier<PointOfInterestType> DARK_OAK_SANDWICH_TABLE_POI;
    public final static Supplier<PointOfInterestType> JUNGLE_SANDWICH_TABLE_POI;
    public final static Supplier<PointOfInterestType> MANGROVE_SANDWICH_TABLE_POI;
    public final static Supplier<PointOfInterestType> OAK_SANDWICH_TABLE_POI;
    public final static Supplier<PointOfInterestType> SPRUCE_SANDWICH_TABLE_POI;
    public final static Supplier<PointOfInterestType> WARPED_SANDWICH_TABLE_POI;
    private static final HashMap<String, Supplier<PointOfInterestType>> REGISTERED_POINT_OF_INTEREST_TYPES;

    static {
        REGISTERED_POINT_OF_INTEREST_TYPES = new HashMap<>();


        SANDWICH_BLOCK_POI = registerPointOfInterest("sandwich_block", () -> new PointOfInterestType(PointOfInterestTypes.getStatesOfBlock(BlockInit.SANDWICH_BLOCK.get()), 1, 1));
        ACACIA_SANDWICH_TABLE_POI = registerPointOfInterest("picnic_table_acacia", () -> new PointOfInterestType(PointOfInterestTypes.getStatesOfBlock(BlockInit.ACACIA_SANDWICH_TABLE.get()), 1, 1));
        BAMBOO_SANDWICH_TABLE_POI = registerPointOfInterest("picnic_table_bamboo", () -> new PointOfInterestType(PointOfInterestTypes.getStatesOfBlock(BlockInit.BAMBOO_SANDWICH_TABLE.get()), 1, 1));
        BIRCH_SANDWICH_TABLE_POI = registerPointOfInterest("picnic_table_birch", () -> new PointOfInterestType(PointOfInterestTypes.getStatesOfBlock(BlockInit.BIRCH_SANDWICH_TABLE.get()), 1, 1));
        CHERRY_SANDWICH_TABLE_POI = registerPointOfInterest("picnic_table_cherry", () -> new PointOfInterestType(PointOfInterestTypes.getStatesOfBlock(BlockInit.CHERRY_SANDWICH_TABLE.get()), 1, 1));
        CRIMSON_SANDWICH_TABLE_POI = registerPointOfInterest("picnic_table_crimson", () -> new PointOfInterestType(PointOfInterestTypes.getStatesOfBlock(BlockInit.CRIMSON_SANDWICH_TABLE.get()), 1, 1));
        DARK_OAK_SANDWICH_TABLE_POI = registerPointOfInterest("picnic_table_dark_oak", () -> new PointOfInterestType(PointOfInterestTypes.getStatesOfBlock(BlockInit.DARK_OAK_SANDWICH_TABLE.get()), 1, 1));
        JUNGLE_SANDWICH_TABLE_POI = registerPointOfInterest("picnic_table_jungle", () -> new PointOfInterestType(PointOfInterestTypes.getStatesOfBlock(BlockInit.JUNGLE_SANDWICH_TABLE.get()), 1, 1));
        MANGROVE_SANDWICH_TABLE_POI = registerPointOfInterest("picnic_table_mangrove", () -> new PointOfInterestType(PointOfInterestTypes.getStatesOfBlock(BlockInit.MANGROVE_SANDWICH_TABLE.get()), 1, 1));
        OAK_SANDWICH_TABLE_POI = registerPointOfInterest("picnic_table_oak", () -> new PointOfInterestType(PointOfInterestTypes.getStatesOfBlock(BlockInit.OAK_SANDWICH_TABLE.get()), 1, 1));
        SPRUCE_SANDWICH_TABLE_POI = registerPointOfInterest("picnic_table_spruce", () -> new PointOfInterestType(PointOfInterestTypes.getStatesOfBlock(BlockInit.SPRUCE_SANDWICH_TABLE.get()), 1, 1));
        WARPED_SANDWICH_TABLE_POI = registerPointOfInterest("picnic_table_warped", () -> new PointOfInterestType(PointOfInterestTypes.getStatesOfBlock(BlockInit.WARPED_SANDWICH_TABLE.get()), 1, 1));
    }

    public static void init() {
    }

    public static void postInit() {
        fillMissingPointOfInterestMapValues();
    }

    private static Supplier<PointOfInterestType> registerPointOfInterest(String name, Supplier<PointOfInterestType> pointOfInterestType) {
        REGISTERED_POINT_OF_INTEREST_TYPES.put(name, pointOfInterestType);
        return RegistryHelper.registerPointOfInterestType(name, pointOfInterestType);
    }

    private static void fillMissingPointOfInterestMapValues() {
        REGISTERED_POINT_OF_INTEREST_TYPES.forEach((name, pointOfInterestType) -> fillMissingPointOfInterestMapValueForBlock(name, pointOfInterestType.get().blockStates().iterator().next().getBlock()));
    }

    private static void fillMissingPointOfInterestMapValueForBlock(String name, Block pointOfInterestBlock) {
        var blockStates = PointOfInterestTypes.getStatesOfBlock(pointOfInterestBlock);
        blockStates.forEach((state) -> PointOfInterestTypes.POI_STATES_TO_TYPE.put(state, Registries.POINT_OF_INTEREST_TYPE.getEntry(RegistryKey.of(RegistryKeys.POINT_OF_INTEREST_TYPE, Identifier.of(MOD_ID, name))).get()));
    }

}
