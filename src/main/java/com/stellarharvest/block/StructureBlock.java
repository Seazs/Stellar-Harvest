package com.stellarharvest.block;

import net.minecraft.world.level.block.Block;

/**
 * Plain structure part of a multiblock (launch plates, well, service tower segments and cap, casing, dish parts).
 * {@link #tier()} is only meaningful for service tower segments.
 */
public class StructureBlock extends Block {
    public enum Part { PLATE, WELL, TOWER, TOWER_CAP, CASING, DISH_PANEL, DISH_MAST, DISH_FOCUS, DELUGE_TANK }

    private final Part part;
    private final int tier;

    public StructureBlock(Part part, int tier, Properties properties) {
        super(properties);
        this.part = part;
        this.tier = tier;
    }

    public StructureBlock(Part part, Properties properties) {
        this(part, 0, properties);
    }

    public Part part() {
        return part;
    }

    public int tier() {
        return tier;
    }

    public static boolean is(net.minecraft.world.level.block.state.BlockState state, Part part) {
        return state.getBlock() instanceof StructureBlock s && s.part == part;
    }
}
