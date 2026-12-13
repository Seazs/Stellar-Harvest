package com.stellarharvest.registry;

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
    }
}
