package com.stellarharvest.registry;

import com.stellarharvest.StellarHarvest;
import com.stellarharvest.block.FleetTerminalBlock;
import com.stellarharvest.block.OrbitalLauncherBlock;
import com.stellarharvest.block.OrbitalReceiverBlock;
import com.stellarharvest.block.TargetingArrayBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(StellarHarvest.MOD_ID);

    public static final DeferredBlock<OrbitalLauncherBlock> ORBITAL_LAUNCHER =
            BLOCKS.register("orbital_launcher", () -> new OrbitalLauncherBlock(machine()));
    public static final DeferredBlock<OrbitalReceiverBlock> ORBITAL_RECEIVER =
            BLOCKS.register("orbital_receiver", () -> new OrbitalReceiverBlock(machine()));
    public static final DeferredBlock<TargetingArrayBlock> TARGETING_ARRAY =
            BLOCKS.register("targeting_array", () -> new TargetingArrayBlock(machine()));
    public static final DeferredBlock<FleetTerminalBlock> FLEET_TERMINAL =
            BLOCKS.register("fleet_terminal", () -> new FleetTerminalBlock(machine()));

    private ModBlocks() {}

    private static BlockBehaviour.Properties machine() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(3.5f, 6.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.METAL);
    }
}
