package com.stellarharvest.block;

import com.mojang.serialization.MapCodec;
import com.stellarharvest.block.entity.OrbitalLauncherBlockEntity;
import com.stellarharvest.block.entity.TargetingArrayBlockEntity;
import com.stellarharvest.registry.ModBlockEntities;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Fourth machine: consumes targeting beacons to unlock asteroids and raise their robot capacity. */
public class TargetingArrayBlock extends OrbitalLauncherBlock {
    public static final MapCodec<TargetingArrayBlock> CODEC = simpleCodec(TargetingArrayBlock::new);

    public TargetingArrayBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected BlockEntityType<? extends OrbitalLauncherBlockEntity> blockEntityType() {
        return ModBlockEntities.TARGETING_ARRAY.get();
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TargetingArrayBlockEntity(pos, state);
    }
}
