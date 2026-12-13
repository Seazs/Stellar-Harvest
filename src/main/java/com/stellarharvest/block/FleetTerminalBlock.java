package com.stellarharvest.block;

import com.mojang.serialization.MapCodec;
import com.stellarharvest.block.entity.FleetTerminalBlockEntity;
import com.stellarharvest.network.FleetSyncPayload;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.network.PacketDistributor;

public class FleetTerminalBlock extends OwnedMachineBlock {
    public static final MapCodec<FleetTerminalBlock> CODEC = simpleCodec(FleetTerminalBlock::new);
    public FleetTerminalBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FleetTerminalBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof FleetTerminalBlockEntity terminal) {
            PacketDistributor.sendToPlayer(serverPlayer, FleetSyncPayload.build(serverPlayer, terminal, true));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
