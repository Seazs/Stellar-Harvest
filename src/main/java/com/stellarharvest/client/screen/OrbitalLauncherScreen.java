package com.stellarharvest.client.screen;

import com.stellarharvest.block.entity.OrbitalLauncherBlockEntity;
import com.stellarharvest.menu.OrbitalLauncherMenu;
import com.stellarharvest.util.Format;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Texture-less GUI drawn with plain rectangles (placeholder until real art). */
public class OrbitalLauncherScreen extends AbstractContainerScreen<OrbitalLauncherMenu> {
    private static final int ENERGY_X = 10, ENERGY_Y = 17, ENERGY_W = 10, ENERGY_H = 52;
    private static final int PROGRESS_X = 104, PROGRESS_Y = 39, PROGRESS_W = 62, PROGRESS_H = 8;

    public OrbitalLauncherScreen(OrbitalLauncherMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageWidth = 176;
        imageHeight = 166;
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
        int ex = leftPos + ENERGY_X, ey = topPos + ENERGY_Y;
        if (mouseX >= ex && mouseX < ex + ENERGY_W && mouseY >= ey && mouseY < ey + ENERGY_H) {
            g.renderComponentTooltip(font, List.of(Component.translatable("gui.stellarharvest.energy",
                    Format.compact(menu.energy()), Format.compact(menu.capacity()))), mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFF1B1F2B);
        g.renderOutline(x, y, imageWidth, imageHeight, 0xFF5A6A8C);
        for (Slot slot : menu.slots) {
            g.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, 0xFF0D0F16);
            g.renderOutline(x + slot.x - 1, y + slot.y - 1, 18, 18, 0xFF3A4560);
        }
        // energy bar (fills from bottom)
        int ex = x + ENERGY_X, ey = y + ENERGY_Y;
        g.fill(ex, ey, ex + ENERGY_W, ey + ENERGY_H, 0xFF0D0F16);
        int capacity = Math.max(1, menu.capacity());
        int filled = (int) ((long) ENERGY_H * menu.energy() / capacity);
        g.fill(ex, ey + ENERGY_H - filled, ex + ENERGY_W, ey + ENERGY_H, 0xFFE0453A);
        g.renderOutline(ex - 1, ey - 1, ENERGY_W + 2, ENERGY_H + 2, 0xFF3A4560);
        // launch progress
        int px = x + PROGRESS_X, py = y + PROGRESS_Y;
        g.fill(px, py, px + PROGRESS_W, py + PROGRESS_H, 0xFF0D0F16);
        g.fill(px, py, px + PROGRESS_W * menu.progress() / 1000, py + PROGRESS_H, 0xFF4FC3F7);
        g.renderOutline(px - 1, py - 1, PROGRESS_W + 2, PROGRESS_H + 2, 0xFF3A4560);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, titleLabelX, titleLabelY, 0xFFE6EAF2, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xFFAAB4C8, false);
        Component status = switch (menu.status()) {
            case OrbitalLauncherBlockEntity.STATUS_CHARGING -> Component.translatable("gui.stellarharvest.launcher.charging",
                    menu.progress() / 10);
            case OrbitalLauncherBlockEntity.STATUS_ALREADY_UNLOCKED -> Component.translatable("gui.stellarharvest.launcher.already_unlocked");
            case OrbitalLauncherBlockEntity.STATUS_INVALID_TARGET -> Component.translatable("gui.stellarharvest.launcher.invalid_target");
            case OrbitalLauncherBlockEntity.STATUS_NO_OWNER -> Component.translatable("gui.stellarharvest.launcher.no_owner");
            case OrbitalLauncherBlockEntity.STATUS_TIER_TOO_HIGH -> Component.translatable("gui.stellarharvest.launcher.tier_too_high",
                    menu.maxTier());
            case OrbitalLauncherBlockEntity.STATUS_NOT_FORMED -> Component.translatable("gui.stellarharvest.launcher.not_formed");
            default -> Component.translatable("gui.stellarharvest.launcher.idle");
        };
        int color = menu.status() == OrbitalLauncherBlockEntity.STATUS_CHARGING || menu.status() == OrbitalLauncherBlockEntity.STATUS_IDLE
                ? 0xFFAAB4C8 : 0xFFFF6B6B;
        ScreenText.fit(g, font, status, 30, 60, imageWidth - 36, color, false);
    }
}
