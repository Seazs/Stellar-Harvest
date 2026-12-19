package com.stellarharvest.multiblock;

import com.stellarharvest.block.entity.PortBlockEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** Keeps a controller's ports bound to it: unbinds the ones that left the structure, binds the new ones. */
public final class PortLinks {
    private PortLinks() {}

    public static void relink(Level level, BlockPos host, List<BlockPos> before, List<BlockPos> now) {
        for (BlockPos p : before) {
            if (!now.contains(p) && level.getBlockEntity(p) instanceof PortBlockEntity port && host.equals(port.hostPos())) {
                port.link(null);
            }
        }
        for (BlockPos p : now) {
            if (level.getBlockEntity(p) instanceof PortBlockEntity port) port.link(host);
        }
    }
}
