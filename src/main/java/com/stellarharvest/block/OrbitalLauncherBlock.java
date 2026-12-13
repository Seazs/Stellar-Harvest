package com.stellarharvest.block;

import com.mojang.serialization.MapCodec;
import com.stellarharvest.block.entity.OrbitalLauncherBlockEntity;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class OrbitalLauncherBlock extends OwnedMachineBlock {
    public static final MapCodec<OrbitalLauncherBlock> CODEC = simpleCodec(OrbitalLauncherBlock::new);

    public OrbitalLauncherBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new OrbitalLauncherBlockEntity(pos, state);
    }

    protected BlockEntityType<? extends OrbitalLauncherBlockEntity> blockEntityType() {
        return ModBlockEntities.ORBITAL_LAUNCHER.get();
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || type != blockEntityType()) return null;
        return (lvl, pos, st, be) -> ((OrbitalLauncherBlockEntity) be).serverTick((ServerLevel) lvl);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof OrbitalLauncherBlockEntity launcher) {
            player.openMenu(launcher, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof OrbitalLauncherBlockEntity launcher) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), launcher.inventory().getStackInSlot(0));
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
