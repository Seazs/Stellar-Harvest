package com.stellarharvest.datagen;

import com.stellarharvest.block.FleetTerminalBlock;
import com.stellarharvest.registry.ModBlocks;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.block.Block;

public class ModBlockLoot extends BlockLootSubProvider {
    public ModBlockLoot(HolderLookup.Provider registries) {
        super(Set.of(), FeatureFlags.REGISTRY.allFlags(), registries);
    }

    @Override
    protected void generate() {
        dropSelf(ModBlocks.ORBITAL_LAUNCHER.get());
        dropSelf(ModBlocks.TARGETING_ARRAY.get());
        dropSelf(ModBlocks.TARGETING_RELAY.get());
        dropSelf(ModBlocks.ORBITAL_RECEIVER.get());
        // only the lower half drops the console
        add(ModBlocks.FLEET_TERMINAL.get(), block -> createSinglePropConditionTable(block, FleetTerminalBlock.HALF, DoubleBlockHalf.LOWER));
        ModBlocks.multiblockParts().forEach(b -> dropSelf(b.get()));
    }

    @Override
    protected Iterable<Block> getKnownBlocks() {
        return ModBlocks.BLOCKS.getEntries().stream().map(Holder::value).map(b -> (Block) b)::iterator;
    }
}
