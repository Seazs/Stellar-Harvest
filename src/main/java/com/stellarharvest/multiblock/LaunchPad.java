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
 * Launch complex, 7x7 in front of the controller (the controller is the middle of one edge, facing out):
 * <ul>
 *   <li>layer 0: launch plates (plain or hazard), ports anywhere on the outer edge;</li>
 *   <li>launch table on the center 3x3, two blocks high: Machine Casing on its four lower corners, the lower cross
 *   left empty (flame trenches), launch plates on top around the launch well;</li>
 *   <li>a service tower, optional, standing on one 2x2 corner: four columns of service tower segments of one
 *   material and the same height, each topped by a cap;</li>
 *   <li>a water tower on another corner cell: a column of at least {@link #MIN_WATER_COLUMN} Machine Casing topped
 *   by a Deluge Tank.</li>
 * </ul>
 * Max drone tier = min(material tier, tower floors - 1, water casings - 1): the water tower must grow with the
 * service tower. T1 without a valid tower.
 */
public final class LaunchPad {
    public static final int MAX_FLOORS = 16;
    /** Half size of the pad (7x7) and the shortest water tower casing column (tier 1). */
    public static final int HALF = 3, MIN_WATER_COLUMN = 2;

    /**
     * Result of a check; {@code formed} false means the complex is incomplete (tier is then 0). {@code tower} is the
     * base of the tower column nearest the center (null without a valid tower); {@code tank} the deluge tank and
     * {@code water} the number of casings under it.
     */
    public record Shape(boolean formed, int tier, int floors, List<BlockPos> ports, @Nullable BlockPos well,
            @Nullable BlockPos tower, @Nullable BlockPos tank, int water) {
        public static final Shape NONE = new Shape(false, 0, 0, List.of(), null, null, null, 0);
    }

    private LaunchPad() {}

    public static BlockPos center(BlockPos controller, Direction facing) {
        return controller.relative(facing.getOpposite(), HALF);
    }

    public static Shape check(BlockGetter level, BlockPos controller, Direction facing) {
        BlockPos center = center(controller, facing);
        List<BlockPos> ports = new ArrayList<>();
        for (int dx = -HALF; dx <= HALF; dx++) {
            for (int dz = -HALF; dz <= HALF; dz++) {
                BlockPos p = center.offset(dx, 0, dz);
                if (p.equals(controller)) continue;
                BlockState state = level.getBlockState(p);
                if (StructureBlock.is(state, Part.PLATE)) continue;
                if ((Math.abs(dx) == HALF || Math.abs(dz) == HALF) && state.getBlock() instanceof PortBlock) {
                    ports.add(p.immutable());
                    continue;
                }
                return Shape.NONE;
            }
        }
        // launch table: casing corners and open trenches below, plates and the well on top
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockState lower = level.getBlockState(center.offset(dx, 1, dz));
                boolean corner = dx != 0 && dz != 0;
                if (corner ? !StructureBlock.is(lower, Part.CASING) : !lower.isAir()) return Shape.NONE;
                BlockState upper = level.getBlockState(center.offset(dx, 2, dz));
                if (!StructureBlock.is(upper, dx == 0 && dz == 0 ? Part.WELL : Part.PLATE)) return Shape.NONE;
            }
        }
        // service tower: the best valid 2x2 corner
        int tier = 1, floors = 0, towerX = 0, towerZ = 0;
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                int[] tower = tower2x2(level, center, sx, sz);
                if (tower[1] > 0 && (tower[0] > tier || (tower[0] == tier && tower[1] > floors))) {
                    tier = tower[0];
                    floors = tower[1];
                    towerX = sx;
                    towerZ = sz;
                }
            }
        }
        // water tower: the tallest one on a corner cell the tower does not use
        BlockPos tank = null;
        int water = 0;
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                if (floors > 0 && sx == towerX && sz == towerZ) continue;
                BlockPos base = center.offset(sx * HALF, 1, sz * HALF);
                int column = waterTower(level, base);
                if (column > water) {
                    water = column;
                    tank = base.above(column).immutable();
                }
            }
        }
        if (tank == null) return Shape.NONE;
        // the water tower must be as tall as the service tower: it caps the tier like the floors do
        tier = Math.max(1, Math.min(tier, water - 1));
        BlockPos tower = floors > 0 ? center.offset(towerX * (HALF - 1), 1, towerZ * (HALF - 1)).immutable() : null;
        return new Shape(true, tier, floors, ports, center.above(2).immutable(), tower, tank, water);
    }

    /** {tier, floors} of the 2x2 tower on corner (sx, sz); {1, 0} unless its four columns match. */
    static int[] tower2x2(BlockGetter level, BlockPos center, int sx, int sz) {
        int[] first = null;
        for (int a = HALF - 1; a <= HALF; a++) {
            for (int b = HALF - 1; b <= HALF; b++) {
                int[] column = tower(level, center.offset(sx * a, 1, sz * b));
                if (column[1] == 0 || (first != null && (column[0] != first[0] || column[1] != first[1]))) {
                    return new int[] {1, 0};
                }
                first = column;
            }
        }
        return first;
    }

    /** Casings under the Deluge Tank of the water tower standing on {@code base}; 0 if there is none (too short). */
    static int waterTower(BlockGetter level, BlockPos base) {
        int column = 0;
        while (column < MAX_FLOORS && StructureBlock.is(level.getBlockState(base.above(column)), Part.CASING)) column++;
        boolean tank = StructureBlock.is(level.getBlockState(base.above(column)), Part.DELUGE_TANK);
        return tank && column >= MIN_WATER_COLUMN ? column : 0;
    }

    /** {tier, floors} of the tower column standing on {@code base}; {1, 0} if there is none or it has no cap. */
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
