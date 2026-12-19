package com.stellarharvest.block.entity;

import com.stellarharvest.block.LaunchWellBlock;
import com.stellarharvest.block.OwnedMachineBlock;
import com.stellarharvest.multiblock.LaunchPad;
import com.stellarharvest.multiblock.PortLinks;
import com.stellarharvest.registry.ModBlockEntities;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Launch pad controller: the launcher logic, limited to the tier of the pad's service tower, working only while the
 * 5x5 pad is complete. Re-checks the structure once per second.
 */
public class LaunchPadControllerBlockEntity extends OrbitalLauncherBlockEntity implements PortHost {
    private static final int CHECK_TICKS = 20;

    private LaunchPad.Shape shape = new LaunchPad.Shape(false, 0, 0, List.of(), null, null);
    @Nullable
    private BlockPos clientWell;
    private int checkTimer;

    public LaunchPadControllerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.LAUNCH_PAD_CONTROLLER.get(), pos, state);
    }

    public LaunchPad.Shape shape() {
        return shape;
    }

    public boolean isFormed() {
        return shape.formed();
    }

    @Override
    public int maxTier() {
        return shape.formed() ? shape.tier() : 0;
    }

    @Override
    protected boolean canOperate() {
        return shape.formed();
    }

    @Override
    public void serverTick(ServerLevel level) {
        if (checkTimer-- <= 0) {
            checkTimer = CHECK_TICKS;
            recheck(level);
        }
        super.serverTick(level);
        BlockPos well = shape.well();
        if (well != null) {
            BlockState ws = level.getBlockState(well);
            boolean lit = status() == STATUS_CHARGING;
            if (ws.getBlock() instanceof LaunchWellBlock && ws.getValue(OwnedMachineBlock.ACTIVE) != lit) {
                level.setBlock(well, ws.setValue(OwnedMachineBlock.ACTIVE, lit), 3);
            }
        }
    }

    /** Checks the structure now and rebinds the ports. */
    public void recheck(ServerLevel level) {
        LaunchPad.Shape now = LaunchPad.check(level, worldPosition, getBlockState().getValue(OwnedMachineBlock.FACING));
        if (!now.equals(shape)) {
            PortLinks.relink(level, worldPosition, shape.ports(), now.ports());
            shape = now;
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public BlockPos launchOrigin() {
        return clientWell != null ? clientWell : worldPosition;
    }

    @Override
    public float launchScale() {
        return 1.0f;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        if (shape.well() != null) tag.putLong("Well", shape.well().asLong());
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        clientWell = tag.contains("Well") ? BlockPos.of(tag.getLong("Well")) : null;
    }

    @Override
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket packet, HolderLookup.Provider registries) {
        handleUpdateTag(packet.getTag(), registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** Unbinds every port (controller removed). */
    public void unlinkPorts() {
        if (level != null) PortLinks.relink(level, worldPosition, shape.ports(), List.of());
    }

    @Override
    protected void onLaunched(ServerLevel level, int count) {
        BlockPos well = shape.well() != null ? shape.well() : worldPosition;
        // the capsule, flame and smoke are client-side (LaunchRenderer); the server only plays the sound
        playLaunchSound(level, well, 0.8f, 0.55f);
    }

    @Nullable
    @Override
    public IEnergyStorage portEnergy() {
        return shape.formed() ? energy() : null;
    }

    @Nullable
    @Override
    public IItemHandler portItems() {
        return shape.formed() ? automationInventory() : null;
    }
}
