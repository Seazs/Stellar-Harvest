package com.stellarharvest.datagen;

import com.stellarharvest.block.OwnedMachineBlock;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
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
        machine(ModBlocks.ORBITAL_LAUNCHER.get(), "orbital_launcher", true, true);
        machine(ModBlocks.TARGETING_ARRAY.get(), "targeting_array", true, true);
        machine(ModBlocks.ORBITAL_RECEIVER.get(), "orbital_receiver", true, true);
        machine(ModBlocks.FLEET_TERMINAL.get(), "fleet_terminal", false, false);
    }

    /** Horizontal machine: front faces the player; front (and top) switch to their _on textures while active. */
    private void machine(Block block, String name, boolean activeFront, boolean activeTop) {
        ModelFile idle = models().orientableWithBottom(name,
                tex(name + "_side"), tex(name + "_front"), tex("machine_bottom"), tex(name + "_top"));
        ModelFile active = activeFront || activeTop
                ? models().orientableWithBottom(name + "_on", tex(name + "_side"),
                        tex(name + (activeFront ? "_front_on" : "_front")), tex("machine_bottom"),
                        tex(name + (activeTop ? "_top_on" : "_top")))
                : idle;
        getVariantBuilder(block).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(state.getValue(OwnedMachineBlock.ACTIVE) ? active : idle)
                .rotationY(((int) state.getValue(OwnedMachineBlock.FACING).toYRot() + 180) % 360)
                .build());
        simpleBlockItem(block, idle);
    }

    private static ResourceLocation tex(String name) {
        return StellarHarvest.id("block/" + name);
    }
}
