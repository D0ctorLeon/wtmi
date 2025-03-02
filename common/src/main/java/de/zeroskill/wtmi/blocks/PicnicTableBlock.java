package de.zeroskill.wtmi.blocks;

import com.mojang.serialization.MapCodec;
import de.zeroskill.wtmi.blockentities.PicnicTableBlockEntity;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

public class PicnicTableBlock extends WorkstationBlock {
    public static final DirectionProperty FACING;
    protected static final VoxelShape SHAPE;

    static {
        FACING = HorizontalFacingBlock.FACING;
        SHAPE = VoxelShapes.union(
                // Table Top
                VoxelShapes.cuboid(-16.0 / 16.0, 12.0 / 16.0, 0.0 / 16.0, 1.0, 14.0 / 16.0, 1.0),

                // Leg 1
                VoxelShapes.cuboid(-14.0 / 16.0, 0.0 / 16.0, 11.0 / 16.0, -12.0 / 16.0, 12.0 / 16.0, 14.0 / 16.0),

                // Leg 2
                VoxelShapes.cuboid(12.0 / 16.0, 0.0 / 16.0, 11.0 / 16.0, 14.0 / 16.0, 12.0 / 16.0, 14.0 / 16.0),

                // Leg 3
                VoxelShapes.cuboid(12.0 / 16.0, 0.0 / 16.0, 2.0 / 16.0, 14.0 / 16.0, 12.0 / 16.0, 5.0 / 16.0),

                // Leg 4
                VoxelShapes.cuboid(-14.0 / 16.0, 0.0 / 16.0, 2.0 / 16.0, -12.0 / 16.0, 12.0 / 16.0, 5.0 / 16.0)
        );
    }

    public PicnicTableBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState().with(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return null;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }


    @Override
    public BlockState getPlacementState(ItemPlacementContext context) {
        BlockPos placementPos = context.getBlockPos();
        World world = context.getWorld();
        Direction facing = context.getHorizontalPlayerFacing().getOpposite();

        // Calculate the position of the "second" block based on facing.
        BlockPos secondBlockPos = placementPos.offset(facing.rotateYCounterclockwise());

        // --- Check for obstructions ---
        boolean canPlace = world.getBlockState(placementPos).canReplace(context);

        // Check if the second block is replaceable (air, grass, etc.)
        if (!world.getBlockState(secondBlockPos).canReplace(context)) {
            canPlace = false;
        }

        // --- Final Placement ---
        if (canPlace) {
            return this.getDefaultState().with(FACING, facing);
        } else {
            return null; // Return null to prevent placement.
        }
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack itemStack) {
        super.onPlaced(world, pos, state, placer, itemStack); // Call super first

        if (!world.isClient) {
            Direction facing = state.get(FACING);
            BlockPos secondBlockPos = pos.offset(facing.rotateYCounterclockwise());
            BlockState secondBlockState = world.getBlockState(secondBlockPos); //Get state of other block

            // Place the SAME BlockState on the second block
            world.setBlockState(secondBlockPos, state, Block.NOTIFY_ALL);

            // NOW create and set the BlockEntity on the second block
            BlockEntity secondBlockEntity = this.createBlockEntity(secondBlockPos, state);
            if (secondBlockEntity != null) {
                world.addBlockEntity(secondBlockEntity);
            }
            if (this.createBlockEntity(pos,state) instanceof PicnicTableBlockEntity) {
                ((PicnicTableBlockEntity) Objects.requireNonNull(this.createBlockEntity(pos, state))).setCustomName(itemStack.getName());
            }
        }

    }
    @Override
    public BlockState rotate(BlockState state, BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(FACING)));
    }

    @Override
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new PicnicTableBlockEntity(pos, state);
    }

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (world.isClient) {
            return ActionResult.SUCCESS; // Client-side responsiveness
        }

        BlockEntity blockEntity = world.getBlockEntity(pos);
        Direction facing = state.get(FACING);
        BlockPos secondBlockPos = pos.offset(facing.rotateYCounterclockwise());
        BlockEntity secondBlockEntity = world.getBlockEntity(secondBlockPos);

        // Check if the clicked block is the main block entity.
        if (blockEntity instanceof PicnicTableBlockEntity picnicTableBlockEntity) {
            player.openHandledScreen(picnicTableBlockEntity);
            return ActionResult.CONSUME;
        }
        // Check if the clicked block is the "second" block of the table,
        else if (secondBlockEntity instanceof PicnicTableBlockEntity picnicTableBlockEntity)
        {
            player.openHandledScreen(picnicTableBlockEntity);
            return ActionResult.CONSUME;
        }

        return ActionResult.PASS; // Let other interactions happen
    }

    // Rotate shape based on facing direction
    private VoxelShape getRotatedShape(Direction direction) {
        return switch (direction) {
            case EAST -> rotateShape(90);
            case SOUTH -> rotateShape(180);
            case WEST -> rotateShape(270);
            default -> SHAPE;
        };
    }

    // Method to rotate the VoxelShape
    private VoxelShape rotateShape(int angle) {
        VoxelShape[] buffer = new VoxelShape[]{PicnicTableBlock.SHAPE, VoxelShapes.empty()};

        PicnicTableBlock.SHAPE.forEachBox((minX, minY, minZ, maxX, maxY, maxZ) -> {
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
    public VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        Direction facing = state.get(FACING);
        return getRotatedShape(facing);
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView view, BlockPos pos, ShapeContext context) {
        Direction facing = state.get(FACING);
        return getRotatedShape(facing);
    }

    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (!world.isClient) {

            Direction facing = state.get(FACING);
            BlockPos secondBlockPos = pos.offset(facing.rotateYCounterclockwise());
            BlockEntity blockEntity = world.getBlockEntity(pos);
            BlockEntity secondBlockEntity = world.getBlockEntity(secondBlockPos);

            //Clear main block
            if (blockEntity instanceof PicnicTableBlockEntity picnicTableBlockEntity) {
                // Drop all items in the inventory
                DefaultedList<ItemStack> inventory = picnicTableBlockEntity.getItems();
                for (ItemStack stack : inventory) {
                    if (!stack.isEmpty()) {
                        ItemScatterer.spawn(world, pos.getX(), pos.getY(), pos.getZ(), stack);
                    }
                }
                // Clear the inventory after dropping
                picnicTableBlockEntity.clear();
            }
            //Clear second block.
            if(secondBlockEntity instanceof  PicnicTableBlockEntity picnicTableBlockEntity)
            {
                picnicTableBlockEntity.clear();
            }

            // Remove the second block *after* handling the main block entity.
            if (world.getBlockState(secondBlockPos).getBlock() == this)
            {
                world.setBlockState(secondBlockPos, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
            }

        }
        super.onBreak(world, pos, state, player);
        return state;
    }
}