package com.stellarharvest.block;

import com.mojang.serialization.MapCodec;
import com.stellarharvest.block.entity.CaptureDishControllerBlockEntity;
import com.stellarharvest.registry.ModBlockEntities;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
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

/** Controller of the capture dish: a receiver that works once its dish is built. */
public class CaptureDishControllerBlock extends OrbitalReceiverBlock {
    public static final MapCodec<CaptureDishControllerBlock> CODEC = simpleCodec(CaptureDishControllerBlock::new);

    public CaptureDishControllerBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CaptureDishControllerBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return createTickerHelper(type, ModBlockEntities.CAPTURE_DISH_CONTROLLER.get(),
                (lvl, pos, st, be) -> be.serverTick((ServerLevel) lvl));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server && !player.isShiftKeyDown()
                && level.getBlockEntity(pos) instanceof CaptureDishControllerBlockEntity dish) {
            dish.recheck(server);
            if (!dish.shape().formed()) {
                player.sendSystemMessage(Component.translatable("message.stellarharvest.dish.not_formed")
                        .withStyle(ChatFormatting.RED));
            } else if (!dish.shape().sky()) {
                player.sendSystemMessage(Component.translatable("message.stellarharvest.dish.no_sky")
                        .withStyle(ChatFormatting.RED));
            }
        }
        return super.useWithoutItem(state, level, pos, player, hit);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof CaptureDishControllerBlockEntity dish) {
            dish.unlinkPorts();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
