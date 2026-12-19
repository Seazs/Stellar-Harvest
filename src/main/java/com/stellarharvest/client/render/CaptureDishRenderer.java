package com.stellarharvest.client.render;

import static com.stellarharvest.client.render.MeshBuilder.*;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.stellarharvest.StellarHarvest;
import com.stellarharvest.block.OwnedMachineBlock;
import com.stellarharvest.block.entity.CaptureDishControllerBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Formed capture dish, drawn like a radio telescope: the stepped panels, mast and focus are hidden and replaced by a
 * wide, shallow faceted reflector with a paneled rim band and a solid back, held tilted on a yoke over the base, with a
 * quadrupod carrying the glowing focus.
 * <p>
 * Animation: a dish that forms in front of the player starts level (0°, like the blocks it was built from), tilts
 * up to {@link #TILT} over {@link #TILT_TICKS}, leaning toward the back of the controller, then turns slowly on its
 * turntable forever. A dish loaded already formed shows up tilted and turning.
 * <p>
 * Shape: all sizes are in blocks and set by the constants below; the meshes are built once.
 */
public class CaptureDishRenderer implements BlockEntityRenderer<CaptureDishControllerBlockEntity> {
    private static final ResourceLocation WHITE = StellarHarvest.id("textures/misc/white.png");

    // reflector (dish frame: vertex at the origin, axis +y)
    /** Rim radius, focal length (depth = RADIUS² / 4·FOCAL), rim band height, radius of the cabin under the dish. */
    private static final float RADIUS = 3.25f, FOCAL = 2.5f, BAND = 0.6f, HUB = 0.95f;
    private static final int RINGS = 6, SEGMENTS = 32;
    // mount (mount frame: center of the base's top face, +z = the side the dish leans to)
    /** Tilt in degrees, height of the elevation axle, distance from the axle to the dish vertex along the axis. */
    private static final float TILT = 30, PIVOT = 2.0f, VERTEX = 0.8f;
    /** Ticks to tilt from 0° to TILT, then ticks per full turn of the turntable. */
    private static final int TILT_TICKS = 80, TURN_TICKS = 1440;

    private static final int SURFACE = 0xB9C5D3, SURFACE_ALT = 0xB0BCCB, BAND_COLOR = 0xE3E7EC, LINE = 0x7D8590,
            BACK = 0xCDD3DB, CABIN = 0xECEFF2, STRUT = 0xE6E9ED, MOUNT = 0x9AA2AD, FOCUS = 0x5BE37A;

    /** x0, y0, z0, x1, y1, z1, x2, y2, z2, x3, y3, z3, nx, ny, nz, rgb. */
    private static final List<float[]> DISH = new ArrayList<>(), STAND = new ArrayList<>();

    static {
        buildDish();
        buildStand();
    }

    public CaptureDishRenderer(BlockEntityRendererProvider.Context context) {}

    private static float height(float r) {
        return r * r / (4 * FOCAL);
    }

    // ------------------------------------------------------------------ meshes
    private static void buildDish() {
        float da = Mth.TWO_PI / SEGMENTS;
        // reflector: facets in alternating shades, read as panels
        for (int i = 0; i < RINGS; i++) {
            float r0 = RADIUS * i / RINGS, r1 = RADIUS * (i + 1) / RINGS;
            for (int j = 0; j < SEGMENTS; j++) {
                float a0 = j * da, a1 = a0 + da;
                quad(DISH, (i + j) % 2 == 0 ? SURFACE : SURFACE_ALT, 0, 1, 0,
                        polar(r0, height(r0), a0), polar(r0, height(r0), a1), polar(r1, height(r1), a1), polar(r1, height(r1), a0));
            }
        }
        float rb = RADIUS + 0.03f, top = height(RADIUS) + 0.03f, bottom = height(RADIUS) - BAND;
        for (int j = 0; j < SEGMENTS; j++) {
            float a0 = j * da, a1 = a0 + da, am = a0 + da / 2;
            float cx = Mth.cos(am), cz = Mth.sin(am);
            // rim lip, band, back cone down to the cabin
            quad(DISH, LINE, 0, 1, 0, polar(RADIUS - 0.1f, top, a0), polar(RADIUS - 0.1f, top, a1), polar(rb, top, a1), polar(rb, top, a0));
            quad(DISH, BAND_COLOR, cx, 0, cz, polar(rb, bottom, a0), polar(rb, bottom, a1), polar(rb, top, a1), polar(rb, top, a0));
            quad(DISH, BACK, cx, -1, cz, polar(HUB, -0.5f, a0), polar(HUB, -0.5f, a1), polar(rb, bottom, a1), polar(rb, bottom, a0));
        }
        // band seams: a vertical line and a diagonal per panel, the diagonals zigzagging around the rim
        float rs = rb + 0.006f, w = 0.025f / rs;
        for (int k = 0; k < SEGMENTS / 2; k++) {
            float a0 = 2 * k * da;
            quad(DISH, LINE, Mth.cos(a0), 0, Mth.sin(a0),
                    polar(rs, bottom, a0 - w), polar(rs, bottom, a0 + w), polar(rs, top, a0 + w), polar(rs, top, a0 - w));
            float yStart = k % 2 == 0 ? bottom : top, yEnd = k % 2 == 0 ? top : bottom;
            for (int piece = 0; piece < 2; piece++) {
                float s0 = piece / 2f, s1 = (piece + 1) / 2f;
                float b0 = a0 + s0 * 2 * da, b1 = a0 + s1 * 2 * da;
                float y0 = Mth.lerp(s0, yStart, yEnd), y1 = Mth.lerp(s1, yStart, yEnd);
                float mid = (b0 + b1) / 2;
                quad(DISH, LINE, Mth.cos(mid), 0, Mth.sin(mid),
                        polar(rs, clamp(y0 - 0.03f, bottom, top), b0), polar(rs, clamp(y1 - 0.03f, bottom, top), b1),
                        polar(rs, clamp(y1 + 0.03f, bottom, top), b1), polar(rs, clamp(y0 + 0.03f, bottom, top), b0));
            }
        }
        // cabin under the dish, with a dark seam
        prism(DISH, HUB, -1.1f, -0.5f, SEGMENTS, CABIN, CABIN);
        prism(DISH, HUB + 0.006f, -0.83f, -0.77f, SEGMENTS, LINE, -1);
        // quadrupod to the focus housing
        float rq = RADIUS * 0.8f;
        float[] apex = {0, FOCAL + 0.1f, 0};
        for (int k = 0; k < 4; k++) {
            float a = Mth.PI / 4 + k * Mth.HALF_PI;
            strut(DISH, polar(rq, height(rq), a), apex, 0.05f, STRUT);
        }
        prism(DISH, 0.32f, FOCAL + 0.02f, FOCAL + 0.4f, 8, CABIN, LINE);
    }

    private static void buildStand() {
        prism(STAND, 1.3f, 0, 0.16f, 16, MOUNT, MOUNT);       // turntable
        prism(STAND, 0.7f, 0.16f, 0.8f, 16, LINE, LINE);      // pedestal
        box(STAND, -1.35f, 0.7f, -0.4f, 1.35f, 1.0f, 0.4f, MOUNT); // yoke base
        for (int side = -1; side <= 1; side += 2) {
            float x0 = side < 0 ? -1.35f : 1.05f, x1 = side < 0 ? -1.05f : 1.35f;
            box(STAND, x0, 0.7f, -0.4f, x1, PIVOT + 0.2f, 0.4f, MOUNT);       // arm
            float a0 = side < 0 ? -1.45f : 0.9f, a1 = side < 0 ? -0.9f : 1.45f;
            box(STAND, a0, PIVOT - 0.16f, -0.16f, a1, PIVOT + 0.16f, 0.16f, LINE); // elevation axle
        }
    }

    // ------------------------------------------------------------------ rendering
    @Override
    public void render(CaptureDishControllerBlockEntity dish, float partialTick, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        BlockPos focus = dish.clientFocus();
        if (focus == null || dish.getLevel() == null) return;
        BlockPos ctrl = dish.getBlockPos();
        BlockState state = dish.getBlockState();
        Direction lean = state.hasProperty(OwnedMachineBlock.FACING) ? state.getValue(OwnedMachineBlock.FACING).getOpposite() : Direction.NORTH;
        int dishLight = LevelRenderer.getLightColor(dish.getLevel(), focus.above());
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE));

        pose.pushPose();
        // mount frame: center of the base's top face, +z toward the lean
        pose.translate(focus.getX() - ctrl.getX() + 0.5, focus.getY() - 3 - ctrl.getY(), focus.getZ() - ctrl.getZ() + 0.5);
        long since = dish.getLevel().getGameTime() - dish.formedAt();
        float tilting = Math.min(1, (since + partialTick) / TILT_TICKS);
        float tilt = TILT * tilting * tilting * (3 - 2 * tilting);
        // turning starts once tilted; the period keeps the angle exact however long the dish has been formed
        float turn = since <= TILT_TICKS ? 0 : (((since - TILT_TICKS) % TURN_TICKS) + partialTick) / TURN_TICKS;
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(lean.getStepX(), lean.getStepZ()) + turn * Mth.TWO_PI));
        emit(vc, pose.last(), STAND, dishLight);
        // dish frame: up the axle, tilted, then along the axis to the vertex
        pose.translate(0, PIVOT, 0);
        pose.mulPose(Axis.XP.rotationDegrees(tilt));
        pose.translate(0, VERTEX, 0);
        emit(vc, pose.last(), DISH, dishLight);

        // focus under its housing: full-bright core and a pulsing additive halo
        float time = dish.getLevel().getGameTime() + partialTick;
        float fy = FOCAL - 0.2f;
        emit(vc, pose.last(), cube(0, fy, 0, 0.14f), LightTexture.FULL_BRIGHT);
        VertexConsumer glow = buffers.getBuffer(RenderType.lightning());
        float pulse = 1 + 0.08f * Mth.sin(time * 0.12f);
        TargetingArrayRenderer.cube(glow, pose, 0, fy, 0, 0.24f * pulse, 91, 227, 122, 90);
        TargetingArrayRenderer.cube(glow, pose, 0, fy, 0, 0.34f * pulse, 91, 227, 122, 35);
        pose.popPose();
    }

    private static final List<float[]> CORE = new ArrayList<>();

    private static List<float[]> cube(float x, float y, float z, float s) {
        if (CORE.isEmpty()) box(CORE, x - s, y - s, z - s, x + s, y + s, z + s, FOCUS);
        return CORE;
    }


    @Override
    public AABB getRenderBoundingBox(CaptureDishControllerBlockEntity dish) {
        BlockPos focus = dish.clientFocus();
        if (focus == null) return new AABB(dish.getBlockPos());
        return new AABB(focus).inflate(4.5, 0, 4.5).expandTowards(0, -4, 0).expandTowards(0, 3, 0);
    }

    @Override
    public boolean shouldRenderOffScreen(CaptureDishControllerBlockEntity dish) {
        return true;
    }
}
