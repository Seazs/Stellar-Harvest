package com.stellarharvest.block.entity;

import com.stellarharvest.registry.ModBlockEntities;
import java.util.Objects;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Energy or item port of a multiblock: remembers its controller and forwards the capability to it. */
public class PortBlockEntity extends BlockEntity {
    @Nullable
    private BlockPos host;

    public PortBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PORT.get(), pos, state);
    }

    /** Binds this port to a controller (or unbinds it with null); pipes see the change at once. */
    public void link(@Nullable BlockPos newHost) {
        if (Objects.equals(host, newHost)) return;
        host = newHost == null ? null : newHost.immutable();
        setChanged();
        if (level != null) level.invalidateCapabilities(worldPosition);
    }

    @Nullable
    public BlockPos hostPos() {
        return host;
    }

    @Nullable
    public PortHost host() {
        return host != null && level != null && level.isLoaded(host) && level.getBlockEntity(host) instanceof PortHost h
                ? h : null;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (host != null) tag.put("Host", NbtUtils.writeBlockPos(host));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        host = NbtUtils.readBlockPos(tag, "Host").orElse(null);
    }
}
