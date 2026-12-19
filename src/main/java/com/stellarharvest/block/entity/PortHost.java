package com.stellarharvest.block.entity;

import javax.annotation.Nullable;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;

/** Multiblock controller that exposes its energy and items through the port blocks of its structure. */
public interface PortHost {
    /** Energy seen through an energy port, or null while the structure is not formed. */
    @Nullable
    IEnergyStorage portEnergy();

    /** Items seen through an item port, or null while the structure is not formed. */
    @Nullable
    IItemHandler portItems();
}
