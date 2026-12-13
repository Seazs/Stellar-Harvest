package com.stellarharvest.block;

import com.stellarharvest.block.entity.OwnedBlockEntity;
import com.stellarharvest.orbit.Owners;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

/** Machine block whose block entity belongs to the player who placed it. */
public abstract class OwnedMachineBlock extends BaseEntityBlock {
    protected OwnedMachineBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && placer instanceof Player player
                && level.getBlockEntity(pos) instanceof OwnedBlockEntity owned) {
            owned.setOwner(Owners.ownerOf(player), player.getGameProfile().getName());
            onOwnerPlaced(level, pos, owned);
        }
    }

    protected void onOwnerPlaced(Level level, BlockPos pos, OwnedBlockEntity blockEntity) {}
}
