package com.stellarharvest.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.stellarharvest.StellarHarvest;
import com.stellarharvest.block.entity.OrbitalLauncherBlockEntity;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;

/**
 * Launch animation of the Orbital Launcher and the launch pad, played when the server sends
 * {@link OrbitalLauncherBlockEntity#EVENT_LAUNCH} (at most once every 1.5 s, overlapping): a capsule rises out of the launch well
 * (or the launcher's top) during a short ignition with a smoke ring, then accelerates into the sky on a flame trail.
 * The capsule is a small octagonal rocket drawn with vertex colors; flame and halo use the additive render type.
 */
public class LaunchRenderer<T extends OrbitalLauncherBlockEntity> implements BlockEntityRenderer<T> {
    private static final ResourceLocation WHITE = StellarHarvest.id("textures/misc/white.png");
    /** Ticks of ignition (capsule rising out of the well), then of flight. */
    public static final int IGNITION = 14, FLIGHT = 72, DURATION = IGNITION + FLIGHT;
    /** Altitude reached at the end of the flight, in blocks (scaled by the capsule size). */
    private static final float CEILING = 110;
    /** Takeoff angle range in degrees (from the launch event's seed). */
    private static final float MIN_ANGLE = 2, MAX_ANGLE = 7;
    private static final int BODY = 0xF2F4F7, BAND = 0xFF8A2E, DARK = 0x6B7280, WINDOW = 0x4FD8FF;

    public LaunchRenderer(BlockEntityRendererProvider.Context context) {}

    /** Capsule base height above the origin block's top, in blocks, at time t (ticks since the launch). */
    public static float altitude(float t, float scale) {
        if (t < IGNITION) return (t / IGNITION - 1) * 0.9f * scale;
        float f = (t - IGNITION) / FLIGHT;
        return f * f * CEILING * scale;
    }

    @Override
    public void render(T launcher, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = launcher.getLevel();
        if (level == null) return;
        long tick = level.getGameTime();
        // particles once per tick, for every capsule in the air
        boolean particles = launcher.lastParticleTick != tick;
        launcher.lastParticleTick = tick;
        for (OrbitalLauncherBlockEntity.Launch launch : launcher.launches()) {
            float t = tick - launch.start() + partialTick;
            if (t >= 0 && t <= DURATION) renderLaunch(launcher, launch.seed(), t, particles, level, pose, buffers);
        }
    }

    private void renderLaunch(T launcher, int seed, float t, boolean particles, Level level, PoseStack pose,
            MultiBufferSource buffers) {
        float scale = launcher.launchScale();
        BlockPos origin = launcher.launchOrigin();
        BlockPos self = launcher.getBlockPos();
        float alt = altitude(t, scale);
        // takeoff angle from the seed: any heading, MIN_ANGLE to MAX_ANGLE off vertical, leaning in right after liftoff
        float heading = (seed & 15) / 16f * Mth.TWO_PI;
        float angle = MIN_ANGLE + ((seed >> 4) & 15) / 15f * (MAX_ANGLE - MIN_ANGLE);
        float lean = t <= IGNITION ? 0 : angle * Math.min(1, (t - IGNITION) / 6);
        double[] at = position(origin, t, scale, heading, angle);
        double ox = at[0], oy = origin.getY() + 1.0, oz = at[2];
        if (particles) spawnParticles(launcher, level, t, position(origin, t - 1, scale, heading, angle), at, scale);

        pose.pushPose();
        pose.translate(ox - self.getX(), oy - self.getY() + alt, oz - self.getZ());
        pose.scale(scale, scale, scale);
        // lean toward the heading (rotation about the horizontal axis across it)
        if (lean > 0) pose.mulPose(new Quaternionf().rotateAxis(lean * Mth.DEG_TO_RAD, Mth.sin(heading), 0, -Mth.cos(heading)));
        // a slight sway once airborne
        if (t > IGNITION) pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(Mth.sin(t * 0.3f) * 1.5f));
        int capsuleLight = LevelRenderer.getLightColor(level, BlockPos.containing(ox, oy + alt + 0.5, oz));
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE));
        PoseStack.Pose last = pose.last();
        prism(vc, last, 0.10f, 0.0f, 0.06f, DARK, capsuleLight);      // nozzle
        prism(vc, last, 0.17f, 0.06f, 0.55f, BODY, capsuleLight);     // body
        prism(vc, last, 0.175f, 0.40f, 0.47f, BAND, capsuleLight);    // band
        prism(vc, last, 0.176f, 0.30f, 0.36f, WINDOW, LightTexture.FULL_BRIGHT); // lit window ring
        cone(vc, last, 0.17f, 0.55f, 0.82f, BODY, capsuleLight);      // nose
        for (int i = 0; i < 4; i++) fin(vc, last, i * Mth.HALF_PI + Mth.PI / 4, capsuleLight);
        // flame: flickering additive stack under the nozzle, longer once airborne
        VertexConsumer glow = buffers.getBuffer(RenderType.lightning());
        float len = (t < IGNITION ? 0.35f + 0.4f * t / IGNITION : 1.1f) * (0.85f + 0.15f * Mth.sin(t * 2.3f));
        for (int i = 0; i < 6; i++) {
            float f = i / 6f;
            float y = -f * len;
            float s = 0.09f * (1 - f * 0.7f);
            int g = (int) Mth.lerp(f, 230, 90);
            TargetingArrayRenderer.cube(glow, pose, 0, y - s, 0, s, 255, g, 40, (int) (200 * (1 - f)));
        }
        TargetingArrayRenderer.cube(glow, pose, 0, -0.05f, 0, 0.16f, 255, 170, 60, 60);
        pose.popPose();
    }

    /** Capsule base position at time t: altitude plus the drift of its takeoff angle. */
    private static double[] position(BlockPos origin, float t, float scale, float heading, float angle) {
        float alt = altitude(t, scale);
        float drift = Math.max(0, alt) * (float) Math.tan(Math.toRadians(angle));
        return new double[] {origin.getX() + 0.5 + Mth.cos(heading) * drift, origin.getY() + 1.0 + alt,
                origin.getZ() + 0.5 + Mth.sin(heading) * drift};
    }

    /**
     * Smoke ring during ignition, then a flame and smoke trail along the whole climb. Trail particles are "always
     * visible" (not dropped past 32 blocks from the camera) and fill the path flown since the last tick, so the trail
     * stays continuous as the capsule speeds up.
     */
    private static void spawnParticles(OrbitalLauncherBlockEntity launcher, Level level, float t, double[] from,
            double[] to, float scale) {
        var random = level.getRandom();
        if (t < IGNITION + 4) {
            // smoke ring rolling out over the pad
            BlockPos o = launcher.launchOrigin();
            double gx = o.getX() + 0.5, gy = o.getY() + 1.05, gz = o.getZ() + 0.5;
            for (int i = 0; i < 4; i++) {
                double a = random.nextDouble() * Mth.TWO_PI;
                double v = 0.08 * scale + random.nextDouble() * 0.05;
                level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, gx, gy, gz, Math.cos(a) * v, 0.01, Math.sin(a) * v);
            }
        }
        double step = Math.max(Math.abs(to[1] - from[1]), 0.01);
        int samples = t <= IGNITION ? 1 : Math.min(10, (int) Math.ceil(step / 0.6));
        for (int s = 0; s < samples; s++) {
            double f = samples == 1 ? 1 : (s + 1) / (double) samples;
            double x = Mth.lerp(f, from[0], to[0]), y = Mth.lerp(f, from[1], to[1]), z = Mth.lerp(f, from[2], to[2]);
            level.addAlwaysVisibleParticle(ParticleTypes.FLAME, x + (random.nextDouble() - 0.5) * 0.1 * scale,
                    y - 0.1 * scale, z + (random.nextDouble() - 0.5) * 0.1 * scale, 0, -0.08, 0);
            if (t > IGNITION) level.addAlwaysVisibleParticle(ParticleTypes.LARGE_SMOKE, x, y - 0.3 * scale, z, 0, 0.02, 0);
        }
    }

    // ------------------------------------------------------------------ geometry (unit: one capsule, base at y = 0)
    private static final int SIDES = 8;

    private static void prism(VertexConsumer vc, PoseStack.Pose p, float r, float y0, float y1, int color, int light) {
        for (int i = 0; i < SIDES; i++) {
            float a0 = i * Mth.TWO_PI / SIDES, a1 = (i + 1) * Mth.TWO_PI / SIDES, am = (a0 + a1) / 2;
            float x0 = Mth.cos(a0) * r, z0 = Mth.sin(a0) * r, x1 = Mth.cos(a1) * r, z1 = Mth.sin(a1) * r;
            quad(vc, p, color, light, Mth.cos(am), 0, Mth.sin(am),
                    x0, y0, z0, x1, y0, z1, x1, y1, z1, x0, y1, z0);
            quad(vc, p, color, light, 0, -1, 0, 0, y0, 0, x0, y0, z0, x1, y0, z1, 0, y0, 0);
            quad(vc, p, color, light, 0, 1, 0, 0, y1, 0, x1, y1, z1, x0, y1, z0, 0, y1, 0);
        }
    }

    private static void cone(VertexConsumer vc, PoseStack.Pose p, float r, float y0, float y1, int color, int light) {
        for (int i = 0; i < SIDES; i++) {
            float a0 = i * Mth.TWO_PI / SIDES, a1 = (i + 1) * Mth.TWO_PI / SIDES, am = (a0 + a1) / 2;
            float x0 = Mth.cos(a0) * r, z0 = Mth.sin(a0) * r, x1 = Mth.cos(a1) * r, z1 = Mth.sin(a1) * r;
            quad(vc, p, color, light, Mth.cos(am) * 0.8f, 0.6f, Mth.sin(am) * 0.8f,
                    x0, y0, z0, x1, y0, z1, 0, y1, 0, 0, y1, 0);
        }
    }

    private static void fin(VertexConsumer vc, PoseStack.Pose p, float angle, int light) {
        float c = Mth.cos(angle), s = Mth.sin(angle);
        float r0 = 0.15f, r1 = 0.30f, w = 0.015f;
        // a thin triangular plate: outer edge from y 0 to 0.12, joining the body up to 0.28
        float[][] pts = {{r0, 0.0f}, {r1, 0.0f}, {r1, 0.10f}, {r0, 0.28f}};
        for (int side = -1; side <= 1; side += 2) {
            float ox = -s * w * side, oz = c * w * side;
            quad(vc, p, DARK, light, -s * side, 0, c * side,
                    c * pts[0][0] + ox, pts[0][1], s * pts[0][0] + oz, c * pts[1][0] + ox, pts[1][1], s * pts[1][0] + oz,
                    c * pts[2][0] + ox, pts[2][1], s * pts[2][0] + oz, c * pts[3][0] + ox, pts[3][1], s * pts[3][0] + oz);
        }
    }

    private static void quad(VertexConsumer vc, PoseStack.Pose p, int color, int light, float nx, float ny, float nz,
            float... v) {
        int r = (color >> 16) & 0xFF, g = (color >> 8) & 0xFF, b = color & 0xFF;
        for (int i = 0; i < 4; i++) {
            vc.addVertex(p, v[i * 3], v[i * 3 + 1], v[i * 3 + 2]).setColor(r, g, b, 255).setUv(0.5f, 0.5f)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, nx, ny, nz);
        }
    }

    @Override
    public AABB getRenderBoundingBox(T launcher) {
        BlockPos o = launcher.launchOrigin();
        float drift = CEILING * (float) Math.tan(Math.toRadians(MAX_ANGLE));
        return new AABB(o).inflate(1.5 + drift, 0, 1.5 + drift).expandTowards(0, CEILING + 3, 0).minmax(new AABB(launcher.getBlockPos()));
    }

    @Override
    public boolean shouldRenderOffScreen(T launcher) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }
}
