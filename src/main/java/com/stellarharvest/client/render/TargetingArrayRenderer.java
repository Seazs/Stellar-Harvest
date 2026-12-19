package com.stellarharvest.client.render;

import static com.stellarharvest.client.render.MeshBuilder.*;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.stellarharvest.block.OwnedMachineBlock;
import com.stellarharvest.StellarHarvest;
import com.stellarharvest.block.entity.TargetingArrayBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;

/**
 * Hologram above the targeting array table: a small star, a dotted orbit and a ring of asteroids turning around it.
 * While scanning one asteroid pulses; right after a find it glows green for a few seconds. Drawn with the additive
 * lightning render type (no texture), so it reads as projected light. Once the array heads a station, the hologram
 * moves to the station's roof, much bigger, and the counted relays are drawn as mini dishes that all slew to the
 * same sky target, a new one every few seconds while scanning, back to a parking aim when idle.
 */
public class TargetingArrayRenderer implements BlockEntityRenderer<TargetingArrayBlockEntity> {
    private static final int ASTEROIDS = 14;
    private static final float[][] BELT = new float[ASTEROIDS][4];
    private static final float CENTER_Y = 1.12f;
    private static final ResourceLocation WHITE = StellarHarvest.id("textures/misc/white.png");
    /** Station hologram: height above the roof block's bottom, and size. */
    private static final float ROOF_Y = 0.85f, ROOF_SCALE = 2.4f;
    /** Relay dish: radius, focal length, pivot height in the relay block; ticks per sky target while scanning. */
    private static final float DISH_R = 0.62f, DISH_F = 0.32f, PIVOT = 0.62f;
    private static final int RETARGET_TICKS = 160;
    private static final int SURFACE = 0xC4CEDB, SURFACE_ALT = 0xB4C0CE, RIM = 0xE3E7EC, BACK = 0x8A929E;
    private static final List<float[]> DISH = new ArrayList<>();

    static {
        RandomSource random = RandomSource.create(11);
        for (int i = 0; i < ASTEROIDS; i++) {
            BELT[i][0] = (i + random.nextFloat() * 0.5f) / ASTEROIDS * Mth.TWO_PI;
            BELT[i][1] = 0.30f + random.nextFloat() * 0.1f;
            BELT[i][2] = (random.nextFloat() - 0.5f) * 0.06f;
            BELT[i][3] = 0.022f + random.nextFloat() * 0.02f;
        }
    }

    static {
        int rings = 3, segments = 16;
        float da = Mth.TWO_PI / segments;
        for (int i = 0; i < rings; i++) {
            float r0 = DISH_R * i / rings, r1 = DISH_R * (i + 1) / rings;
            for (int j = 0; j < segments; j++) {
                float a0 = j * da, a1 = a0 + da;
                MeshBuilder.quad(DISH, (i + j) % 2 == 0 ? SURFACE : SURFACE_ALT, 0, 1, 0, polar(r0, h(r0), a0), polar(r0, h(r0), a1),
                        polar(r1, h(r1), a1), polar(r1, h(r1), a0));
                // back shell, slightly below the reflector
                MeshBuilder.quad(DISH, BACK, 0, -1, 0, polar(r0, h(r0) - 0.03f, a0), polar(r0, h(r0) - 0.03f, a1),
                        polar(r1, h(r1) - 0.03f, a1), polar(r1, h(r1) - 0.03f, a0));
            }
        }
        prism(DISH, DISH_R + 0.02f, h(DISH_R) - 0.05f, h(DISH_R) + 0.02f, segments, RIM, -1);
        prism(DISH, 0.1f, -0.14f, 0.0f, 8, BACK, BACK);
        float[] focus = {0, DISH_F, 0};
        for (int k = 0; k < 3; k++) {
            float a = k * Mth.TWO_PI / 3 + Mth.HALF_PI;
            strut(DISH, polar(DISH_R * 0.85f, h(DISH_R * 0.85f), a), focus, 0.012f, BACK);
        }
        box(DISH, -0.04f, DISH_F - 0.02f, -0.04f, 0.04f, DISH_F + 0.05f, 0.04f, RIM);
    }

    private static float h(float r) {
        return r * r / (4 * DISH_F);
    }

    public TargetingArrayRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(TargetingArrayBlockEntity array, float partialTick, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        if (array.getLevel() == null) return;
        boolean active = array.getBlockState().getValue(OwnedMachineBlock.ACTIVE);
        float time = array.getLevel().getGameTime() + partialTick;
        float found = array.foundGlow(time);
        Direction facing = array.getBlockState().getValue(OwnedMachineBlock.FACING);
        // dishes first: switching render types ends the previous buffer
        if (array.isStation()) renderDishes(array, facing, active, time, pose, buffers);
        VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
        float bright = active ? 1.0f : 0.45f;

        pose.pushPose();
        if (array.isStation()) {
            BlockPos roof = TargetingArrayBlockEntity.roof(BlockPos.ZERO, facing);
            pose.translate(roof.getX() + 0.5, roof.getY() + ROOF_Y, roof.getZ() + 0.5);
            pose.scale(ROOF_SCALE, ROOF_SCALE, ROOF_SCALE);
        } else {
            pose.translate(0.5, CENTER_Y, 0.5);
        }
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

    /** Relay dishes, all eased toward one aim: a seeded sky target per {@link #RETARGET_TICKS} while scanning. */
    private static void renderDishes(TargetingArrayBlockEntity array, Direction facing, boolean active, float time,
            PoseStack pose, MultiBufferSource buffers) {
        if (array.relays().isEmpty()) return;
        float targetYaw, targetElevation;
        if (active) {
            int k = Mth.floor(time / RETARGET_TICKS);
            RandomSource random = RandomSource.create(k * 341873128712L + array.getBlockPos().asLong());
            targetYaw = random.nextFloat() * Mth.TWO_PI;
            targetElevation = (25 + random.nextFloat() * 45) * Mth.DEG_TO_RAD;
        } else {
            Direction back = facing.getOpposite();
            targetYaw = (float) Mth.atan2(back.getStepZ(), back.getStepX());
            targetElevation = 55 * Mth.DEG_TO_RAD;
        }
        if (Float.isNaN(array.aimYaw)) {
            array.aimYaw = targetYaw;
            array.aimElevation = targetElevation;
        } else {
            float f = 1 - (float) Math.exp(-Mth.clamp(time - array.aimTime, 0, 10) * 0.05f);
            array.aimYaw += Mth.wrapDegrees((targetYaw - array.aimYaw) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD * f;
            array.aimElevation += (targetElevation - array.aimElevation) * f;
        }
        array.aimTime = time;
        float yaw = array.aimYaw, tilt = Mth.HALF_PI - array.aimElevation;
        Quaternionf aim = new Quaternionf().rotateAxis(tilt, Mth.sin(yaw), 0, -Mth.cos(yaw));

        BlockPos origin = array.getBlockPos();
        VertexConsumer solid = buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE));
        for (BlockPos relay : array.relays()) {
            pose.pushPose();
            pose.translate(relay.getX() - origin.getX() + 0.5, relay.getY() - origin.getY() + PIVOT, relay.getZ() - origin.getZ() + 0.5);
            pose.mulPose(aim);
            emit(solid, pose.last(), DISH, LevelRenderer.getLightColor(array.getLevel(), relay));
            pose.popPose();
        }
        // glowing feeds, in one go after the solid pass
        VertexConsumer glow = buffers.getBuffer(RenderType.lightning());
        float blink = active ? 0.6f + 0.4f * Mth.sin(time * 0.4f) : 0.35f;
        for (BlockPos relay : array.relays()) {
            pose.pushPose();
            pose.translate(relay.getX() - origin.getX() + 0.5, relay.getY() - origin.getY() + PIVOT, relay.getZ() - origin.getZ() + 0.5);
            pose.mulPose(aim);
            cube(glow, pose, 0, DISH_F + 0.015f, 0, 0.05f, 79, 216, 255, (int) (200 * blink));
            pose.popPose();
        }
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
        // the station's roof hologram and the relays around it
        return new AABB(array.getBlockPos()).inflate(6, 0, 6).expandTowards(0, 4, 0);
    }
}
