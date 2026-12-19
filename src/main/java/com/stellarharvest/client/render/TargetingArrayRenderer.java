package com.stellarharvest.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.stellarharvest.block.OwnedMachineBlock;
import com.stellarharvest.block.entity.TargetingArrayBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;

/**
 * Hologram above the targeting array table: a small star, a dotted orbit and a ring of asteroids turning around it.
 * While scanning one asteroid pulses; right after a find it glows green for a few seconds. Drawn with the additive
 * lightning render type (no texture), so it reads as projected light.
 */
public class TargetingArrayRenderer implements BlockEntityRenderer<TargetingArrayBlockEntity> {
    private static final int ASTEROIDS = 14;
    private static final float[][] BELT = new float[ASTEROIDS][4];
    private static final float CENTER_Y = 1.12f;

    static {
        RandomSource random = RandomSource.create(11);
        for (int i = 0; i < ASTEROIDS; i++) {
            BELT[i][0] = (i + random.nextFloat() * 0.5f) / ASTEROIDS * Mth.TWO_PI;
            BELT[i][1] = 0.30f + random.nextFloat() * 0.1f;
            BELT[i][2] = (random.nextFloat() - 0.5f) * 0.06f;
            BELT[i][3] = 0.022f + random.nextFloat() * 0.02f;
        }
    }

    public TargetingArrayRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(TargetingArrayBlockEntity array, float partialTick, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        if (array.getLevel() == null) return;
        boolean active = array.getBlockState().getValue(OwnedMachineBlock.ACTIVE);
        float time = array.getLevel().getGameTime() + partialTick;
        float found = array.foundGlow(time);
        VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
        float bright = active ? 1.0f : 0.45f;

        pose.pushPose();
        pose.translate(0.5, CENTER_Y, 0.5);
        // star
        float pulse = 0.9f + 0.1f * Mth.sin(time * 0.15f);
        cube(vc, pose, 0, 0, 0, 0.05f * pulse, 255, 226, 122, (int) (200 * bright));
        cube(vc, pose, 0, 0, 0, 0.085f * pulse, 255, 200, 90, (int) (50 * bright));
        // projection column from the table
        for (int i = 0; i < 4; i++) {
            cube(vc, pose, 0, -0.32f + i * 0.07f, 0, 0.012f, 79, 216, 255, (int) (90 * bright));
        }
        pose.mulPose(Axis.YP.rotationDegrees(time * (active ? 1.2f : 0.3f)));
        // dotted orbit
        for (int i = 0; i < 32; i += 2) {
            float a = i / 32f * Mth.TWO_PI;
            cube(vc, pose, Mth.cos(a) * 0.42f, 0, Mth.sin(a) * 0.42f, 0.008f, 58, 166, 200, (int) (140 * bright));
        }
        // belt; asteroid 0 is the target
        for (int i = 0; i < ASTEROIDS; i++) {
            float[] b = BELT[i];
            float x = Mth.cos(b[0]) * b[1], z = Mth.sin(b[0]) * b[1];
            int r = 127, g = 232, bl = 255, alpha = (int) (170 * bright);
            float size = b[3];
            if (i == 0 && found > 0) {
                r = 95; g = 230; bl = 140; alpha = 230;
                size *= 1.0f + found * 0.6f;
                cube(vc, pose, x, b[2], z, size * 1.9f, 95, 230, 140, (int) (70 * found));
            } else if (i == 0 && active) {
                float blink = 0.5f + 0.5f * Mth.sin(time * 0.5f);
                r = 220; g = 250; bl = 255; alpha = (int) (120 + 120 * blink);
                cube(vc, pose, x, b[2], z, size * 1.8f, 79, 216, 255, (int) (60 * blink));
            }
            cube(vc, pose, x, b[2], z, size, r, g, bl, alpha);
        }
        pose.popPose();
    }

    /** Axis-aligned cube centred on (x, y, z), half size h. */
    static void cube(VertexConsumer vc, PoseStack pose, float x, float y, float z, float h, int r, int g, int b, int a) {
        if (a <= 0) return;
        PoseStack.Pose p = pose.last();
        float x0 = x - h, x1 = x + h, y0 = y - h, y1 = y + h, z0 = z - h, z1 = z + h;
        quad(vc, p, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, r, g, b, a);
        quad(vc, p, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, r, g, b, a);
        quad(vc, p, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0, r, g, b, a);
        quad(vc, p, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b, a);
        quad(vc, p, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r, g, b, a);
        quad(vc, p, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, r, g, b, a);
    }

    private static void quad(VertexConsumer vc, PoseStack.Pose p, float ax, float ay, float az, float bx, float by, float bz,
            float cx, float cy, float cz, float dx, float dy, float dz, int r, int g, int b, int a) {
        vc.addVertex(p, ax, ay, az).setColor(r, g, b, a);
        vc.addVertex(p, bx, by, bz).setColor(r, g, b, a);
        vc.addVertex(p, cx, cy, cz).setColor(r, g, b, a);
        vc.addVertex(p, dx, dy, dz).setColor(r, g, b, a);
    }

    @Override
    public AABB getRenderBoundingBox(TargetingArrayBlockEntity array) {
        return new AABB(array.getBlockPos()).expandTowards(0, 1, 0);
    }
}
