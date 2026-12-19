package com.stellarharvest.multiblock;

import com.stellarharvest.block.PortBlock;
import com.stellarharvest.block.StructureBlock;
import com.stellarharvest.block.StructureBlock.Part;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Capture dish: a 3x3 base two blocks high (casing, ports and the controller, which sits in the middle of one side,
 * on either layer), a 5x5 stepped dish on top (center, then two rings one block higher each), a 2-block mast on the
 * center and a focus on top. The focus must see the sky.
 */
public final class CaptureDish {
    public record Shape(boolean formed, boolean sky, List<BlockPos> ports, @Nullable BlockPos focus) {
        static final Shape NONE = new Shape(false, false, List.of(), null);

        public boolean working() {
            return formed && sky;
        }
    }

    private CaptureDish() {}

    /** Panels, masts and focus of the dish whose focus is at {@code focus}. */
    public static List<BlockPos> dishParts(BlockPos focus) {
        List<BlockPos> parts = new ArrayList<>(28);
        BlockPos base = focus.below(5);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                parts.add(base.offset(dx, 2 + Math.max(Math.abs(dx), Math.abs(dz)), dz));
            }
        }
        parts.add(base.above(3));
        parts.add(base.above(4));
        parts.add(focus);
        return parts;
    }

    public static Shape check(Level level, BlockPos controller, Direction facing) {
        BlockPos column = controller.relative(facing.getOpposite());
        for (int layer = 0; layer <= 1; layer++) {
            Shape shape = check(level, controller, column.below(layer));
            if (shape.formed()) return shape;
        }
        return Shape.NONE;
    }

    private static Shape check(Level level, BlockPos controller, BlockPos base) {
        List<BlockPos> ports = new ArrayList<>();
        for (int y = 0; y <= 1; y++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos p = base.offset(dx, y, dz);
                    if (p.equals(controller)) continue;
                    BlockState state = level.getBlockState(p);
                    if (StructureBlock.is(state, Part.CASING)) continue;
                    if ((dx != 0 || dz != 0) && state.getBlock() instanceof PortBlock) {
                        ports.add(p.immutable());
                        continue;
                    }
                    return Shape.NONE;
                }
            }
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                int ring = Math.max(Math.abs(dx), Math.abs(dz));
                if (!StructureBlock.is(level.getBlockState(base.offset(dx, 2 + ring, dz)), Part.DISH_PANEL)) return Shape.NONE;
            }
        }
        for (int y = 3; y <= 4; y++) {
            if (!StructureBlock.is(level.getBlockState(base.above(y)), Part.DISH_MAST)) return Shape.NONE;
        }
        BlockPos focus = base.above(5);
        if (!StructureBlock.is(level.getBlockState(focus), Part.DISH_FOCUS)) return Shape.NONE;
        return new Shape(true, level.canSeeSky(focus.above()), ports, focus.immutable());
    }
}
