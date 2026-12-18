package com.stellarharvest.client.screen;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Text that must stay inside its box whatever the language: shrunk to fit, then cut if still too long. */
final class ScreenText {
    /** Below this scale text gets unreadable: past it, the end is cut with an ellipsis instead. */
    private static final float MIN_SCALE = 0.6f;

    private ScreenText() {}

    /** Draws {@code text} at (x, y), never wider than {@code maxWidth}. Returns the width drawn. */
    static int fit(GuiGraphics g, Font font, Component text, int x, int y, int maxWidth, int color, boolean shadow) {
        return fit(g, font, text.getString(), x, y, maxWidth, color, shadow);
    }

    static int fit(GuiGraphics g, Font font, String text, int x, int y, int maxWidth, int color, boolean shadow) {
        int width = font.width(text);
        if (width <= maxWidth) {
            g.drawString(font, text, x, y, color, shadow);
            return width;
        }
        float scale = Math.max(MIN_SCALE, maxWidth / (float) width);
        String shown = text;
        if (width * scale > maxWidth) {
            int room = (int) (maxWidth / scale) - font.width("…");
            shown = font.plainSubstrByWidth(text, Math.max(0, room)) + "…";
        }
        g.pose().pushPose();
        // keep the text vertically centred on the line it replaces
        g.pose().translate(x, y + (font.lineHeight - 1) * (1 - scale) / 2f, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, shown, 0, 0, color, shadow);
        g.pose().popPose();
        return Math.round(font.width(shown) * scale);
    }

    /** Same, centred on {@code centerX}. */
    static void fitCentered(GuiGraphics g, Font font, Component text, int centerX, int y, int maxWidth, int color,
            boolean shadow) {
        int width = fittedWidth(font, text.getString(), maxWidth);
        fit(g, font, text, centerX - width / 2, y, maxWidth, color, shadow);
    }

    /** Width {@link #fit} would draw. */
    static int fittedWidth(Font font, String text, int maxWidth) {
        int width = font.width(text);
        return width <= maxWidth ? width : Math.min(maxWidth, Math.round(width * Math.max(MIN_SCALE, maxWidth / (float) width)));
    }
}
