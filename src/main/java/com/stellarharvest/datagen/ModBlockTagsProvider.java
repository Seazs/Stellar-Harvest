package com.stellarharvest.datagen;

import com.stellarharvest.StellarHarvest;
import com.stellarharvest.registry.ModBlocks;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.tags.BlockTags;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

public class ModBlockTagsProvider extends BlockTagsProvider {
    public ModBlockTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup, ExistingFileHelper files) {
        super(output, lookup, StellarHarvest.MOD_ID, files);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(
                ModBlocks.ORBITAL_LAUNCHER.get(), ModBlocks.TARGETING_ARRAY.get(), ModBlocks.TARGETING_RELAY.get(), ModBlocks.ORBITAL_RECEIVER.get(), ModBlocks.FLEET_TERMINAL.get());
        ModBlocks.multiblockParts().forEach(b -> tag(BlockTags.MINEABLE_WITH_PICKAXE).add(b.get()));
    }
}
