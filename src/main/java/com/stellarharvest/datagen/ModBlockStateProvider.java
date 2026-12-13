package com.stellarharvest.datagen;

import com.stellarharvest.StellarHarvest;
import com.stellarharvest.registry.ModBlocks;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

public class ModBlockStateProvider extends BlockStateProvider {
    public ModBlockStateProvider(PackOutput output, ExistingFileHelper files) {
        super(output, StellarHarvest.MOD_ID, files);
    }

    @Override
    protected void registerStatesAndModels() {
        ModelFile launcher = models().cubeBottomTop("orbital_launcher",
                tex("orbital_launcher_side"), tex("machine_bottom"), tex("orbital_launcher_top"));
        simpleBlockWithItem(ModBlocks.ORBITAL_LAUNCHER.get(), launcher);

        ModelFile array = models().cubeBottomTop("targeting_array",
                tex("targeting_array_side"), tex("machine_bottom"), tex("targeting_array_top"));
        simpleBlockWithItem(ModBlocks.TARGETING_ARRAY.get(), array);

        ModelFile receiver = models().cubeBottomTop("orbital_receiver",
                tex("orbital_receiver_side"), tex("machine_bottom"), tex("orbital_receiver_top"));
        simpleBlockWithItem(ModBlocks.ORBITAL_RECEIVER.get(), receiver);

        ModelFile terminal = models().orientableWithBottom("fleet_terminal",
                tex("fleet_terminal_side"), tex("fleet_terminal_front"), tex("machine_bottom"), tex("fleet_terminal_top"));
        horizontalBlock(ModBlocks.FLEET_TERMINAL.get(), terminal);
        simpleBlockItem(ModBlocks.FLEET_TERMINAL.get(), terminal);
    }

    private static ResourceLocation tex(String name) {
        return StellarHarvest.id("block/" + name);
    }
}
