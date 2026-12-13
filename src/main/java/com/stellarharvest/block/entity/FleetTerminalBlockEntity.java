package com.stellarharvest.block.entity;

import com.stellarharvest.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** Gives access to its owner's fleet management screen. */
public class FleetTerminalBlockEntity extends OwnedBlockEntity {
    public FleetTerminalBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FLEET_TERMINAL.get(), pos, state);
    }
}
