package com.stellarharvest.client.render;

import static com.stellarharvest.client.render.MeshBuilder.*;

import com.mojang.blaze3d.vertex.PoseStack;
import com.stellarharvest.block.entity.LaunchPadControllerBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/**
 * Launch complex: the launch animation (tall rocket, see {@link LaunchRenderer}) plus the formed look of the
 * structure: truss arms from the service tower to the rocket (more arms on a taller tower) and the water tower's
 * big tank, standing over the hidden Deluge Tank block, with its pipe down to the launch table.
 */
public class LaunchPadRenderer extends LaunchRenderer<LaunchPadControllerBlockEntity> {
    private static final int METAL = 0xC9CED6, PIPE = 0x8A929E, TANK = 0xECEFF2, TANK_BAND = 0x4F8FD8, ROOF = 0xB8C0CA;
    /** Tank radius and height, arm truss depth, first arm height above the tower base, spacing between arms. */
    private static final float TANK_R = 0.95f, TANK_H = 1.5f, TRUSS = 0.45f, FIRST_ARM = 2.4f, ARM_STEP = 1.5f;

    public LaunchPadRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(LaunchPadControllerBlockEntity pad, float partialTick, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        super.render(pad, partialTick, pose, buffers, light, overlay);
        BlockPos tank = pad.clientTank();
        if (tank == null || pad.getLevel() == null) return;
        BlockPos self = pad.getBlockPos();
        BlockPos well = pad.launchOrigin();
        List<float[]> mesh = new ArrayList<>();
        float cx = well.getX() + 0.5f - self.getX(), cz = well.getZ() + 0.5f - self.getZ();
        float tableTop = well.getY() + 1 - self.getY();

        // water tower: tank over the casing column, conical roof, pipe down the column and across to the table
        float tx = tank.getX() + 0.5f - self.getX(), ty = tank.getY() - self.getY(), tz = tank.getZ() + 0.5f - self.getZ();
        List<float[]> tankMesh = new ArrayList<>();
        prism(tankMesh, TANK_R, 0.05f, TANK_H, 16, TANK, TANK);
        prism(tankMesh, TANK_R + 0.006f, TANK_H * 0.5f, TANK_H * 0.5f + 0.12f, 16, TANK_BAND, -1);
        cone(tankMesh, TANK_R, TANK_H, TANK_H + 0.4f, 16, ROOF);
        translated(mesh, tankMesh, tx, ty, tz);
        float dx = Math.signum(cx - tx), dz = Math.signum(cz - tz);
        float px = tx + dx * 0.62f, pz = tz + dz * 0.62f, padTop = tableTop - 2;
        strut(mesh, new float[] {px, ty + 0.1f, pz}, new float[] {px, padTop + 0.12f, pz}, 0.09f, PIPE);
        float ex = cx - dx * 1.55f, ez = cz - dz * 1.55f;
        strut(mesh, new float[] {px, padTop + 0.12f, pz}, new float[] {ex, padTop + 0.12f, ez}, 0.09f, PIPE);

        // service arms: from the tower's inner corner to the rocket, one per ARM_STEP of tower height
        BlockPos tower = pad.clientTower();
        if (tower != null) {
            float bx = tower.getX() + 0.5f - self.getX(), bz = tower.getZ() + 0.5f - self.getZ(), by = tower.getY() - self.getY();
            float sx = Math.signum(cx - bx), sz = Math.signum(cz - bz);
            float ax = bx + sx * 0.5f, az = bz + sz * 0.5f;
            float len = Mth.sqrt((cx - ax) * (cx - ax) + (cz - az) * (cz - az));
            float reach = (len - 0.5f) / len;
            float rx = ax + (cx - ax) * reach, rz = az + (cz - az) * reach;
            for (float h = FIRST_ARM; h + TRUSS <= pad.clientFloors(); h += ARM_STEP) {
                arm(mesh, ax, by + h, az, rx, rz);
            }
        }
        emit(buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE)), pose.last(), mesh,
                LevelRenderer.getLightColor(pad.getLevel(), tank.above()));
    }

    /** Truss arm at height y from (x0, z0) to (x1, z1): two chords, zigzag diagonals, a clamp at the rocket. */
    private static void arm(List<float[]> mesh, float x0, float y, float z0, float x1, float z1) {
        float w = 0.05f;
        strut(mesh, new float[] {x0, y, z0}, new float[] {x1, y, z1}, w, METAL);
        strut(mesh, new float[] {x0, y + TRUSS, z0}, new float[] {x1, y + TRUSS, z1}, w, METAL);
        int bays = Math.max(2, (int) (Mth.sqrt((x1 - x0) * (x1 - x0) + (z1 - z0) * (z1 - z0)) / 0.5f));
        for (int k = 0; k < bays; k++) {
            float a = k / (float) bays, b = (k + 1) / (float) bays;
            float lo = k % 2 == 0 ? 0 : TRUSS, hi = TRUSS - lo;
            strut(mesh, new float[] {Mth.lerp(a, x0, x1), y + lo, Mth.lerp(a, z0, z1)},
                    new float[] {Mth.lerp(b, x0, x1), y + hi, Mth.lerp(b, z0, z1)}, w * 0.8f, METAL);
        }
        box(mesh, x1 - 0.1f, y - 0.05f, z1 - 0.1f, x1 + 0.1f, y + TRUSS + 0.05f, z1 + 0.1f, PIPE);
    }

    @Override
    public AABB getRenderBoundingBox(LaunchPadControllerBlockEntity pad) {
        AABB launch = super.getRenderBoundingBox(pad);
        BlockPos well = pad.launchOrigin();
        return launch.minmax(new AABB(well).inflate(4, 3, 4).expandTowards(0, 16, 0));
    }
}
