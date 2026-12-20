package de.zeroskill.wtmi.blocks;

import com.mojang.serialization.MapCodec;
import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.blockentities.PicnicTableBlockEntity;
import de.zeroskill.wtmi.enums.TablePart;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.*;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

public class PicnicTableBlock extends BlockWithEntity {

    public static final MapCodec<PicnicTableBlock> CODEC = createCodec(PicnicTableBlock::new);

    public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;
    public static final EnumProperty<TablePart> PART = EnumProperty.of("part", TablePart.class);
    public static final IntProperty PLAYER_COUNT = IntProperty.of("player_count", 0, 2);

    // Cache to store the calculated shapes for every direction
    private final Map<Direction, VoxelShape> leftShapes = new EnumMap<>(Direction.class);
    private final Map<Direction, VoxelShape> rightShapes = new EnumMap<>(Direction.class);

    public PicnicTableBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState()
                .with(FACING, Direction.NORTH)
                .with(PART, TablePart.LEFT)
                .with(PLAYER_COUNT, 0));

        // Calculate the shapes once when the game starts
        generateShapes();
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return CODEC;
    }

    @Override
    public BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART, PLAYER_COUNT);
    }

    /**
     * Calculates where the block should be placed.
     * Logic: We place the LEFT part. The RIGHT part must be to the Clockwise direction.
     */
    @Override
    public BlockState getPlacementState(ItemPlacementContext context) {
        Direction playerFacing = context.getHorizontalPlayerFacing().getOpposite();
        BlockPos pos = context.getBlockPos();
        World world = context.getWorld();

        // FIX: rotateYCounterClockwise statt rotateYClockwise
        // Damit landet der rechte Teil bei West-Facing auf Z+1 (169) statt Z-1 (167)
        Direction sideDirection = playerFacing.rotateYCounterclockwise();
        BlockPos otherPos = pos.offset(sideDirection);

        if (world.getBlockState(pos).canReplace(context) && world.getBlockState(otherPos).canReplace(context)) {
            return this.getDefaultState().with(FACING, playerFacing).with(PART, TablePart.LEFT);
        }
        return null;
    }

    /**
     * Logic for placing the second half (Right part)
     */
    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack itemStack) {
        super.onPlaced(world, pos, state, placer, itemStack);
        if (!world.isClient) {
            Direction facing = state.get(FACING);

            // FIX: Auch hier CounterClockwise nutzen, damit der Block an der richtigen Stelle erscheint
            BlockPos rightPartPos = pos.offset(facing.rotateYCounterclockwise());

            world.setBlockState(rightPartPos, state.with(PART, TablePart.RIGHT).with(PLAYER_COUNT, 0), Block.NOTIFY_ALL);

            if (world.getBlockEntity(pos) instanceof PicnicTableBlockEntity tableEntity) {
                if (itemStack.contains(DataComponentTypes.CUSTOM_NAME)) {
                    tableEntity.setCustomName(itemStack.getName());
                }
                if (placer instanceof PlayerEntity player) {
                    tableEntity.setOwner(player.getUuid());
                }
            }
        }
    }

    /**
     * Prevents Ghost Blocks. If one part is broken, break the other.
     */
    @Override
    public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState, WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        Direction facing = state.get(FACING);
        TablePart part = state.get(PART);

        Direction otherPartDirection;

        // FIX: Logik umgedreht
        if (part == TablePart.LEFT) {
            // Wenn ich LINKS bin, ist mein Partner jetzt GEGEN den Uhrzeigersinn (CCW)
            otherPartDirection = facing.rotateYCounterclockwise();
        } else {
            // Wenn ich RECHTS bin, ist mein Partner (Main) jetzt IM Uhrzeigersinn (CW)
            otherPartDirection = facing.rotateYClockwise();
        }

        if (direction == otherPartDirection) {
            if (!neighborState.isOf(this) || neighborState.get(PART) == part || neighborState.get(FACING) != facing) {
                return Blocks.AIR.getDefaultState();
            }
        }

        return super.getStateForNeighborUpdate(state, direction, neighborState, world, pos, neighborPos);
    }

    /**
     * Drops items only when the main part is broken.
     */
    @Override
    public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.isOf(newState.getBlock())) {
            // Only drop items if this was the LEFT (Main) part
            if (state.get(PART) == TablePart.LEFT) {
                BlockEntity blockEntity = world.getBlockEntity(pos);
                if (blockEntity instanceof PicnicTableBlockEntity tableEntity) {
                    ItemScatterer.spawn(world, pos, tableEntity.getItems());
                    tableEntity.clear();
                    world.updateComparators(pos, this);
                }
            }
            // If it was the Right part, we do nothing (the NeighborUpdate will kill the Left part, which drops items)

            super.onStateReplaced(state, world, pos, newState, moved);
        }
    }

    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (!world.isClient) {
            TablePart part = state.get(PART);
            Direction facing = state.get(FACING);
            Direction dirToOther = (part == TablePart.LEFT) ? facing.rotateYCounterclockwise() : facing.rotateYClockwise();
            BlockPos otherPos = pos.offset(dirToOther);
            BlockState otherState = world.getBlockState(otherPos);

            if (otherState.isOf(this) && otherState.get(PART) != part) {
                if (player.isCreative()) {
                    world.setBlockState(otherPos, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL | Block.SKIP_DROPS);
                } else if (part == TablePart.RIGHT) {
                    // Loot tables only drop on part=left to avoid explosion double-drops,
                    // so breaking the RIGHT half in Survival explicitly drops the LEFT half cleanly.
                    Block.dropStacks(otherState, world, otherPos, world.getBlockEntity(otherPos), player, player.getMainHandStack());
                    world.setBlockState(otherPos, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL | Block.SKIP_DROPS);
                }
            }
        }
        return super.onBreak(world, pos, state, player);
    }

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (world.isClient) return ActionResult.SUCCESS;

        if (state.get(PART) == TablePart.RIGHT) {
            // FIX: Wenn wir RECHTS sind, liegt der Hauptblock (LINKS) jetzt IM Uhrzeigersinn (Clockwise)
            Direction dirToMain = state.get(FACING).rotateYClockwise();

            BlockPos mainPos = pos.offset(dirToMain);
            BlockState mainState = world.getBlockState(mainPos);
            if (mainState.isOf(this)) {
                return this.onUse(mainState, world, mainPos, player, hit);
            }
            return ActionResult.PASS;
        }

        if (world.getBlockEntity(pos) instanceof PicnicTableBlockEntity blockEntity) {
            player.openHandledScreen(blockEntity);
            return ActionResult.SUCCESS;
        }
        return ActionResult.PASS;
    }

    /* ---------------- VOXEL SHAPE LOGIC ---------------- */

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        Direction facing = state.get(FACING);
        return (state.get(PART) == TablePart.LEFT) ? leftShapes.get(facing) : rightShapes.get(facing);
    }

    private void generateShapes() {
        // --- LEFT PART SHAPES (Filtered from JSON) ---
        // Coordinates: x, y, z divided by 16.0
        VoxelShape leftBase = VoxelShapes.union(
                // Table Top (Based on "table1": 0, 12, 1 to 16, 14, 16)
                VoxelShapes.cuboid(0.0, 12.0/16.0, 1.0/16.0, 1.0, 14.0/16.0, 1.0),

                // Leg Back (Based on "LEG2": 12, 0, 12 to 14, 12, 14)
                VoxelShapes.cuboid(12.0/16.0, 0.0, 12.0/16.0, 14.0/16.0, 12.0/16.0, 14.0/16.0),

                // Leg Front (Based on "LEG3": 12, 0, 3 to 14, 12, 5)
                VoxelShapes.cuboid(12.0/16.0, 0.0, 3.0/16.0, 14.0/16.0, 12.0/16.0, 5.0/16.0)
        );

        // --- RIGHT PART SHAPES (Filtered from JSON) ---
        VoxelShape rightBase = VoxelShapes.union(
                // Table Top (Based on "table2": 0, 12, 1 to 16, 14, 16)
                VoxelShapes.cuboid(0.0, 12.0/16.0, 1.0/16.0, 1.0, 14.0/16.0, 1.0),

                // Leg Back (Based on "LEG1": 2, 0, 12 to 4, 12, 14)
                VoxelShapes.cuboid(2.0/16.0, 0.0, 12.0/16.0, 4.0/16.0, 12.0/16.0, 14.0/16.0),

                // Leg Front (Based on "LEG4": 2, 0, 3 to 4, 12, 5)
                VoxelShapes.cuboid(2.0/16.0, 0.0, 3.0/16.0, 4.0/16.0, 12.0/16.0, 5.0/16.0)
        );

        // Register rotations (North, East, South, West)
        registerRotatedShapes(leftBase, leftShapes);
        registerRotatedShapes(rightBase, rightShapes);
    }

    private void registerRotatedShapes(VoxelShape baseShape, Map<Direction, VoxelShape> map) {
        map.put(Direction.NORTH, baseShape);
        map.put(Direction.EAST, rotateShape(baseShape, 1));
        map.put(Direction.SOUTH, rotateShape(baseShape, 2));
        map.put(Direction.WEST, rotateShape(baseShape, 3));
    }

    // Mathematical rotation for exact VoxelShape caching
    private VoxelShape rotateShape(VoxelShape shape, int times) {
        VoxelShape[] buffer = new VoxelShape[]{shape, VoxelShapes.empty()};
        for (int i = 0; i < times; i++) {
            buffer[1] = VoxelShapes.empty();
            buffer[0].forEachBox((minX, minY, minZ, maxX, maxY, maxZ) -> buffer[1] = VoxelShapes.union(buffer[1],
                    VoxelShapes.cuboid(1 - maxZ, minY, minX, 1 - minZ, maxY, maxX)));
            buffer[0] = buffer[1];
        }
        return buffer[0];
    }

    @Nullable
    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return state.get(PART) == TablePart.LEFT ? new PicnicTableBlockEntity(pos, state) : null;
    }
}