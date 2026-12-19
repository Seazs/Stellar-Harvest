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
 * Launch animation of the Orbital Launcher and the launch complex, played when the server sends
 * {@link OrbitalLauncherBlockEntity#EVENT_LAUNCH} (at most once every 1.5 s, overlapping).
 * <ul>
 *   <li>Single-block launcher: a small capsule rises out of the block's top during a short ignition with a smoke
 *   ring, then accelerates into the sky.</li>
 *   <li>Launch complex ({@link OrbitalLauncherBlockEntity#largeRocket()}): a tall rocket rises out of the well (the
 *   elevator), waits on the launch table while its engine lights up, smoke and steam pouring out of the flame
 *   trenches, then lifts off.</li>
 * </ul>
 * Each flight leans 2°-7° toward a heading seeded by the event and leaves a flame and smoke trail up to the ceiling.
 * Vehicles are drawn with vertex colors; flames use the additive render type.
 */
public class LaunchRenderer<T extends OrbitalLauncherBlockEntity> implements BlockEntityRenderer<T> {
    protected static final ResourceLocation WHITE = StellarHarvest.id("textures/misc/white.png");
    /** Ticks of the climb from liftoff to the ceiling. */
    public static final int FLIGHT = 72;
    /** Takeoff angle range in degrees (from the launch event's seed). */
    private static final float MIN_ANGLE = 2, MAX_ANGLE = 7;
    private static final int BODY = 0xF2F4F7, BAND = 0xFF8A2E, DARK = 0x6B7280, WINDOW = 0x4FD8FF;

    /**
     * Timeline and size of one kind of vehicle: rise out of the origin over {@code rise} ticks from {@code depth}
     * below its top, wait {@code hold} ticks, engine lit from {@code ignite}; then climb to {@code ceiling}.
     */
    protected record Profile(int rise, int hold, int ignite, float depth, float ceiling, float flame) {
        int liftoff() {
            return rise + hold;
        }

        int duration() {
            return liftoff() + FLIGHT;
        }

        /** Height of the vehicle's base above the origin's top, in blocks, t ticks after the launch. */
        float altitude(float t) {
            if (t < rise) return (t / rise - 1) * depth;
            if (t < liftoff()) return 0;
            float f = (t - liftoff()) / FLIGHT;
            return f * f * ceiling;
        }
    }

    /** Rocket of the launch complex: 4.7 blocks tall. */
    protected static final Profile ROCKET = new Profile(18, 12, 18, 4.7f, 130, 2.6f);
    protected static final float ROCKET_HEIGHT = 4.7f;

    public LaunchRenderer(BlockEntityRendererProvider.Context context) {}

    protected static Profile profile(OrbitalLauncherBlockEntity launcher) {
        if (launcher.largeRocket()) return ROCKET;
        float s = launcher.launchScale();
        return new Profile(14, 0, 0, 0.9f * s, 110 * s, s);
    }

    @Override
    public void render(T launcher, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = launcher.getLevel();
        if (level == null) return;
        long tick = level.getGameTime();
        // particles once per tick, for every vehicle in the air
        boolean particles = launcher.lastParticleTick != tick;
        launcher.lastParticleTick = tick;
        Profile profile = profile(launcher);
        for (OrbitalLauncherBlockEntity.Launch launch : launcher.launches()) {
            float t = tick - launch.start() + partialTick;
            if (t >= 0 && t <= profile.duration()) {
                renderLaunch(launcher, profile, launch.seed(), t, particles, level, pose, buffers);
            }
        }
    }

    private void renderLaunch(T launcher, Profile profile, int seed, float t, boolean particles, Level level,
            PoseStack pose, MultiBufferSource buffers) {
        BlockPos origin = launcher.launchOrigin();
        BlockPos self = launcher.getBlockPos();
        float alt = profile.altitude(t);
        // takeoff angle from the seed: any heading, MIN_ANGLE to MAX_ANGLE off vertical, leaning in right after liftoff
        float heading = (seed & 15) / 16f * Mth.TWO_PI;
        float angle = MIN_ANGLE + ((seed >> 4) & 15) / 15f * (MAX_ANGLE - MIN_ANGLE);
        float flying = t - profile.liftoff();
        float lean = flying <= 0 ? 0 : angle * Math.min(1, flying / 6);
        double[] at = position(profile, origin, t, heading, angle);
        if (particles) {
            spawnParticles(launcher, profile, level, t, position(profile, origin, t - 1, heading, angle), at);
        }

        pose.pushPose();
        pose.translate(at[0] - self.getX(), at[1] - self.getY(), at[2] - self.getZ());
        if (lean > 0) pose.mulPose(new Quaternionf().rotateAxis(lean * Mth.DEG_TO_RAD, Mth.sin(heading), 0, -Mth.cos(heading)));
        if (flying > 0) pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(Mth.sin(t * 0.3f) * 1.5f));
        int vehicleLight = LevelRenderer.getLightColor(level, BlockPos.containing(at[0], at[1] + 0.5, at[2]));
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE));
        if (launcher.largeRocket()) {
            rocket(vc, pose.last(), vehicleLight);
        } else {
            pose.pushPose();
            pose.scale(profile.flame(), profile.flame(), profile.flame());
            capsule(vc, pose.last(), vehicleLight);
            pose.popPose();
        }
        // flame: flickering additive stack under the nozzle, growing during ignition
        if (t >= profile.ignite()) {
            VertexConsumer glow = buffers.getBuffer(RenderType.lightning());
            int lit = profile.liftoff() - profile.ignite();
            float grow = flying > 0 || lit <= 0 ? 1 : 0.3f + 0.7f * (t - profile.ignite()) / lit;
            float len = (flying > 0 ? 1.1f : 0.35f + 0.4f * grow) * (0.85f + 0.15f * Mth.sin(t * 2.3f)) * profile.flame();
            float size = profile.flame();
            for (int i = 0; i < 6; i++) {
                float f = i / 6f;
                float y = -f * len;
                float s = 0.09f * size * (1 - f * 0.7f);
                int g = (int) Mth.lerp(f, 230, 90);
                TargetingArrayRenderer.cube(glow, pose, 0, y - s, 0, s, 255, g, 40, (int) (200 * (1 - f)));
            }
            TargetingArrayRenderer.cube(glow, pose, 0, -0.05f * size, 0, 0.16f * size, 255, 170, 60, 60);
        }
        pose.popPose();
    }

    /** Vehicle base position at time t: altitude plus the drift of its takeoff angle. */
    private static double[] position(Profile profile, BlockPos origin, float t, float heading, float angle) {
        float alt = profile.altitude(t);
        float drift = Math.max(0, alt) * (float) Math.tan(Math.toRadians(angle));
        return new double[] {origin.getX() + 0.5 + Mth.cos(heading) * drift, origin.getY() + 1.0 + alt,
                origin.getZ() + 0.5 + Mth.sin(heading) * drift};
    }

    /**
     * Ignition smoke (a ring over the launcher, or smoke and steam out of the complex's four flame trenches), then a
     * flame and smoke trail along the whole climb. Trail particles are "always visible" (not dropped past 32 blocks
     * from the camera) and fill the path flown since the last tick, so the trail stays continuous as it speeds up.
     */
    private static void spawnParticles(OrbitalLauncherBlockEntity launcher, Profile profile, Level level, float t,
            double[] from, double[] to) {
        var random = level.getRandom();
        BlockPos o = launcher.launchOrigin();
        float size = profile.flame();
        if (t >= profile.ignite() && t < profile.liftoff() + 6) {
            if (launcher.largeRocket()) {
                // the trench cross runs under the well, one block down
                double gx = o.getX() + 0.5, gy = o.getY() - 0.5, gz = o.getZ() + 0.5;
                for (int side = 0; side < 4; side++) {
                    double dx = side == 0 ? 1 : side == 1 ? -1 : 0, dz = side == 2 ? 1 : side == 3 ? -1 : 0;
                    double v = 0.25 + random.nextDouble() * 0.15;
                    level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, gx + dx * 1.2, gy, gz + dz * 1.2,
                            dx * v + (random.nextDouble() - 0.5) * 0.05, 0.02, dz * v + (random.nextDouble() - 0.5) * 0.05);
                    level.addAlwaysVisibleParticle(ParticleTypes.CLOUD, gx + dx * 1.4, gy, gz + dz * 1.4,
                            dx * v * 0.6, 0.05, dz * v * 0.6);
                }
            } else {
                double gx = o.getX() + 0.5, gy = o.getY() + 1.05, gz = o.getZ() + 0.5;
                for (int i = 0; i < 4; i++) {
                    double a = random.nextDouble() * Mth.TWO_PI;
                    double v = 0.08 * size + random.nextDouble() * 0.05;
                    level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, gx, gy, gz, Math.cos(a) * v, 0.01, Math.sin(a) * v);
                }
            }
        }
        if (t < profile.ignite()) return;
        boolean flying = t > profile.liftoff();
        double step = Math.max(Math.abs(to[1] - from[1]), 0.01);
        int samples = flying ? Math.min(10, (int) Math.ceil(step / 0.6)) : 1;
        double spread = 0.1 * size;
        for (int s = 0; s < samples; s++) {
            double f = samples == 1 ? 1 : (s + 1) / (double) samples;
            double x = Mth.lerp(f, from[0], to[0]), y = Mth.lerp(f, from[1], to[1]), z = Mth.lerp(f, from[2], to[2]);
            level.addAlwaysVisibleParticle(ParticleTypes.FLAME, x + (random.nextDouble() - 0.5) * spread,
                    y - 0.1 * size, z + (random.nextDouble() - 0.5) * spread, 0, -0.08, 0);
            if (flying) level.addAlwaysVisibleParticle(ParticleTypes.LARGE_SMOKE, x, y - 0.3 * size, z, 0, 0.02, 0);
        }
    }

    // ------------------------------------------------------------------ geometry (base at y = 0)
    /** Small capsule, 0.82 tall (scaled by the launcher). */
    private static void capsule(VertexConsumer vc, PoseStack.Pose p, int light) {
        prism(vc, p, 8, 0.10f, 0.0f, 0.06f, DARK, light);      // nozzle
        prism(vc, p, 8, 0.17f, 0.06f, 0.55f, BODY, light);     // body
        prism(vc, p, 8, 0.175f, 0.40f, 0.47f, BAND, light);    // band
        prism(vc, p, 8, 0.176f, 0.30f, 0.36f, WINDOW, LightTexture.FULL_BRIGHT); // lit window ring
        cone(vc, p, 8, 0.17f, 0.55f, 0.82f, BODY, light);      // nose
        for (int i = 0; i < 4; i++) fin(vc, p, i * Mth.HALF_PI + Mth.PI / 4, 0.15f, 0.30f, 0.10f, 0.28f, 0.015f, light);
    }

    /** Launch complex rocket, ROCKET_HEIGHT tall. */
    private static void rocket(VertexConsumer vc, PoseStack.Pose p, int light) {
        prism(vc, p, 12, 0.26f, 0.0f, 0.2f, DARK, light);      // nozzle
        prism(vc, p, 12, 0.42f, 0.2f, 3.5f, BODY, light);      // body
        prism(vc, p, 12, 0.425f, 0.9f, 1.0f, BAND, light);     // lower band
        prism(vc, p, 12, 0.425f, 2.45f, 2.6f, BAND, light);    // upper band
        prism(vc, p, 12, 0.426f, 2.1f, 2.2f, WINDOW, LightTexture.FULL_BRIGHT); // lit window ring
        cone(vc, p, 12, 0.42f, 3.5f, ROCKET_HEIGHT, BODY, light); // nose
        for (int i = 0; i < 4; i++) fin(vc, p, i * Mth.HALF_PI + Mth.PI / 4, 0.38f, 0.85f, 0.35f, 1.1f, 0.04f, light);
    }

    private static void prism(VertexConsumer vc, PoseStack.Pose p, int sides, float r, float y0, float y1, int color, int light) {
        for (int i = 0; i < sides; i++) {
            float a0 = i * Mth.TWO_PI / sides, a1 = (i + 1) * Mth.TWO_PI / sides, am = (a0 + a1) / 2;
            float x0 = Mth.cos(a0) * r, z0 = Mth.sin(a0) * r, x1 = Mth.cos(a1) * r, z1 = Mth.sin(a1) * r;
            quad(vc, p, color, light, Mth.cos(am), 0, Mth.sin(am),
                    x0, y0, z0, x1, y0, z1, x1, y1, z1, x0, y1, z0);
            quad(vc, p, color, light, 0, -1, 0, 0, y0, 0, x0, y0, z0, x1, y0, z1, 0, y0, 0);
            quad(vc, p, color, light, 0, 1, 0, 0, y1, 0, x1, y1, z1, x0, y1, z0, 0, y1, 0);
        }
    }

    private static void cone(VertexConsumer vc, PoseStack.Pose p, int sides, float r, float y0, float y1, int color, int light) {
        for (int i = 0; i < sides; i++) {
            float a0 = i * Mth.TWO_PI / sides, a1 = (i + 1) * Mth.TWO_PI / sides, am = (a0 + a1) / 2;
            float x0 = Mth.cos(a0) * r, z0 = Mth.sin(a0) * r, x1 = Mth.cos(a1) * r, z1 = Mth.sin(a1) * r;
            quad(vc, p, color, light, Mth.cos(am) * 0.8f, 0.6f, Mth.sin(am) * 0.8f,
                    x0, y0, z0, x1, y0, z1, 0, y1, 0, 0, y1, 0);
        }
    }

    /** Thin fin plate: from radius r0 to r1, outer edge from y 0 to h0, joining the body up to h1. */
    private static void fin(VertexConsumer vc, PoseStack.Pose p, float angle, float r0, float r1, float h0, float h1,
            float w, int light) {
        float c = Mth.cos(angle), s = Mth.sin(angle);
        float[][] pts = {{r0, 0.0f}, {r1, 0.0f}, {r1, h0}, {r0, h1}};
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
        Profile profile = profile(launcher);
        float drift = profile.ceiling() * (float) Math.tan(Math.toRadians(MAX_ANGLE));
        return new AABB(o).inflate(1.5 + drift, profile.depth(), 1.5 + drift).expandTowards(0, profile.ceiling() + 6, 0)
                .minmax(new AABB(launcher.getBlockPos()));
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
