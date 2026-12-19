package com.stellarharvest.block;

import com.mojang.serialization.MapCodec;
import com.stellarharvest.block.entity.TargetingArrayBlockEntity;
import com.stellarharvest.registry.ModBlockEntities;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Fourth machine: scans targeting beacons to find asteroids for the fleet. A holographic table alone; built into a
 * station ({@link #STATION}) it turns into a full controller block (the hologram moves to the station's roof).
 */
public class TargetingArrayBlock extends OwnedMachineBlock {
    public static final MapCodec<TargetingArrayBlock> CODEC = simpleCodec(TargetingArrayBlock::new);
    public static final BooleanProperty STATION = BooleanProperty.create("station");

    public TargetingArrayBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(STATION, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(STATION);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TargetingArrayBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || type != ModBlockEntities.TARGETING_ARRAY.get()) return null;
        return (lvl, pos, st, be) -> ((TargetingArrayBlockEntity) be).serverTick((ServerLevel) lvl);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof TargetingArrayBlockEntity array) {
            player.openMenu(array, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof TargetingArrayBlockEntity array) {
            for (int i = 0; i < array.inventory().getSlots(); i++) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), array.inventory().getStackInSlot(i));
            }
            array.releaseStation(level);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
