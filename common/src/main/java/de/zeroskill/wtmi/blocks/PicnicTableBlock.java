package de.zeroskill.wtmi.blocks;

import com.mojang.serialization.MapCodec;
import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.blockentities.PicnicTableBlockEntity;
import de.zeroskill.wtmi.enums.TablePart;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.IntProperty;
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

import java.util.Objects;

public class PicnicTableBlock extends BlockWithEntity {

    public static final DirectionProperty FACING = HorizontalFacingBlock.FACING;
    public static final EnumProperty<TablePart> PART = EnumProperty.of("part", TablePart.class);
    public static final IntProperty PLAYER_COUNT = IntProperty.of("player_count", 0, 2);

    protected static final VoxelShape SHAPE_LEFT;
    protected static final VoxelShape SHAPE_RIGHT;

    static {
        SHAPE_LEFT = VoxelShapes.union(
                // LEG2
                VoxelShapes.cuboid(12.0 / 16.0, 0.0, 12.0 / 16.0, 14.0 / 16.0, 12.0 / 16.0, 14.0 / 16.0),
                // LEG3
                VoxelShapes.cuboid(12.0 / 16.0, 0.0, 3.0 / 16.0, 14.0 / 16.0, 12.0 / 16.0, 5.0 / 16.0),
                // table1
                VoxelShapes.cuboid(0.0, 12.0 / 16.0, 1.0 / 16.0, 1.0, 14.0 / 16.0, 1.0),
                // longtablepane1
                VoxelShapes.cuboid(0.0, 10.0 / 16.0, 4.0 / 16.0, 12.0 / 16.0, 12.0 / 16.0, 4.0 / 16.0),
                // longtablepane2
                VoxelShapes.cuboid(0.0, 10.0 / 16.0, 13.0 / 16.0, 12.0 / 16.0, 12.0 / 16.0, 13.0 / 16.0),
                // longclothpane2
                VoxelShapes.cuboid(0.0, 12.0 / 16.0, 0.99 / 16.0, 1.0, 14.25 / 16.0, 0.99 / 16.0),
                // longclothpane3
                VoxelShapes.cuboid(0.0, 12.0 / 16.0, 16.01 / 16.0, 1.0, 14.25 / 16.0, 16.01 / 16.0),
                // tablecloth
                VoxelShapes.cuboid(0.0, 14.0 / 16.0, 1.0 / 16.0, 1.0, 14.25 / 16.0, 1.0),
                // shortableclothpane2
                VoxelShapes.cuboid(16.01 / 16.0, 12.0 / 16.0, 1.0 / 16.0, 16.01 / 16.0, 14.25 / 16.0, 1.0),
                // shortablepane2
                VoxelShapes.cuboid(13.0 / 16.0, 10.0 / 16.0, 3.0 / 16.0, 13.0 / 16.0, 12.0 / 16.0, 12.0 / 16.0)
        );

        SHAPE_RIGHT = VoxelShapes.union(
                // tablecloth
                VoxelShapes.cuboid(0.0 / 16.0, 14.0 / 16.0, 1.0 / 16.0, 1.0, 14.25 / 16.0, 1.0),
                // longclothpane4
                VoxelShapes.cuboid(0.0 / 16.0, 12.0 / 16.0, 16.01 / 16.0, 1.0, 14.25 / 16.0, 16.01 / 16.0),
                // longclothpane3
                VoxelShapes.cuboid(0.0 / 16.0, 12.0 / 16.0, 0.99 / 16.0, 1.0, 14.25 / 16.0, 0.99 / 16.0),
                // shortableclothpane1
                VoxelShapes.cuboid(-0.01 / 16.0, 12.0 / 16.0, 1.0 / 16.0, -0.01 / 16.0, 14.25 / 16.0, 1.0),
                // table2
                VoxelShapes.cuboid(0.0 / 16.0, 12.0 / 16.0, 1.0 / 16.0, 1.0, 14.0 / 16.0, 1.0),
                // LEG1
                VoxelShapes.cuboid(2.0 / 16.0, 0.0 / 16.0, 12.0 / 16.0, 4.0 / 16.0, 12.0 / 16.0, 14.0 / 16.0),
                // shortablepane1
                VoxelShapes.cuboid(3.0 / 16.0, 10.0 / 16.0, 3.0 / 16.0, 3.0 / 16.0, 12.0 / 16.0, 12.0 / 16.0),
                // LEG4
                VoxelShapes.cuboid(2.0 / 16.0, 0.0 / 16.0, 3.0 / 16.0, 4.0 / 16.0, 12.0 / 16.0, 5.0 / 16.0),
                // longtablepane3
                VoxelShapes.cuboid(4.0 / 16.0, 10.0 / 16.0, 13.0 / 16.0, 1.0, 12.0 / 16.0, 13.0 / 16.0),
                // longtablepane2
                VoxelShapes.cuboid(4.0 / 16.0, 10.0 / 16.0, 4.0 / 16.0, 1.0, 12.0 / 16.0, 4.0 / 16.0)
        );
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return null;
    }
    public PicnicTableBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState()
                .with(FACING, Direction.NORTH)
                .with(PART, TablePart.LEFT)
                .with(PLAYER_COUNT, 0));
    }

    @Override
    public BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART, PLAYER_COUNT);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext context) {
        Direction direction = context.getHorizontalPlayerFacing().getOpposite();
        BlockPos blockPos = context.getBlockPos();
        //Correct offset
        BlockPos otherBlockPos = blockPos.offset(TablePart.LEFT.getDirection(direction));
        World world = context.getWorld();

        if (world.getBlockState(blockPos).canReplace(context) && world.getBlockState(otherBlockPos).canReplace(context)) {
            return this.getDefaultState().with(FACING, direction).with(PART, TablePart.LEFT);
        }
        return null;
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack itemStack) {
        super.onPlaced(world, pos, state, placer, itemStack);
        if (!world.isClient) {
            Direction facing = state.get(FACING);
            //Place right part
            BlockPos otherBlockPos = pos.offset(TablePart.LEFT.getDirection(facing));
            world.setBlockState(otherBlockPos, state.with(PART, TablePart.RIGHT).with(PLAYER_COUNT, 0), Block.NOTIFY_ALL);
            world.addBlockEntity(Objects.requireNonNull(this.createBlockEntity(otherBlockPos, world.getBlockState(otherBlockPos))));

            // Set the custom name of main block
            if (this.createBlockEntity(pos,state) instanceof PicnicTableBlockEntity) {
                ((PicnicTableBlockEntity) Objects.requireNonNull(this.createBlockEntity(pos, state))).setCustomName(itemStack.getName());
            }
        }
    }

    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (!world.isClient) {
            TablePart part = state.get(PART);
            Direction facing = state.get(FACING);
            BlockPos otherBlockPos = pos.offset(part.getDirection(facing));

            PicnicTableBlockEntity blockEntity = getBlockEntity(world, pos, state); // Use getBlockEntity

            if (blockEntity != null) { // Null check here too
                DefaultedList<ItemStack> inventory = blockEntity.getItems(); // Access through the master entity
                for (ItemStack stack : inventory) {
                    if (!stack.isEmpty()) {
                        ItemScatterer.spawn(world, pos.getX(), pos.getY(), pos.getZ(), stack);
                    }
                }
                blockEntity.clear(); // Clear through the master entity
            }

            BlockState otherBlockState = world.getBlockState(otherBlockPos);
            if (otherBlockState.getBlock() == this) {
                world.setBlockState(otherBlockPos, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
            }
        }
        return super.onBreak(world, pos, state, player);
    }

    @Override
    public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState, WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        TablePart part = state.get(PART);
        Direction facing = state.get(FACING);

        Direction expectedDirection = part.getDirection(facing);

        if (direction == expectedDirection) {
            if (!(neighborState.getBlock() == this && neighborState.get(PART) != part)) {
                return Blocks.AIR.getDefaultState();
            }
        }

        return super.getStateForNeighborUpdate(state, direction, neighborState, world, pos, neighborPos);
    }

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (world.isClient) {
            return ActionResult.SUCCESS;
        }

        PicnicTableBlockEntity blockEntity = getBlockEntity(world, pos, state); // Use the new method
        if (blockEntity != null) { // Important null check!
            int currentPlayers = state.get(PLAYER_COUNT);
            if (currentPlayers < 2) {
                world.setBlockState(pos, state.with(PLAYER_COUNT, currentPlayers + 1), Block.NOTIFY_ALL);
            }

            player.openHandledScreen(blockEntity);
            return ActionResult.CONSUME;
        }

        return ActionResult.PASS;
    }

    public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.isOf(newState.getBlock())) {
            int currentPlayers = state.get(PLAYER_COUNT);
            if (currentPlayers > 0) {
                world.setBlockState(pos, state.with(PLAYER_COUNT, currentPlayers - 1), Block.NOTIFY_ALL);
            }
        }

        super.onStateReplaced(state, world, pos, newState, moved);
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        Direction facing = state.get(FACING);
        TablePart part = state.get(PART);
        return getRotatedShape(facing, part);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        Direction facing = state.get(FACING);
        TablePart part = state.get(PART);
        return getRotatedShape(facing, part);
    }
    @Override
    public VoxelShape getRaycastShape(BlockState state, BlockView world, BlockPos pos)
    {
        return VoxelShapes.empty();
    }

    private VoxelShape getRotatedShape(Direction direction, TablePart part) {
        VoxelShape baseShape = (part == TablePart.LEFT) ? SHAPE_LEFT : SHAPE_RIGHT;
        return switch (direction) {
            case EAST -> rotateShape(baseShape,90);
            case SOUTH -> rotateShape(baseShape,180);
            case WEST -> rotateShape(baseShape,270);
            default -> baseShape;
        };
    }

    private VoxelShape rotateShape(VoxelShape shape,int angle) {
        VoxelShape[] buffer = new VoxelShape[]{shape, VoxelShapes.empty()};

        shape.forEachBox((minX, minY, minZ, maxX, maxY, maxZ) -> {
            switch (angle) {
                case 90 -> buffer[1] = VoxelShapes.union(buffer[1], VoxelShapes.cuboid(
                        1 - maxZ, minY, minX,
                        1 - minZ, maxY, maxX
                ));
                case 180 -> buffer[1] = VoxelShapes.union(buffer[1], VoxelShapes.cuboid(
                        1 - maxX, minY, 1 - maxZ,
                        1 - minX, maxY, 1 - minZ
                ));
                case 270 -> buffer[1] = VoxelShapes.union(buffer[1], VoxelShapes.cuboid(
                        minZ, minY, 1 - maxX,
                        maxZ, maxY, 1 - minX
                ));
                default -> buffer[1] = VoxelShapes.union(buffer[1], VoxelShapes.cuboid(
                        minX, minY, minZ,
                        maxX, maxY, maxZ
                ));
            }
        });

        return buffer[1];
    }

    @Override
    public BlockState rotate(BlockState state, BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, BlockMirror mirror) {
        BlockState rotatedState = state.rotate(mirror.getRotation(state.get(FACING)));
        return rotatedState.with(PART, state.get(PART) == TablePart.LEFT ? TablePart.RIGHT : TablePart.LEFT);
    }

    @Nullable
    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new PicnicTableBlockEntity(pos, state);
    }
    private PicnicTableBlockEntity getBlockEntity(World world, BlockPos pos, BlockState state) {
        if (state.getBlock() != this) {
            return null; // Not our block, so no entity
        }

        TablePart part = state.get(PART);
        Direction facing = state.get(FACING);
        BlockPos otherBlockPos;
        BlockEntity blockEntity;

        if(part == TablePart.RIGHT) {
            otherBlockPos = pos.offset(part.getDirection(facing));
            blockEntity = world.getBlockEntity(otherBlockPos);
        } else {
            blockEntity = world.getBlockEntity(pos);
        }

        if (blockEntity instanceof PicnicTableBlockEntity) {
            return (PicnicTableBlockEntity) blockEntity;
        }
        return null; // No valid PicnicTableBlockEntity
    }
}