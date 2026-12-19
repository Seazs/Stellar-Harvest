package com.stellarharvest.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/** Center of the launch pad; lights up while its controller is charging a launch. */
public class LaunchWellBlock extends StructureBlock {
    public LaunchWellBlock(Properties properties) {
        super(Part.WELL, properties);
        registerDefaultState(stateDefinition.any().setValue(OwnedMachineBlock.ACTIVE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(OwnedMachineBlock.ACTIVE);
    }
}
