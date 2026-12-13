package com.stellarharvest.block;

import com.mojang.serialization.MapCodec;
import com.stellarharvest.block.entity.OrbitalReceiverBlockEntity;
import com.stellarharvest.block.entity.OwnedBlockEntity;
import com.stellarharvest.orbit.Fleet;
import com.stellarharvest.orbit.OrbitalData;
import com.stellarharvest.orbit.Owners;
import com.stellarharvest.registry.ModBlockEntities;
import com.stellarharvest.util.Format;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class OrbitalReceiverBlock extends OwnedMachineBlock {
    public static final MapCodec<OrbitalReceiverBlock> CODEC = simpleCodec(OrbitalReceiverBlock::new);

    public OrbitalReceiverBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new OrbitalReceiverBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return createTickerHelper(type, ModBlockEntities.ORBITAL_RECEIVER.get(),
                (lvl, pos, st, be) -> be.serverTick((ServerLevel) lvl));
    }

    /** The newest receiver becomes the owner's active one. */
    @Override
    protected void onOwnerPlaced(Level level, BlockPos pos, OwnedBlockEntity blockEntity) {
        if (level instanceof ServerLevel server && blockEntity.owner() != null) {
            OrbitalData data = OrbitalData.get(server.getServer());
            data.fleet(blockEntity.owner()).setReceiver(GlobalPos.of(level.dimension(), pos));
            data.setDirty();
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel server
                && level.getBlockEntity(pos) instanceof OrbitalReceiverBlockEntity receiver && receiver.owner() != null) {
            OrbitalData data = OrbitalData.get(server.getServer());
            Fleet fleet = data.fleet(receiver.owner());
            if (GlobalPos.of(level.dimension(), pos).equals(fleet.receiver())) {
                fleet.setReceiver(null);
                data.setDirty();
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof OrbitalReceiverBlockEntity receiver) {
            // Sneak-use by the owner makes this receiver the active one.
            if (player.isShiftKeyDown() && receiver.owner() != null && Owners.canManage(player, receiver.owner())) {
                onOwnerPlaced(level, pos, receiver);
                player.displayClientMessage(Component.translatable("message.stellarharvest.receiver.activated")
                        .withStyle(ChatFormatting.GREEN), true);
                return InteractionResult.SUCCESS;
            }
            boolean active = receiver.owner() != null && GlobalPos.of(level.dimension(), pos)
                    .equals(OrbitalData.get(server.getServer()).fleet(receiver.owner()).receiver());
            player.sendSystemMessage(Component.translatable(active
                    ? "message.stellarharvest.receiver.active" : "message.stellarharvest.receiver.inactive",
                    receiver.ownerName()).withStyle(active ? ChatFormatting.GREEN : ChatFormatting.RED));
            player.sendSystemMessage(Component.translatable("message.stellarharvest.receiver.energy",
                    Format.compact(receiver.energy().getEnergyStored()), Format.compact(receiver.energy().getMaxEnergyStored())));
            player.sendSystemMessage(Component.translatable("message.stellarharvest.receiver.buffer",
                    Format.compact(receiver.bufferedTotal())));
            double total = receiver.lastRates().values().stream().mapToDouble(Double::doubleValue).sum();
            player.sendSystemMessage(Component.translatable("message.stellarharvest.receiver.rate", Format.rate(total)));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
