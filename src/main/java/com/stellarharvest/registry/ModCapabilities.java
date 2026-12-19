package com.stellarharvest.registry;

import com.stellarharvest.block.PortBlock;
import com.stellarharvest.block.entity.PortHost;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

public final class ModCapabilities {
    private ModCapabilities() {}

    public static void register(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.ORBITAL_LAUNCHER.get(),
                (be, side) -> be.energy());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.ORBITAL_LAUNCHER.get(),
                (be, side) -> be.automationInventory());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.TARGETING_ARRAY.get(),
                (be, side) -> be.energy());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.TARGETING_ARRAY.get(),
                (be, side) -> be.automationInventory());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.ORBITAL_RECEIVER.get(),
                (be, side) -> be.energy());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.ORBITAL_RECEIVER.get(),
                (be, side) -> be.output());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.LAUNCH_PAD_CONTROLLER.get(),
                (be, side) -> be.energy());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.LAUNCH_PAD_CONTROLLER.get(),
                (be, side) -> be.automationInventory());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.CAPTURE_DISH_CONTROLLER.get(),
                (be, side) -> be.energy());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.CAPTURE_DISH_CONTROLLER.get(),
                (be, side) -> be.output());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.PORT.get(), (be, side) -> {
            PortHost host = be.getBlockState().getBlock() instanceof PortBlock p && p.kind() == PortBlock.Kind.ENERGY
                    ? be.host() : null;
            return host == null ? null : host.portEnergy();
        });
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.PORT.get(), (be, side) -> {
            PortHost host = be.getBlockState().getBlock() instanceof PortBlock p && p.kind() == PortBlock.Kind.ITEM
                    ? be.host() : null;
            return host == null ? null : host.portItems();
        });
    }
}
