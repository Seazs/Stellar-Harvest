package com.stellarharvest.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Dish panel, mast or focus of a capture dish. Once the dish is formed its controller sets {@link #FORMED}: the
 * block stops rendering (the controller draws the tilted, turning dish instead). Its shape then follows the drawn
 * antenna as far as blocks can: the center panel and the masts, where the yoke and the cabin stand, stay full
 * blocks; the other panels and the focus, where the dish only sweeps by, become empty (no collision, no outline).
 */
public class DishPartBlock extends StructureBlock {
    public static final BooleanProperty FORMED = BooleanProperty.create("formed");

    private final VoxelShape shape;

    public DishPartBlock(Part part, VoxelShape shape, Properties properties) {
        // dynamic: the formed center panel's shape depends on the block above, so it must not be cached per state
        super(part, properties.dynamicShape());
        this.shape = shape;
        registerDefaultState(stateDefinition.any().setValue(FORMED, false));
    }

    public DishPartBlock(Part part, Properties properties) {
        this(part, Shapes.block(), properties);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FORMED);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return state.getValue(FORMED) ? RenderShape.INVISIBLE : RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (!state.getValue(FORMED)) return shape;
        return switch (part()) {
            case DISH_MAST -> Shapes.block();
            // the center panel carries the masts: it is the yoke's foot
            case DISH_PANEL -> is(level.getBlockState(pos.above()), Part.DISH_MAST) ? Shapes.block() : Shapes.empty();
            default -> Shapes.empty();
        };
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(FORMED) ? Shapes.empty() : super.getOcclusionShape(state, level, pos);
    }
}
