package com.stellarharvest.block.entity;

import net.neoforged.neoforge.energy.EnergyStorage;

/** Receive-only energy buffer that the machine itself can drain. */
public class MachineEnergyStorage extends EnergyStorage {
    private final Runnable onChanged;

    public MachineEnergyStorage(int capacity, int maxReceive, Runnable onChanged) {
        super(capacity, maxReceive, 0);
        this.onChanged = onChanged;
    }

    @Override
    public int receiveEnergy(int toReceive, boolean simulate) {
        int received = super.receiveEnergy(toReceive, simulate);
        if (received > 0 && !simulate) onChanged.run();
        return received;
    }

    /** Internal fill, bypassing maxReceive. Returns the amount actually stored. */
    public long refund(long amount) {
        int added = (int) Math.min(amount, (long) capacity - energy);
        if (added > 0) {
            energy += added;
            onChanged.run();
        }
        return Math.max(0, added);
    }

    /** Internal drain, bypassing maxExtract. */
    public long consume(long amount) {
        int taken = (int) Math.min(amount, energy);
        if (taken > 0) {
            energy -= taken;
            onChanged.run();
        }
        return taken;
    }
}
