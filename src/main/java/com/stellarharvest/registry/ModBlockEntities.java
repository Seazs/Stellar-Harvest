package com.stellarharvest.registry;

import com.stellarharvest.StellarHarvest;
import com.stellarharvest.block.entity.CaptureDishControllerBlockEntity;
import com.stellarharvest.block.entity.FleetTerminalBlockEntity;
import com.stellarharvest.block.entity.LaunchPadControllerBlockEntity;
import com.stellarharvest.block.entity.PortBlockEntity;
import com.stellarharvest.block.entity.OrbitalLauncherBlockEntity;
import com.stellarharvest.block.entity.OrbitalReceiverBlockEntity;
import com.stellarharvest.block.entity.TargetingArrayBlockEntity;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, StellarHarvest.MOD_ID);

    @SuppressWarnings("DataFlowIssue")
    public static final Supplier<BlockEntityType<OrbitalLauncherBlockEntity>> ORBITAL_LAUNCHER =
            BLOCK_ENTITIES.register("orbital_launcher", () -> BlockEntityType.Builder
                    .of(OrbitalLauncherBlockEntity::new, ModBlocks.ORBITAL_LAUNCHER.get()).build(null));
    @SuppressWarnings("DataFlowIssue")
    public static final Supplier<BlockEntityType<OrbitalReceiverBlockEntity>> ORBITAL_RECEIVER =
            BLOCK_ENTITIES.register("orbital_receiver", () -> BlockEntityType.Builder
                    .of(OrbitalReceiverBlockEntity::new, ModBlocks.ORBITAL_RECEIVER.get()).build(null));
    @SuppressWarnings("DataFlowIssue")
    public static final Supplier<BlockEntityType<TargetingArrayBlockEntity>> TARGETING_ARRAY =
            BLOCK_ENTITIES.register("targeting_array", () -> BlockEntityType.Builder
                    .of(TargetingArrayBlockEntity::new, ModBlocks.TARGETING_ARRAY.get()).build(null));
    @SuppressWarnings("DataFlowIssue")
    public static final Supplier<BlockEntityType<FleetTerminalBlockEntity>> FLEET_TERMINAL =
            BLOCK_ENTITIES.register("fleet_terminal", () -> BlockEntityType.Builder
                    .of(FleetTerminalBlockEntity::new, ModBlocks.FLEET_TERMINAL.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final Supplier<BlockEntityType<LaunchPadControllerBlockEntity>> LAUNCH_PAD_CONTROLLER =
            BLOCK_ENTITIES.register("launch_pad_controller", () -> BlockEntityType.Builder
                    .of(LaunchPadControllerBlockEntity::new, ModBlocks.LAUNCH_PAD_CONTROLLER.get()).build(null));
    @SuppressWarnings("DataFlowIssue")
    public static final Supplier<BlockEntityType<CaptureDishControllerBlockEntity>> CAPTURE_DISH_CONTROLLER =
            BLOCK_ENTITIES.register("capture_dish_controller", () -> BlockEntityType.Builder
                    .of(CaptureDishControllerBlockEntity::new, ModBlocks.CAPTURE_DISH_CONTROLLER.get()).build(null));
    @SuppressWarnings("DataFlowIssue")
    public static final Supplier<BlockEntityType<PortBlockEntity>> PORT =
            BLOCK_ENTITIES.register("port", () -> BlockEntityType.Builder
                    .of(PortBlockEntity::new, ModBlocks.ENERGY_PORT.get(), ModBlocks.ITEM_PORT.get()).build(null));

    private ModBlockEntities() {}
}
