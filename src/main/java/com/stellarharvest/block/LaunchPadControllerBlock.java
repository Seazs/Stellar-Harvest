package com.stellarharvest.block;

import com.mojang.serialization.MapCodec;
import com.stellarharvest.block.entity.LaunchPadControllerBlockEntity;
import com.stellarharvest.block.entity.OrbitalLauncherBlockEntity;
import com.stellarharvest.registry.ModBlockEntities;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Controller of the launch pad: a launcher whose max drone tier comes from the pad's service tower. */
public class LaunchPadControllerBlock extends OrbitalLauncherBlock {
    public static final MapCodec<LaunchPadControllerBlock> CODEC = simpleCodec(LaunchPadControllerBlock::new);

    public LaunchPadControllerBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LaunchPadControllerBlockEntity(pos, state);
    }

    @Override
    protected BlockEntityType<? extends OrbitalLauncherBlockEntity> blockEntityType() {
        return ModBlockEntities.LAUNCH_PAD_CONTROLLER.get();
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof LaunchPadControllerBlockEntity pad) {
            pad.unlinkPorts();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
