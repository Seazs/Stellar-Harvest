package com.stellarharvest.registry;

import com.stellarharvest.StellarHarvest;
import com.stellarharvest.block.CaptureDishControllerBlock;
import com.stellarharvest.block.FleetTerminalBlock;
import com.stellarharvest.block.LaunchPadControllerBlock;
import com.stellarharvest.block.LaunchWellBlock;
import com.stellarharvest.block.PortBlock;
import com.stellarharvest.block.FormedPartBlock;
import com.stellarharvest.block.StructureBlock;
import com.stellarharvest.block.StructureBlock.Part;
import java.util.List;
import com.stellarharvest.block.OrbitalLauncherBlock;
import com.stellarharvest.block.OrbitalReceiverBlock;
import com.stellarharvest.block.TargetingArrayBlock;
import com.stellarharvest.block.TargetingRelayBlock;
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
            BLOCKS.register("targeting_array", () -> new TargetingArrayBlock(machine().noOcclusion()));
    public static final DeferredBlock<TargetingRelayBlock> TARGETING_RELAY =
            BLOCKS.register("targeting_relay", () -> new TargetingRelayBlock(machine().noOcclusion()));
    public static final DeferredBlock<FleetTerminalBlock> FLEET_TERMINAL =
            BLOCKS.register("fleet_terminal", () -> new FleetTerminalBlock(machine().noOcclusion()));

    // ---- launch pad
    public static final DeferredBlock<LaunchPadControllerBlock> LAUNCH_PAD_CONTROLLER =
            BLOCKS.register("launch_pad_controller", () -> new LaunchPadControllerBlock(machine()));
    public static final DeferredBlock<StructureBlock> LAUNCH_PLATE =
            BLOCKS.register("launch_plate", () -> new StructureBlock(Part.PLATE, machine()));
    public static final DeferredBlock<StructureBlock> LAUNCH_PLATE_HAZARD =
            BLOCKS.register("launch_plate_hazard", () -> new StructureBlock(Part.PLATE, machine()));
    public static final DeferredBlock<LaunchWellBlock> LAUNCH_WELL =
            BLOCKS.register("launch_well", () -> new LaunchWellBlock(machine()
                    .lightLevel(state -> state.getValue(com.stellarharvest.block.OwnedMachineBlock.ACTIVE) ? 10 : 0)));
    /** Service tower segment materials, tier 2..6. */
    public static final List<String> TOWER_MATERIALS = List.of("iron", "diamond", "netherite", "allthemodium", "unobtainium");
    public static final List<DeferredBlock<StructureBlock>> SERVICE_TOWERS = TOWER_MATERIALS.stream()
            .map(m -> BLOCKS.register("service_tower_" + m,
                    () -> new StructureBlock(Part.TOWER, TOWER_MATERIALS.indexOf(m) + 2, machine())))
            .toList();
    public static final DeferredBlock<StructureBlock> SERVICE_TOWER_CAP =
            BLOCKS.register("service_tower_cap", () -> new StructureBlock(Part.TOWER_CAP, machine()));

    // ---- shared multiblock parts
    public static final DeferredBlock<StructureBlock> MACHINE_CASING =
            BLOCKS.register("machine_casing", () -> new StructureBlock(Part.CASING, machine()));
    public static final DeferredBlock<PortBlock> ENERGY_PORT =
            BLOCKS.register("energy_port", () -> new PortBlock(PortBlock.Kind.ENERGY, machine()));
    public static final DeferredBlock<PortBlock> ITEM_PORT =
            BLOCKS.register("item_port", () -> new PortBlock(PortBlock.Kind.ITEM, machine()));

    // ---- capture dish
    public static final DeferredBlock<CaptureDishControllerBlock> CAPTURE_DISH_CONTROLLER =
            BLOCKS.register("capture_dish_controller", () -> new CaptureDishControllerBlock(machine()));
    public static final DeferredBlock<FormedPartBlock> DISH_PANEL =
            BLOCKS.register("dish_panel", () -> new FormedPartBlock(Part.DISH_PANEL, machine()));
    public static final DeferredBlock<FormedPartBlock> DISH_MAST =
            BLOCKS.register("dish_mast", () -> new FormedPartBlock(Part.DISH_MAST,
                    net.minecraft.world.level.block.Block.box(5, 0, 5, 11, 16, 11), machine().noOcclusion()));
    public static final DeferredBlock<FormedPartBlock> DELUGE_TANK =
            BLOCKS.register("deluge_tank", () -> new FormedPartBlock(Part.DELUGE_TANK, machine()));
    public static final DeferredBlock<FormedPartBlock> DISH_FOCUS =
            BLOCKS.register("dish_focus", () -> new FormedPartBlock(Part.DISH_FOCUS, machine().lightLevel(s -> 12)));

    private ModBlocks() {}

    /** Every launch pad, capture dish and shared part, in creative-tab order. */
    public static List<DeferredBlock<? extends net.minecraft.world.level.block.Block>> multiblockParts() {
        List<DeferredBlock<? extends net.minecraft.world.level.block.Block>> out = new java.util.ArrayList<>(List.of(
                LAUNCH_PAD_CONTROLLER, LAUNCH_PLATE, LAUNCH_PLATE_HAZARD, LAUNCH_WELL));
        out.addAll(SERVICE_TOWERS);
        out.addAll(List.of(SERVICE_TOWER_CAP, DELUGE_TANK, CAPTURE_DISH_CONTROLLER, MACHINE_CASING, DISH_PANEL, DISH_MAST, DISH_FOCUS,
                ENERGY_PORT, ITEM_PORT));
        return out;
    }

    private static BlockBehaviour.Properties machine() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(3.5f, 6.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.METAL);
    }
}
