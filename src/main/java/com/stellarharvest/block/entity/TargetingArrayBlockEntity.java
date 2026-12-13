package com.stellarharvest.block.entity;

import com.stellarharvest.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Installs targeting beacons: charges FE per beacon (cost by asteroid tier), then consumes it. The first beacon of
 * an asteroid unlocks it, each beacon raises how many robots that asteroid can hold.
 */
public class TargetingArrayBlockEntity extends OrbitalLauncherBlockEntity {
    public TargetingArrayBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TARGETING_ARRAY.get(), pos, state);
    }

    @Override
    public boolean accepts(ItemStack stack) {
        return isBeacon(stack);
    }

    @Override
    protected boolean isBeaconArray() {
        return true;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.stellarharvest.targeting_array");
    }
}
