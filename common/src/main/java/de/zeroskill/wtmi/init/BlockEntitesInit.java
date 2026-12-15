package de.zeroskill.wtmi.init;


import de.zeroskill.wtmi.blockentities.PicnicTableBlockEntity;
import de.zeroskill.wtmi.platform.RegistryHelper;
import net.minecraft.block.entity.BlockEntityType;

import java.util.function.Supplier;


public class BlockEntitesInit {
    public static void init() {
    }

    public static final Supplier<BlockEntityType<PicnicTableBlockEntity>> SANDWICH_TABLE_BLOCK_ENTITY = RegistryHelper.registerBlockEntity("picnic_table_block_entity", () -> BlockEntityType.Builder.create(PicnicTableBlockEntity::new,
                    BlockInit.SANDWICH_BLOCK.get(),
                    BlockInit.ACACIA_SANDWICH_TABLE.get(),
                    BlockInit.BAMBOO_SANDWICH_TABLE.get(),
                    BlockInit.BIRCH_SANDWICH_TABLE.get(),
                    BlockInit.CHERRY_SANDWICH_TABLE.get(),
                    BlockInit.CRIMSON_SANDWICH_TABLE.get(),
                    BlockInit.DARK_OAK_SANDWICH_TABLE.get(),
                    BlockInit.JUNGLE_SANDWICH_TABLE.get(),
                    BlockInit.MANGROVE_SANDWICH_TABLE.get(),
                    BlockInit.OAK_SANDWICH_TABLE.get(),
                    BlockInit.SPRUCE_SANDWICH_TABLE.get(),
                    BlockInit.WARPED_SANDWICH_TABLE.get()
            ).build(null)
    );
}
