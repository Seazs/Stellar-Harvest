package com.stellarharvest.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Mini-dish on a pole. Each one on its slot around a targeting array station (on two Dish Masts, under the open sky)
 * gives the array one more scan channel. No block entity: the array finds its relays and sets {@link #FORMED} on the
 * ones it counts; their model then keeps only the mount, and the array draws the dish, aimed with the others.
 */
public class TargetingRelayBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<TargetingRelayBlock> CODEC = simpleCodec(TargetingRelayBlock::new);
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(4, 0, 4, 12, 3, 12),
            Block.box(7, 3, 7, 9, 10, 9),
            Block.box(2, 9, 2, 14, 15, 14));
    private static final VoxelShape FORMED_SHAPE = Shapes.or(
            Block.box(5, 0, 5, 11, 2, 11),
            Block.box(7, 2, 7, 9, 9, 9));
    public static final BooleanProperty FORMED = BooleanProperty.create("formed");

    public TargetingRelayBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(FORMED, false));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, FORMED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FORMED) ? FORMED_SHAPE : SHAPE;
    }

    /** Sets whether the relay at {@code pos} is drawn by its array (no-op if it is not a relay). */
    public static void setFormed(Level level, BlockPos pos, boolean formed) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof TargetingRelayBlock && state.getValue(FORMED) != formed) {
            level.setBlock(pos, state.setValue(FORMED, formed), Block.UPDATE_ALL);
        }
    }
}
