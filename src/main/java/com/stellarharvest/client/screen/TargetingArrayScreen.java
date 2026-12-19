package com.stellarharvest.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import com.stellarharvest.StellarHarvest;
import com.stellarharvest.asteroid.Asteroid;
import com.stellarharvest.asteroid.AsteroidResolver;
import com.stellarharvest.block.entity.TargetingArrayBlockEntity;
import com.stellarharvest.item.TargetingBeaconItem;
import com.stellarharvest.menu.TargetingArrayMenu;
import com.stellarharvest.orbit.AsteroidClass;
import com.stellarharvest.registry.ModRegistries;
import com.stellarharvest.util.Format;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Targeting Array screen: three scan channels on the left, a telescope view of the selected channel on the right.
 * While scanning, a faint asteroid drifts into a closing reticle and the signal turns from noise into a clean wave;
 * when the scan ends the asteroid found is revealed with its class (flash, glow, rays for Legendary).
 * Drawn with plain rectangles and four small textures (asteroid rock + tintable ore, glow, rays).
 */
public class TargetingArrayScreen extends AbstractContainerScreen<TargetingArrayMenu> {
    private static final ResourceLocation ROCK = StellarHarvest.id("textures/gui/asteroid_rock.png");
    private static final ResourceLocation ORE = StellarHarvest.id("textures/gui/asteroid_ore.png");
    private static final ResourceLocation GLOW = StellarHarvest.id("textures/gui/scan_glow.png");
    private static final ResourceLocation RAYS = StellarHarvest.id("textures/gui/scan_rays.png");
    private static final int SPRITE = 48;
    private static final int FX = 64;

    /*
     * Telescope view, top to bottom: title line (0-11), asteroid and reticle (centre 33, corners at 16-50),
     * class banner (53-64), capacity and richness line (66-75). Nothing overlaps, in any language.
     */
    private static final int VIEW_X = 150, VIEW_Y = 18, VIEW_W = 122, VIEW_H = 76;
    private static final int VIEW_CENTER_Y = 33, FOUND_GAP = 17, BANNER_Y = 53, STATS_Y = 66;
    private static final int WAVE_X = 150, WAVE_Y = 97, WAVE_W = 82, WAVE_H = 20;
    private static final int ENERGY_X = 8, ENERGY_Y = 108, ENERGY_W = 136, ENERGY_H = 6;
    private static final int CHANNEL_TEXT_W = 42;
    private static final int CHANNEL_W = 68;
    private static final int REVEAL_TICKS = 24;

    private static final int BASE = 0xFFC6C6C6;
    private static final int TEXT = 0xFF404040;
    private static final int SCREEN = 0xFF090D18;
    private static final int CYAN = 0xFF4FD8FF;
    private static final int GREEN = 0xFF5FE68C;
    private static final int GOLD = 0xFFFFE678;
    private static final int RED = 0xFFE0453A;

    private final float[][] stars = new float[90][4];
    private final int[] seenSerial = new int[TargetingArrayBlockEntity.CHANNELS];
    private int selected = -1;
    private int revealChannel = -1;
    private float revealStart;

    public TargetingArrayScreen(TargetingArrayMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageWidth = TargetingArrayMenu.WIDTH;
        imageHeight = TargetingArrayMenu.HEIGHT;
        inventoryLabelY = TargetingArrayMenu.INVENTORY_Y - 11;
        inventoryLabelX = TargetingArrayMenu.INVENTORY_X;
        titleLabelY = 5;
        Random random = new Random(11);
        for (float[] star : stars) {
            star[0] = random.nextFloat() * VIEW_W;
            star[1] = random.nextFloat() * VIEW_H;
            star[2] = new float[] {0.3f, 0.6f, 1.0f}[random.nextInt(3)];
            star[3] = random.nextFloat() * 6.28f;
        }
    }

    @Override
    protected void init() {
        super.init();
        TargetingArrayBlockEntity array = array();
        for (int i = 0; i < seenSerial.length; i++) {
            seenSerial[i] = array == null ? 0 : array.channel(i).serial();
        }
    }

    @Nullable
    private TargetingArrayBlockEntity array() {
        return minecraft != null && minecraft.level != null
                && minecraft.level.getBlockEntity(menu.pos()) instanceof TargetingArrayBlockEntity array ? array : null;
    }

    private float time(float partialTick) {
        return minecraft == null || minecraft.level == null ? 0 : minecraft.level.getGameTime() + partialTick;
    }

    private boolean isScanning(int channel) {
        int status = menu.status(channel);
        return status == TargetingArrayBlockEntity.STATUS_SCANNING || status == TargetingArrayBlockEntity.STATUS_NO_ENERGY;
    }

    @Nullable
    private Asteroid asteroid(@Nullable ResourceLocation id) {
        if (id == null || minecraft == null || minecraft.level == null) return null;
        return minecraft.level.registryAccess().registryOrThrow(ModRegistries.ASTEROID).get(id);
    }

    @Nullable
    private ResourceLocation slotTarget(int channel) {
        ItemStack stack = menu.getSlot(channel).getItem();
        return stack.isEmpty() ? null : TargetingBeaconItem.target(stack);
    }

    private Component resourceName(@Nullable ResourceLocation id) {
        Asteroid asteroid = asteroid(id);
        if (asteroid == null) return Component.literal(id == null ? "-" : id.getPath());
        ItemStack output = AsteroidResolver.outputStack(asteroid);
        return output.isEmpty() ? Component.literal(id.getPath()) : output.getHoverName();
    }

    /** Picks the channel shown in the telescope and starts the reveal when a channel finds an asteroid. */
    private void updateSelection(float time) {
        TargetingArrayBlockEntity array = array();
        for (int i = 0; i < seenSerial.length; i++) {
            int serial = array == null ? 0 : array.channel(i).serial();
            if (serial != seenSerial[i]) {
                seenSerial[i] = serial;
                selected = i;
                revealChannel = i;
                revealStart = time;
            }
        }
        if (selected < 0 || (!isScanning(selected) && (array == null || array.channel(selected).lastClass() == null))) {
            for (int i = 0; i < seenSerial.length; i++) {
                if (isScanning(i)) {
                    selected = i;
                    return;
                }
            }
            for (int i = 0; i < seenSerial.length; i++) {
                if (array != null && array.channel(i).lastClass() != null) {
                    selected = i;
                    return;
                }
            }
            selected = 0;
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        updateSelection(time(partialTick));
        super.render(g, mouseX, mouseY, partialTick);
        List<Component> tooltip = hoverTooltip(mouseX - leftPos, mouseY - topPos);
        if (tooltip != null) g.renderComponentTooltip(font, tooltip, mouseX, mouseY);
        else renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        panel(g, x, y, imageWidth, imageHeight);
        for (Slot slot : menu.slots) {
            if (slot.isActive()) inset(g, x + slot.x - 1, y + slot.y - 1, 18, 18, 0xFF8B8B8B);
        }
        renderChannels(g, x, y);
        // energy gauge
        inset(g, x + ENERGY_X, y + ENERGY_Y, ENERGY_W, ENERGY_H, 0xFF281414);
        int filled = (int) ((long) (ENERGY_W - 2) * menu.energy() / Math.max(1, menu.capacity()));
        g.fill(x + ENERGY_X + 1, y + ENERGY_Y + 1, x + ENERGY_X + 1 + filled, y + ENERGY_Y + ENERGY_H - 1, RED);
        renderView(g, x + VIEW_X, y + VIEW_Y, time(partialTick));
        renderSignal(g, x + WAVE_X, y + WAVE_Y, time(partialTick));
    }

    private void renderChannels(GuiGraphics g, int x, int y) {
        TargetingArrayBlockEntity array = array();
        for (int i = 0; i < TargetingArrayBlockEntity.CHANNELS; i++) {
            int cx = x + TargetingArrayMenu.channelX(i);
            int cy = y + TargetingArrayMenu.channelY(i) - 1;
            int tx = cx + 24;
            if (i >= menu.activeChannels() && !menu.getSlot(i).hasItem()) {
                inset(g, cx, cy - 2, CHANNEL_W, 22, 0xFFA8A8A8);
                ScreenText.fitCentered(g, font, Component.translatable("gui.stellarharvest.array.locked"),
                        cx + CHANNEL_W / 2, cy + 5, CHANNEL_W - 6, 0xFF606060, false);
                continue;
            }
            if (i == selected) g.renderOutline(cx, cy - 2, CHANNEL_W, 22, 0xFFFFFFFF);
            ResourceLocation target = slotTarget(i);
            AsteroidClass last = array == null ? null : array.channel(i).lastClass();
            ResourceLocation shown = target != null ? target : array == null ? null : array.channel(i).lastTarget();
            if (shown != null) {
                ScreenText.fit(g, font, resourceName(shown), tx, cy + 1, CHANNEL_TEXT_W, TEXT, false);
            } else {
                g.drawString(font, "-", tx, cy + 1, 0xFF707070, false);
            }
            int status = menu.status(i);
            if (isScanning(i)) {
                inset(g, tx, cy + 11, 42, 5, 0xFF1E222C);
                int w = 40 * menu.progress(i) / 1000;
                g.fill(tx + 1, cy + 12, tx + 1 + w, cy + 15, status == TargetingArrayBlockEntity.STATUS_NO_ENERGY ? RED : CYAN);
            } else if (status == TargetingArrayBlockEntity.STATUS_INVALID_TARGET || status == TargetingArrayBlockEntity.STATUS_NO_OWNER
                    || status == TargetingArrayBlockEntity.STATUS_NO_RELAY) {
                g.drawString(font, "!", tx, cy + 10, 0xFFB02020, false);
            } else if (last != null && (target == null || target.equals(array.channel(i).lastTarget()))) {
                ScreenText.fit(g, font, last.displayName(), tx, cy + 10, CHANNEL_TEXT_W, darker(last.color()), false);
            }
        }
    }

    private void renderView(GuiGraphics g, int vx, int vy, float time) {
        inset(g, vx - 1, vy - 1, VIEW_W + 2, VIEW_H + 2, SCREEN);
        g.enableScissor(vx, vy, vx + VIEW_W, vy + VIEW_H);
        TargetingArrayBlockEntity array = array();
        int sel = Math.max(0, selected);
        boolean scanning = isScanning(sel);
        float t = menu.progress(sel) / 1000f;
        drawStars(g, vx, vy, time, scanning ? t * 4 + time * 0.02f : 0);
        int cx = vx + VIEW_W / 2, cy = vy + VIEW_CENTER_Y;
        AsteroidClass found = array == null ? null : array.channel(sel).lastClass();
        if (scanning) {
            Asteroid target = asteroid(slotTarget(sel));
            int color = target == null ? 0xFFFFFF : target.color();
            int ax = (int) (cx + (1 - t) * 50);
            drawAsteroid(g, ax, cy, 26, color, 0.25f + 0.6f * t);
            boolean stalled = menu.status(sel) == TargetingArrayBlockEntity.STATUS_NO_ENERGY;
            int gap = (int) (8 + 20 * (1 - t));
            int bracket = stalled ? (((int) time / 8) % 2 == 0 ? RED : 0xFF701810) : t > 0.8f ? GOLD : CYAN;
            drawReticle(g, cx, cy, gap, bracket);
            if (stalled) {
                Component text = Component.translatable("gui.stellarharvest.array.no_energy");
                ScreenText.fitCentered(g, font, text, cx, vy + VIEW_H - 11, VIEW_W - 6, RED, true);
            }
        } else if (found != null && array != null) {
            Asteroid asteroid = asteroid(array.channel(sel).lastTarget());
            int color = asteroid == null ? 0xFFFFFF : asteroid.color();
            int size = switch (found) {
                case FRAGMENT -> 20;
                case STANDARD -> 26;
                case RICH -> 30;
                case MOTHERLODE -> 34;
                case LEGENDARY -> 38;
            };
            if (found != AsteroidClass.FRAGMENT) {
                float strength = 0.25f + 0.2f * found.ordinal();
                drawTinted(g, GLOW, cx, cy, size + 30, FX, found.color(), strength, 0);
            }
            if (found == AsteroidClass.LEGENDARY) {
                drawTinted(g, RAYS, cx, cy, 110, FX, found.color(), 0.9f, time * 1.5f);
            }
            drawAsteroid(g, cx, cy, size, color, 1);
            drawReticle(g, cx, cy, FOUND_GAP, 0xFF000000 | found.color());
            Component title = Component.translatable("gui.stellarharvest.array.found_title",
                    resourceName(array.channel(sel).lastTarget()), array.channel(sel).lastNumber());
            ScreenText.fit(g, font, title, vx + 3, vy + 2, VIEW_W - 6, 0xFFE6EAF2, true);
            // class banner, then capacity and richness on their own line
            int classColor = 0xFF000000 | found.color();
            Component name = found.displayName();
            int bw = Math.min(VIEW_W - 4, font.width(name) + 8);
            int by = vy + BANNER_Y;
            g.fill(cx - bw / 2, by, cx - bw / 2 + bw, by + 11, 0xE00A0E16);
            g.renderOutline(cx - bw / 2, by, bw, 11, classColor);
            ScreenText.fitCentered(g, font, name, cx, by + 2, bw - 4, classColor, false);
            Component stats = Component.translatable("gui.stellarharvest.array.stats",
                    Format.compact(found.capacity()), Format.compact(found.richness()));
            ScreenText.fitCentered(g, font, stats, cx, vy + STATS_Y, VIEW_W - 6, 0xFFC8D0E0, true);
            // reveal flash in the class color
            if (sel == revealChannel) {
                float k = 1 - (time - revealStart) / REVEAL_TICKS;
                if (k > 0) {
                    int alpha = (int) (200 * k * k);
                    g.fill(vx, vy, vx + VIEW_W, vy + VIEW_H, (alpha << 24) | (found.color() & 0xFFFFFF));
                }
            }
        } else {
            List<net.minecraft.util.FormattedCharSequence> lines = font.split(
                    Component.translatable("gui.stellarharvest.array.idle"), VIEW_W - 16);
            for (int i = 0; i < lines.size(); i++) {
                g.drawString(font, lines.get(i), cx - font.width(lines.get(i)) / 2,
                        vy + VIEW_H / 2 - lines.size() * 5 + i * 10, 0xFF8A94A8, false);
            }
        }
        g.disableScissor();
    }

    private void renderSignal(GuiGraphics g, int wx, int wy, float time) {
        inset(g, wx - 1, wy, WAVE_W, WAVE_H, SCREEN);
        TargetingArrayBlockEntity array = array();
        int sel = Math.max(0, selected);
        boolean scanning = isScanning(sel);
        AsteroidClass found = array == null ? null : array.channel(sel).lastClass();
        float clean = scanning ? menu.progress(sel) / 1000f : found != null ? 1 : 0;
        int color = scanning ? CYAN : found != null ? 0xFF000000 | found.color() : 0xFF3A4560;
        int mid = wy + WAVE_H / 2;
        int previous = mid;
        Random noise = new Random((long) (time / 2));
        for (int i = 0; i < WAVE_W - 4; i++) {
            float v = scanning || found != null
                    ? Mth.sin(i / 5f + time * 0.3f) * 6 * clean + (noise.nextFloat() * 12 - 6) * (1 - clean)
                    : 0;
            int y = mid + Math.round(v);
            g.fill(wx + 1 + i, Math.min(y, previous), wx + 2 + i, Math.max(y, previous) + 1, color);
            previous = y;
        }
        int bx = wx + WAVE_W + 4;
        ScreenText.fit(g, font, Component.translatable("gui.stellarharvest.array.signal"), bx, wy - 1,
                imageWidth - 6 - (bx - leftPos), TEXT, false);
        for (int i = 0; i < 5; i++) {
            boolean on = (i + 1) / 5f <= clean + 0.01f && (scanning || found != null);
            g.fill(bx + i * 7, wy + 18 - 3 * i, bx + i * 7 + 5, wy + 20, on ? GREEN : 0xFF505050);
        }
    }

    private void drawStars(GuiGraphics g, int vx, int vy, float time, float shift) {
        for (int i = 0; i < stars.length; i++) {
            float[] s = stars[i];
            int x = vx + (int) Mth.positiveModulo(s[0] - shift * s[2] * 20, VIEW_W);
            int y = vy + (int) s[1];
            float twinkle = 0.6f + 0.4f * Mth.sin(time * 0.15f + s[3]);
            int v = (int) ((90 + 165 * s[2]) * twinkle);
            g.fill(x, y, x + 1, y + 1, 0xFF000000 | (v << 16) | (v << 8) | Math.min(255, v + 25));
        }
    }

    private void drawReticle(GuiGraphics g, int cx, int cy, int gap, int color) {
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                int x0 = cx + sx * gap, y0 = cy + sy * gap;
                g.fill(Math.min(x0, x0 - sx * 5), y0, Math.max(x0, x0 - sx * 5) + 1, y0 + 1, color);
                g.fill(x0, Math.min(y0, y0 - sy * 5), x0 + 1, Math.max(y0, y0 - sy * 5) + 1, color);
            }
        }
    }

    /** The asteroid sprite at {@code size} pixels, its ore spots tinted with the resource color. */
    private void drawAsteroid(GuiGraphics g, int cx, int cy, int size, int oreColor, float alpha) {
        drawTinted(g, ROCK, cx, cy, size, SPRITE, 0xFFFFFF, alpha, 0);
        drawTinted(g, ORE, cx, cy, size, SPRITE, oreColor, alpha, 0);
    }

    private void drawTinted(GuiGraphics g, ResourceLocation texture, int cx, int cy, int size, int textureSize,
            int color, float alpha, float rotation) {
        RenderSystem.enableBlend();
        g.setColor(((color >> 16) & 0xFF) / 255f, ((color >> 8) & 0xFF) / 255f, (color & 0xFF) / 255f, alpha);
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        if (rotation != 0) g.pose().mulPose(Axis.ZP.rotationDegrees(rotation));
        float scale = size / (float) textureSize;
        g.pose().scale(scale, scale, 1);
        g.blit(texture, -textureSize / 2, -textureSize / 2, 0, 0, textureSize, textureSize, textureSize, textureSize);
        g.pose().popPose();
        g.setColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
    }

    @Nullable
    private List<Component> hoverTooltip(int mx, int my) {
        if (mx >= ENERGY_X && mx < ENERGY_X + ENERGY_W && my >= ENERGY_Y && my < ENERGY_Y + ENERGY_H) {
            return List.of(Component.translatable("gui.stellarharvest.energy",
                    Format.compact(menu.energy()), Format.compact(menu.capacity())));
        }
        TargetingArrayBlockEntity array = array();
        for (int i = 0; i < TargetingArrayBlockEntity.CHANNELS; i++) {
            if (overChannelText(i, mx, my)) {
                return channelTooltip(i, array);
            }
        }
        if (array != null && selected >= 0 && !isScanning(selected) && array.channel(selected).lastClass() != null
                && mx >= VIEW_X && mx < VIEW_X + VIEW_W && my >= VIEW_Y && my < VIEW_Y + VIEW_H) {
            AsteroidClass found = array.channel(selected).lastClass();
            List<Component> lines = new ArrayList<>();
            lines.add(Component.translatable("gui.stellarharvest.array.found_title",
                    resourceName(array.channel(selected).lastTarget()), array.channel(selected).lastNumber()));
            lines.add(found.displayName());
            lines.add(Component.translatable("gui.stellarharvest.array.tooltip.capacity", Format.compact(found.capacity()))
                    .withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("gui.stellarharvest.array.tooltip.richness", Format.compact(found.richness()))
                    .withStyle(ChatFormatting.GRAY));
            return lines;
        }
        return null;
    }

    /** Over the text part of a channel cell (not its slot). */
    private static boolean overChannelText(int i, int mx, int my) {
        int cx = TargetingArrayMenu.channelX(i), cy = TargetingArrayMenu.channelY(i) - 1;
        return mx >= cx + 22 && mx < cx + CHANNEL_W && my >= cy - 2 && my < cy + 20;
    }

    private List<Component> channelTooltip(int i, @Nullable TargetingArrayBlockEntity array) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("gui.stellarharvest.array.channel", i + 1));
        if (i >= menu.activeChannels()) {
            lines.add(Component.translatable("gui.stellarharvest.array.locked.tooltip", i + 1 - TargetingArrayBlockEntity.BASE_CHANNELS)
                    .withStyle(ChatFormatting.GRAY));
            if (!menu.getSlot(i).hasItem()) return lines;
        }
        Component status = switch (menu.status(i)) {
            case TargetingArrayBlockEntity.STATUS_SCANNING -> Component.translatable("gui.stellarharvest.array.scanning",
                    resourceName(slotTarget(i)), menu.progress(i) / 10);
            case TargetingArrayBlockEntity.STATUS_NO_ENERGY -> Component.translatable("gui.stellarharvest.array.no_energy")
                    .withStyle(ChatFormatting.RED);
            case TargetingArrayBlockEntity.STATUS_INVALID_TARGET -> Component.translatable("gui.stellarharvest.launcher.invalid_target")
                    .withStyle(ChatFormatting.RED);
            case TargetingArrayBlockEntity.STATUS_NO_OWNER -> Component.translatable("gui.stellarharvest.launcher.no_owner")
                    .withStyle(ChatFormatting.RED);
            case TargetingArrayBlockEntity.STATUS_NO_RELAY -> Component.translatable("gui.stellarharvest.array.no_relay")
                    .withStyle(ChatFormatting.RED);
            default -> Component.translatable("gui.stellarharvest.array.idle").withStyle(ChatFormatting.GRAY);
        };
        lines.add(status);
        if (array != null && array.channel(i).lastClass() != null) {
            lines.add(Component.translatable("gui.stellarharvest.array.last", array.channel(i).lastClass().displayName(),
                    resourceName(array.channel(i).lastTarget())).withStyle(ChatFormatting.GRAY));
        }
        return lines;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int mx = (int) mouseX - leftPos, my = (int) mouseY - topPos;
        for (int i = 0; i < TargetingArrayBlockEntity.CHANNELS; i++) {
            if (overChannelText(i, mx, my)) {
                selected = i;
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, titleLabelX, titleLabelY, TEXT, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, TEXT, false);
    }

    // ---- vanilla-like panel pieces

    private static void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x + 1, y, x + w - 1, y + h, 0xFF000000);
        g.fill(x, y + 1, x + w, y + h - 1, 0xFF000000);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, BASE);
        g.fill(x + 2, y + 1, x + w - 2, y + 2, 0xFFFFFFFF);
        g.fill(x + 1, y + 2, x + 2, y + h - 2, 0xFFFFFFFF);
        g.fill(x + 2, y + h - 2, x + w - 2, y + h - 1, 0xFF555555);
        g.fill(x + w - 2, y + 2, x + w - 1, y + h - 2, 0xFF555555);
    }

    private static void inset(GuiGraphics g, int x, int y, int w, int h, int fill) {
        g.fill(x, y, x + w, y + h, fill);
        g.fill(x, y, x + w - 1, y + 1, 0xFF373737);
        g.fill(x, y, x + 1, y + h - 1, 0xFF373737);
        g.fill(x + 1, y + h - 1, x + w, y + h, 0xFFFFFFFF);
        g.fill(x + w - 1, y + 1, x + w, y + h, 0xFFFFFFFF);
    }

    private static int darker(int rgb) {
        int r = (int) (((rgb >> 16) & 0xFF) * 0.55), gr = (int) (((rgb >> 8) & 0xFF) * 0.55), b = (int) ((rgb & 0xFF) * 0.55);
        return 0xFF000000 | (r << 16) | (gr << 8) | b;
    }
}
