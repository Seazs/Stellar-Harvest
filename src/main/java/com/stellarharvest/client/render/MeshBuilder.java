package com.stellarharvest.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;

/**
 * Small vertex-colored meshes for block entity renderers: quads stored as float[16] (four corners, normal, rgb),
 * built once or per frame and drawn with {@link #emit}, usually into {@code entityCutoutNoCull(white.png)}.
 */
public final class MeshBuilder {
    private MeshBuilder() {}
    public static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    public static float[] polar(float r, float y, float angle) {
        return new float[] {r * Mth.cos(angle), y, r * Mth.sin(angle)};
    }

    /** A quad (or a triangle with a repeated corner); its normal is oriented along the hint (the visible side). */
    public static void quad(List<float[]> out, int color, float hx, float hy, float hz, float[] a, float[] b, float[] c, float[] d) {
        float ux = c[0] - a[0], uy = c[1] - a[1], uz = c[2] - a[2];
        float vx = d[0] - b[0], vy = d[1] - b[1], vz = d[2] - b[2];
        float nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
        float len = Mth.sqrt(nx * nx + ny * ny + nz * nz);
        if (len < 1e-6f) return;
        if (nx * hx + ny * hy + nz * hz < 0) len = -len;
        out.add(new float[] {a[0], a[1], a[2], b[0], b[1], b[2], c[0], c[1], c[2], d[0], d[1], d[2],
                nx / len, ny / len, nz / len, color});
    }

    /** Vertical prism around the y axis; capColor < 0: no caps. */
    public static void prism(List<float[]> out, float r, float y0, float y1, int sides, int color, int capColor) {
        float da = Mth.TWO_PI / sides;
        float[] bottomCenter = {0, y0, 0}, topCenter = {0, y1, 0};
        for (int j = 0; j < sides; j++) {
            float a0 = j * da, a1 = a0 + da, am = a0 + da / 2;
            quad(out, color, Mth.cos(am), 0, Mth.sin(am), polar(r, y0, a0), polar(r, y0, a1), polar(r, y1, a1), polar(r, y1, a0));
            if (capColor >= 0) {
                quad(out, capColor, 0, 1, 0, topCenter, topCenter, polar(r, y1, a1), polar(r, y1, a0));
                quad(out, capColor, 0, -1, 0, bottomCenter, bottomCenter, polar(r, y0, a0), polar(r, y0, a1));
            }
        }
    }

    public static void box(List<float[]> out, float x0, float y0, float z0, float x1, float y1, float z1, int color) {
        float[] a = {x0, y0, z0}, b = {x1, y0, z0}, c = {x1, y0, z1}, d = {x0, y0, z1};
        float[] e = {x0, y1, z0}, f = {x1, y1, z0}, g = {x1, y1, z1}, h = {x0, y1, z1};
        quad(out, color, 0, -1, 0, a, b, c, d);
        quad(out, color, 0, 1, 0, e, h, g, f);
        quad(out, color, 0, 0, -1, a, e, f, b);
        quad(out, color, 0, 0, 1, d, c, g, h);
        quad(out, color, -1, 0, 0, a, d, h, e);
        quad(out, color, 1, 0, 0, b, f, g, c);
    }

    /** Square beam of half-width w from a to b. */
    public static void strut(List<float[]> out, float[] a, float[] b, float w, int color) {
        float dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
        float l = Mth.sqrt(dx * dx + dy * dy + dz * dz);
        dx /= l;
        dy /= l;
        dz /= l;
        // u = d x up, v = u x d
        float ux = -dz, uy = 0, uz = dx;
        float ul = Mth.sqrt(ux * ux + uz * uz);
        if (ul < 1e-4f) {
            // vertical beam: any horizontal side vector
            ux = 1;
            uz = 0;
            ul = 1;
        }
        ux /= ul;
        uz /= ul;
        float vx = uy * dz - uz * dy, vy = uz * dx - ux * dz, vz = ux * dy - uy * dx;
        float[][] offsets = {{ux + vx, uy + vy, uz + vz}, {-ux + vx, -uy + vy, -uz + vz},
                {-ux - vx, -uy - vy, -uz - vz}, {ux - vx, uy - vy, uz - vz}};
        for (int i = 0; i < 4; i++) {
            float[] o0 = offsets[i], o1 = offsets[(i + 1) % 4];
            float[] p0 = {a[0] + o0[0] * w, a[1] + o0[1] * w, a[2] + o0[2] * w};
            float[] p1 = {a[0] + o1[0] * w, a[1] + o1[1] * w, a[2] + o1[2] * w};
            float[] q1 = {b[0] + o1[0] * w, b[1] + o1[1] * w, b[2] + o1[2] * w};
            float[] q0 = {b[0] + o0[0] * w, b[1] + o0[1] * w, b[2] + o0[2] * w};
            quad(out, color, o0[0] + o1[0], o0[1] + o1[1], o0[2] + o1[2], p0, p1, q1, q0);
        }
    }

    /** Cone around the y axis from radius r at y0 to a point at y1. */
    public static void cone(List<float[]> out, float r, float y0, float y1, int sides, int color) {
        float da = Mth.TWO_PI / sides;
        float[] apex = {0, y1, 0};
        for (int j = 0; j < sides; j++) {
            float a0 = j * da, a1 = a0 + da, am = a0 + da / 2;
            quad(out, color, Mth.cos(am), r / (y1 - y0), Mth.sin(am), polar(r, y0, a0), polar(r, y0, a1), apex, apex);
        }
    }

    /** Offsets every quad of {@code src} by (x, y, z) into {@code out}. */
    public static void translated(List<float[]> out, List<float[]> src, float x, float y, float z) {
        for (float[] q : src) {
            float[] c = q.clone();
            for (int v = 0; v < 4; v++) {
                c[v * 3] += x;
                c[v * 3 + 1] += y;
                c[v * 3 + 2] += z;
            }
            out.add(c);
        }
    }

    public static void emit(VertexConsumer vc, PoseStack.Pose last, List<float[]> quads, int light) {
        for (float[] q : quads) {
            int c = (int) q[15];
            int r = (c >> 16) & 0xFF, g = (c >> 8) & 0xFF, b = c & 0xFF;
            for (int v = 0; v < 4; v++) {
                vc.addVertex(last, q[v * 3], q[v * 3 + 1], q[v * 3 + 2]).setColor(r, g, b, 255).setUv(0.5f, 0.5f)
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(last, q[12], q[13], q[14]);
            }
        }
    }
}
