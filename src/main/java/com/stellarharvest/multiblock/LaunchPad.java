package com.stellarharvest.multiblock;

import com.stellarharvest.block.PortBlock;
import com.stellarharvest.block.StructureBlock;
import com.stellarharvest.block.StructureBlock.Part;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Launch pad: 5x5 in front of the controller (the controller is the middle of one edge, facing out). Center = launch
 * well; other cells = launch plates, or ports on the edge. A service tower on any corner (segments of one material,
 * then a cap) sets the max drone tier: min(material tier, floors - 1), T1 without a valid tower.
 */
public final class LaunchPad {
    public static final int MAX_FLOORS = 16;

    /** Result of a check; {@code formed} false means the pad is incomplete (tier is then 0). */
    public record Shape(boolean formed, int tier, int floors, List<BlockPos> ports, @Nullable BlockPos well,
            @Nullable BlockPos towerBase) {
        static final Shape NONE = new Shape(false, 0, 0, List.of(), null, null);
    }

    private LaunchPad() {}

    public static BlockPos center(BlockPos controller, Direction facing) {
        return controller.relative(facing.getOpposite(), 2);
    }

    public static Shape check(BlockGetter level, BlockPos controller, Direction facing) {
        BlockPos center = center(controller, facing);
        List<BlockPos> ports = new ArrayList<>();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                BlockPos p = center.offset(dx, 0, dz);
                if (p.equals(controller)) continue;
                BlockState state = level.getBlockState(p);
                if (dx == 0 && dz == 0) {
                    if (!StructureBlock.is(state, Part.WELL)) return Shape.NONE;
                } else if (StructureBlock.is(state, Part.PLATE)) {
                    continue;
                } else if ((Math.abs(dx) == 2 || Math.abs(dz) == 2) && state.getBlock() instanceof PortBlock) {
                    ports.add(p.immutable());
                } else {
                    return Shape.NONE;
                }
            }
        }
        int tier = 1, floors = 0;
        BlockPos towerBase = null;
        for (int sx = -2; sx <= 2; sx += 4) {
            for (int sz = -2; sz <= 2; sz += 4) {
                BlockPos base = center.offset(sx, 1, sz);
                int[] tower = tower(level, base);
                if (tower[0] > tier || (tower[0] == tier && tower[1] > floors)) {
                    tier = tower[0];
                    floors = tower[1];
                    towerBase = base;
                }
            }
        }
        return new Shape(true, tier, floors, ports, center, towerBase);
    }

    /** {tier, floors} of the tower standing on {@code base}; {1, 0} if there is none or it has no cap. */
    static int[] tower(BlockGetter level, BlockPos base) {
        BlockState first = level.getBlockState(base);
        if (!(first.getBlock() instanceof StructureBlock s) || s.part() != Part.TOWER) return new int[] {1, 0};
        int material = s.tier();
        int floors = 0;
        BlockPos.MutableBlockPos p = base.mutable();
        while (floors < MAX_FLOORS && level.getBlockState(p).getBlock() instanceof StructureBlock seg
                && seg.part() == Part.TOWER && seg.tier() == material) {
            floors++;
            p.move(Direction.UP);
        }
        if (!StructureBlock.is(level.getBlockState(p), Part.TOWER_CAP)) return new int[] {1, 0};
        return new int[] {Math.max(1, Math.min(material, floors - 1)), floors};
    }
}
