package com.stellarharvest.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.stellarharvest.block.OwnedMachineBlock;
import com.stellarharvest.block.entity.FleetTerminalBlockEntity;
import com.stellarharvest.util.Format;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Live display on the console's screen (upper half): fleet rate, drones in orbit and a bar graph of the last
 * samples, or a blinking alert when the owner has no active receiver. Drawn full-bright, only within 24 blocks.
 */
public class FleetTerminalRenderer implements BlockEntityRenderer<FleetTerminalBlockEntity> {
    /** Glass of the screen bezel (north face of the upper half, z = 5): x 3..14, y 3..14, in texels. */
    private static final float SCREEN_LEFT = 14 / 16f, SCREEN_TOP = 1 + 14 / 16f, SCREEN_Z = 5 / 16f - 0.004f;
    /** Pixels of the display per texel. */
    private static final int PX = 8;
    private static final int W = 11 * PX, H = 11 * PX;
    private static final int ACCENT = 0xFF6AA8FF, TEXT = 0xFFE8F2FF, DIM = 0xFF8FA3BC, GOOD = 0xFF5BE37A, BAD = 0xFFFF5A5A;
    private static final double MAX_DISTANCE_SQ = 24 * 24;

    private final Font font;

    public FleetTerminalRenderer(BlockEntityRendererProvider.Context context) {
        this.font = context.getFont();
    }

    @Override
    public void render(FleetTerminalBlockEntity terminal, float partialTick, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        if (terminal.getLevel() == null) return;
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        if (camera.distanceToSqr(terminal.getBlockPos().getCenter()) > MAX_DISTANCE_SQ) return;
        Direction facing = terminal.getBlockState().getValue(OwnedMachineBlock.FACING);
        float time = terminal.getLevel().getGameTime() + partialTick;

        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-((facing.toYRot() + 180) % 360)));
        pose.translate(-0.5, 0, -0.5);
        pose.translate(SCREEN_LEFT, SCREEN_TOP, SCREEN_Z);
        pose.mulPose(Axis.YP.rotationDegrees(180));
        pose.scale(1 / 16f / PX, -1 / 16f / PX, 1 / 16f / PX);
        Matrix4f matrix = pose.last().pose();
        int full = LightTexture.FULL_BRIGHT;

        text(Component.translatable("gui.stellarharvest.console.title"), 4, 4, 0.75f, ACCENT, pose, buffers);
        boolean blink = ((int) (time / 10)) % 2 == 0;
        if (!terminal.hasReceiver()) {
            int dot = blink ? BAD : 0xFF5A2020;
            rect(buffers, matrix, W - 10, 4, W - 5, 9, dot, full);
            text(Component.translatable("gui.stellarharvest.console.no_receiver"), 4, 30, 0.75f, blink ? BAD : DIM, pose, buffers);
        } else {
            rect(buffers, matrix, W - 10, 4, W - 5, 9, GOOD, full);
            text(Component.literal(Format.rate(terminal.rate())), 4, 16, 1.25f, TEXT, pose, buffers);
            text(Component.translatable("gui.stellarharvest.console.drones", Format.compact(terminal.robots())), 4, 32, 0.75f,
                    DIM, pose, buffers);
        }
        graph(terminal.history(), buffers, matrix, full);
        pose.popPose();
    }

    private void graph(float[] history, MultiBufferSource buffers, Matrix4f matrix, int light) {
        float max = 0;
        for (float v : history) max = Math.max(max, v);
        int left = 4, bottom = H - 4, height = 30, bar = (W - 8) / history.length;
        rect(buffers, matrix, left, bottom, W - 4, bottom + 1, 0xFF2A3A50, light);
        if (max <= 0) return;
        for (int i = 0; i < history.length; i++) {
            int h = Math.max(1, Math.round(history[i] / max * height));
            int x = left + i * bar;
            rect(buffers, matrix, x, bottom - h, x + bar - 1, bottom, i == history.length - 1 ? GOOD : ACCENT, light);
        }
    }

    private void text(Component text, int x, int y, float scale, int color, PoseStack pose, MultiBufferSource buffers) {
        pose.pushPose();
        pose.translate(x, y, 0.5f);
        pose.scale(scale, scale, 1);
        float room = (W - x - 12) / scale;
        float width = font.width(text);
        if (width > room) pose.scale(room / width, room / width, 1);
        font.drawInBatch(text, 0, 0, color, false, pose.last().pose(), buffers, Font.DisplayMode.POLYGON_OFFSET, 0,
                LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    private static void rect(MultiBufferSource buffers, Matrix4f m, float x0, float y0, float x1, float y1, int argb, int light) {
        VertexConsumer vc = buffers.getBuffer(RenderType.textBackground());
        int a = argb >>> 24, r = (argb >> 16) & 0xFF, g = (argb >> 8) & 0xFF, b = argb & 0xFF;
        // both windings, so the quad shows whatever culling the render type applies
        float[][] corners = {{x0, y0}, {x0, y1}, {x1, y1}, {x1, y0}};
        for (int i = 0; i < 4; i++) vc.addVertex(m, corners[i][0], corners[i][1], 0.25f).setColor(r, g, b, a).setLight(light);
        for (int i = 3; i >= 0; i--) vc.addVertex(m, corners[i][0], corners[i][1], 0.25f).setColor(r, g, b, a).setLight(light);
    }

    @Override
    public AABB getRenderBoundingBox(FleetTerminalBlockEntity terminal) {
        return new AABB(terminal.getBlockPos()).expandTowards(0, 1, 0);
    }
}
