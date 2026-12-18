package com.stellarharvest.client.screen;

import com.stellarharvest.Tiers;
import com.stellarharvest.orbit.AsteroidClass;
import com.stellarharvest.orbit.FleetMath;
import com.stellarharvest.network.FleetActionPayload;
import com.stellarharvest.network.FleetSyncPayload;
import com.stellarharvest.network.RequestFleetPayload;
import com.stellarharvest.network.SetAllocationPayload;
import com.stellarharvest.util.Format;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Fleet management. One tab per robot tier: assign that tier's robots to each asteroid it can mine.
 * Each row shows the robots of the selected tier on the asteroid, the total mining power and the resulting rate.
 */
public class FleetTerminalScreen extends Screen {
    private static final int W = 300, H = 222;
    private static final int TABS_Y = 34, TAB_W = 46, TAB_H = 14;
    private static final int INFO_Y = 54;
    private static final int LIST_Y = 72, ROW_H = 20, VISIBLE_ROWS = 6;
    private static final int MINUS_X = 140, PLUS_X = 196, BTN = 12;
    private static final int ACTION_W = 40;

    private FleetSyncPayload data;
    /** Resources whose row is expanded to show their asteroids per class. */
    private final Set<ResourceLocation> expanded = new HashSet<>();
    private int selectedTier = 1;
    private int scroll;
    private int ticks;
    private int left, top;

    public FleetTerminalScreen(FleetSyncPayload data) {
        super(Component.translatable("gui.stellarharvest.terminal.title"));
        this.data = data;
        for (int t = 1; t <= Tiers.MAX; t++) {
            if (data.robots()[t - 1] > 0) {
                selectedTier = t;
                break;
            }
        }
    }

    public BlockPos pos() {
        return data.pos();
    }

    public void update(FleetSyncPayload data) {
        this.data = data;
        scroll = Mth.clamp(scroll, 0, maxScroll());
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
    }

    @Override
    public void tick() {
        if (++ticks % 20 == 0) PacketDistributor.sendToServer(new RequestFleetPayload(data.pos()));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** Visible lines: one per resource, plus an asteroid line under each expanded resource. */
    private record Line(FleetSyncPayload.Entry entry, boolean asteroids) {}

    private List<Line> lines() {
        List<Line> lines = new ArrayList<>();
        for (FleetSyncPayload.Entry e : data.entries()) {
            lines.add(new Line(e, false));
            if (expanded.contains(e.id())) lines.add(new Line(e, true));
        }
        return lines;
    }

    private int maxScroll() {
        return Math.max(0, lines().size() - VISIBLE_ROWS);
    }

    // ---------------------------------------------------------------- rendering

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        g.fill(left, top, left + W, top + H, 0xF01B1F2B);
        g.renderOutline(left, top, W, H, 0xFF5A6A8C);

        g.drawString(font, title, left + 8, top + 8, 0xFFE6EAF2, false);
        ScreenText.fit(g, font, Component.translatable("gui.stellarharvest.terminal.owner", data.ownerName()),
                left + 8, top + 20, W - 16, 0xFFAAB4C8, false);
        Component receiver = Component.translatable(data.hasReceiver()
                ? "gui.stellarharvest.terminal.receiver_ok" : "gui.stellarharvest.terminal.receiver_missing");
        g.drawString(font, receiver, left + W - 8 - font.width(receiver), top + 8,
                data.hasReceiver() ? 0xFF7CDB8A : 0xFFFF6B6B, false);

        renderTabs(g, mouseX, mouseY);
        renderTierInfo(g, mouseX, mouseY);
        g.fill(left + 6, top + LIST_Y - 4, left + W - 6, top + LIST_Y - 3, 0xFF3A4560);

        List<Component> tooltip = null;
        if (data.entries().isEmpty()) {
            g.drawWordWrap(font, Component.translatable("gui.stellarharvest.terminal.empty"),
                    left + 12, top + LIST_Y + 10, W - 24, 0xFFAAB4C8);
        } else {
            tooltip = renderRows(g, mouseX, mouseY);
        }

        // footer: the controls hint on its own line, so it never runs into the total
        double total = 0;
        for (FleetSyncPayload.Entry e : data.entries()) total += e.rate();
        if (data.canEdit()) {
            ScreenText.fit(g, font, Component.translatable("gui.stellarharvest.terminal.hint"),
                    left + 8, top + H - 25, W - 16, 0xFF6C7893, false);
        }
        ScreenText.fit(g, font, Component.translatable("gui.stellarharvest.terminal.total", Format.rate(total)),
                left + 8, top + H - 13, W - 16, 0xFFAAB4C8, false);
        if (tooltip != null) g.renderComponentTooltip(font, tooltip, mouseX, mouseY);
    }

    private void renderTabs(GuiGraphics g, int mouseX, int mouseY) {
        for (int t = 1; t <= Tiers.MAX; t++) {
            int x = tabX(t), y = top + TABS_Y;
            boolean selected = t == selectedTier;
            boolean hover = inside(mouseX, mouseY, x, y, TAB_W - 2, TAB_H);
            g.fill(x, y, x + TAB_W - 2, y + TAB_H, selected ? 0xFF3A4560 : hover ? 0xFF2C3447 : 0xFF222838);
            g.renderOutline(x, y, TAB_W - 2, TAB_H, selected ? tierColor(t) : 0xFF3A4560);
            String label = "T" + t + " " + Format.compact(data.robots()[t - 1]);
            ScreenText.fitCentered(g, font, Component.literal(label), x + (TAB_W - 2) / 2, y + 3, TAB_W - 6,
                    tierColor(t), false);
        }
    }

    private void renderTierInfo(GuiGraphics g, int mouseX, int mouseY) {
        int t = selectedTier;
        Component info = Component.translatable("gui.stellarharvest.terminal.tier_info", t,
                Format.compact(data.robots()[t - 1]), Format.compact(data.free()[t - 1]));
        int infoWidth = (data.canEdit() ? autoX() - 6 : left + W - 8) - (left + 8);
        ScreenText.fit(g, font, info, left + 8, top + INFO_Y + 2, infoWidth, 0xFFE6EAF2, false);
        if (data.canEdit()) {
            drawButton(g, autoX(), top + INFO_Y, ACTION_W, Component.translatable("gui.stellarharvest.terminal.auto"), mouseX, mouseY);
            drawButton(g, clearX(), top + INFO_Y, ACTION_W, Component.translatable("gui.stellarharvest.terminal.clear"), mouseX, mouseY);
        }
    }

    private List<Component> renderRows(GuiGraphics g, int mouseX, int mouseY) {
        List<Component> tooltip = null;
        List<Line> lines = lines();
        for (int i = 0; i < VISIBLE_ROWS; i++) {
            int index = scroll + i;
            if (index >= lines.size()) break;
            Line line = lines.get(index);
            FleetSyncPayload.Entry e = line.entry();
            int y = top + LIST_Y + i * ROW_H;
            if (line.asteroids()) {
                List<Component> t = renderAsteroidLine(g, e, y, mouseX, mouseY);
                if (t != null) tooltip = t;
                continue;
            }
            boolean undertier = FleetMath.isUndertier(selectedTier, e.tier());

            // expand arrow (click the name to show the asteroids)
            boolean open = expanded.contains(e.id());
            int ax = left + 3, ay = y + 5;
            for (int k = 0; k < 3; k++) {
                if (open) g.fill(ax + k, ay + 1 + k, ax + 5 - k, ay + 2 + k, 0xFF8A94A8);
                else g.fill(ax + 1 + k, ay + k, ax + 2 + k, ay + 5 - k, 0xFF8A94A8);
            }
            g.renderItem(e.icon(), left + 8, y);
            ScreenText.fit(g, font, e.icon().getHoverName(), left + 28, y + 4, 80, 0xFFE6EAF2, false);
            g.drawString(font, "T" + e.tier(), left + 112, y + 4, tierColor(e.tier()), false);
            // capacity gauge under the name: robots assigned / robots the asteroids found can hold
            long used = e.assignedTotal();
            int gaugeW = 80;
            int filled = e.capacity() <= 0 ? 0 : (int) Math.min(gaugeW, used * gaugeW / e.capacity());
            g.fill(left + 28, y + 14, left + 28 + gaugeW, y + 15, 0xFF2A3346);
            g.fill(left + 28, y + 14, left + 28 + filled, y + 15, used >= e.capacity() ? 0xFFFFA040 : 0xFF6FD08C);

            if (data.canEdit()) {
                drawButton(g, left + MINUS_X, y + 2, BTN, Component.literal("-"), mouseX, mouseY);
                drawButton(g, left + PLUS_X, y + 2, BTN, Component.literal("+"), mouseX, mouseY);
            }
            // under-tier robots still mine, at a heavy penalty: shown in orange
            String count = Format.compact(e.assigned()[selectedTier - 1]);
            int center = left + (MINUS_X + BTN + PLUS_X) / 2;
            ScreenText.fitCentered(g, font, Component.literal(count), center, y + 4, PLUS_X - MINUS_X - BTN - 4,
                    undertier ? 0xFFFFA040 : tierColor(selectedTier), false);

            String rate = Format.rate(e.rate());
            int rateMax = W - 10 - (PLUS_X + BTN) - 4;
            int rateWidth = ScreenText.fittedWidth(font, rate, rateMax);
            ScreenText.fit(g, font, rate, left + W - 10 - rateWidth, y + 4, rateMax,
                    e.rate() > 0 ? 0xFF4FC3F7 : 0xFF6C7893, false);

            if (inside(mouseX, mouseY, left + 6, y, W - 12, ROW_H) && !onRowButton(mouseX, y)) {
                tooltip = rowTooltip(e);
            }
        }
        if (maxScroll() > 0) {
            int trackH = VISIBLE_ROWS * ROW_H;
            int barH = Math.max(10, trackH * VISIBLE_ROWS / lines.size());
            int barY = top + LIST_Y + (trackH - barH) * scroll / maxScroll();
            g.fill(left + W - 5, barY, left + W - 3, barY + barH, 0xFF5A6A8C);
        }
        return tooltip;
    }

    /** Asteroids of one resource: a colored marker and a count per class. */
    private List<Component> renderAsteroidLine(GuiGraphics g, FleetSyncPayload.Entry e, int y, int mouseX, int mouseY) {
        g.fill(left + 12, y, left + 13, y + 10, 0xFF3A4560);
        g.fill(left + 12, y + 9, left + 22, y + 10, 0xFF3A4560);
        int x = left + 28;
        int end = left + W - 10;
        // class names when they fit on the line, otherwise just the counts (names stay in the tooltip)
        boolean names = asteroidLineWidth(e, true) <= end - x;
        int gap = names ? 10 : 8;
        List<Component> tooltip = null;
        for (AsteroidClass c : AsteroidClass.values()) {
            int n = e.classes()[c.id()];
            if (n == 0) continue;
            int start = x;
            int color = 0xFF000000 | c.color();
            g.fill(x, y + 3, x + 6, y + 9, color);
            g.renderOutline(x, y + 3, 6, 6, 0xFF000000);
            String label = asteroidLabel(c, n, names);
            int drawn = ScreenText.fit(g, font, label, x + 9, y + 2, Math.max(0, end - x - 9), color, false);
            x += 9 + drawn + gap;
            if (inside(mouseX, mouseY, start, y, x - start, 12)) {
                tooltip = List.of(c.displayName(),
                        Component.translatable("gui.stellarharvest.array.tooltip.capacity", Format.compact(c.capacity())),
                        Component.translatable("gui.stellarharvest.array.tooltip.richness", Format.compact(c.richness())));
            }
        }
        return tooltip;
    }

    private String asteroidLabel(AsteroidClass c, int count, boolean name) {
        String n = Format.compact(count);
        return name ? n + " " + c.displayName().getString() : n;
    }

    private int asteroidLineWidth(FleetSyncPayload.Entry e, boolean names) {
        int width = 0;
        for (AsteroidClass c : AsteroidClass.values()) {
            int n = e.classes()[c.id()];
            if (n > 0) width += 9 + font.width(asteroidLabel(c, n, names)) + (names ? 10 : 8);
        }
        return width;
    }

    private List<Component> rowTooltip(FleetSyncPayload.Entry e) {
        List<Component> lines = new ArrayList<>();
        lines.add(e.icon().getHoverName());
        lines.add(Component.translatable("gui.stellarharvest.terminal.tooltip.resource_tier", e.tier()));
        boolean any = false;
        boolean undertier = false;
        for (int t = 1; t <= Tiers.MAX; t++) {
            long n = e.assigned()[t - 1];
            if (n > 0) {
                lines.add(Component.translatable("gui.stellarharvest.terminal.tooltip.robots", t, Format.compact(n)));
                any = true;
                undertier |= FleetMath.isUndertier(t, e.tier());
            }
        }
        if (undertier) {
            lines.add(Component.translatable("gui.stellarharvest.terminal.tooltip.undertier", e.tier())
                    .withStyle(net.minecraft.ChatFormatting.GOLD));
        }
        if (!any) lines.add(Component.translatable("gui.stellarharvest.terminal.tooltip.no_robots"));
        lines.add(Component.translatable("gui.stellarharvest.terminal.tooltip.capacity", Format.compact(e.assignedTotal()),
                Format.compact(e.capacity()), e.asteroidCount()));
        lines.add(Component.translatable("gui.stellarharvest.terminal.tooltip.power", Format.compact(e.power())));
        lines.add(Component.translatable("gui.stellarharvest.terminal.tooltip.rate", Format.rate(e.rate())));
        lines.add(Component.translatable("gui.stellarharvest.terminal.tooltip.expand")
                .withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        return lines;
    }

    private void drawButton(GuiGraphics g, int x, int y, int w, Component label, int mouseX, int mouseY) {
        boolean hover = inside(mouseX, mouseY, x, y, w, BTN);
        g.fill(x, y, x + w, y + BTN, hover ? 0xFF3A4560 : 0xFF262C3D);
        g.renderOutline(x, y, w, BTN, 0xFF5A6A8C);
        g.drawString(font, label, x + (w - font.width(label)) / 2 + 1, y + 2, 0xFFE6EAF2, false);
    }

    // ---------------------------------------------------------------- input

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (int t = 1; t <= Tiers.MAX; t++) {
            if (inside(mouseX, mouseY, tabX(t), top + TABS_Y, TAB_W - 2, TAB_H)) {
                selectedTier = t;
                return true;
            }
        }
        List<Line> rows = lines();
        for (int i = 0; i < VISIBLE_ROWS && scroll + i < rows.size(); i++) {
            Line line = rows.get(scroll + i);
            int y = top + LIST_Y + i * ROW_H;
            if (!line.asteroids() && inside(mouseX, mouseY, left + 2, y, 108, ROW_H)) {
                if (!expanded.remove(line.entry().id())) expanded.add(line.entry().id());
                scroll = Mth.clamp(scroll, 0, maxScroll());
                return true;
            }
        }
        if (!data.canEdit()) return super.mouseClicked(mouseX, mouseY, button);

        if (inside(mouseX, mouseY, autoX(), top + INFO_Y, ACTION_W, BTN)) {
            PacketDistributor.sendToServer(new FleetActionPayload(data.pos(), FleetActionPayload.AUTO_ASSIGN, selectedTier));
            return true;
        }
        if (inside(mouseX, mouseY, clearX(), top + INFO_Y, ACTION_W, BTN)) {
            PacketDistributor.sendToServer(new FleetActionPayload(data.pos(), FleetActionPayload.CLEAR, selectedTier));
            return true;
        }

        List<Line> lines = lines();
        for (int i = 0; i < VISIBLE_ROWS; i++) {
            int index = scroll + i;
            if (index >= lines.size()) break;
            Line line = lines.get(index);
            if (line.asteroids()) continue;
            FleetSyncPayload.Entry e = line.entry();
            int y = top + LIST_Y + i * ROW_H + 2;
            if (!data.canEdit()) continue;
            long current = e.assigned()[selectedTier - 1];
            long free = data.free()[selectedTier - 1];
            long target;
            if (inside(mouseX, mouseY, left + MINUS_X, y, BTN, BTN)) {
                target = button == 1 ? 0 : current - step();
            } else if (inside(mouseX, mouseY, left + PLUS_X, y, BTN, BTN)) {
                target = button == 1 ? current + free : current + step();
            } else {
                continue;
            }
            target = Math.max(0, Math.min(target, current + free));
            if (target != current) {
                PacketDistributor.sendToServer(new SetAllocationPayload(data.pos(), e.id(), selectedTier, target));
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll = Mth.clamp(scroll - (int) Math.signum(scrollY), 0, maxScroll());
        return true;
    }

    private static long step() {
        if (hasControlDown()) return 100;
        if (hasShiftDown()) return 10;
        return 1;
    }

    private boolean onRowButton(double mouseX, int rowY) {
        return inside(mouseX, rowY + 3, left + MINUS_X, rowY + 2, BTN, BTN)
                || inside(mouseX, rowY + 3, left + PLUS_X, rowY + 2, BTN, BTN);
    }

    private int tabX(int tier) {
        return left + 8 + (tier - 1) * TAB_W;
    }

    private int autoX() {
        return left + W - 8 - ACTION_W * 2 - 4;
    }

    private int clearX() {
        return left + W - 8 - ACTION_W;
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static int tierColor(int tier) {
        return switch (tier) {
            case 1 -> 0xFFD8D8D8;
            case 2 -> 0xFFFFD34D;
            case 3 -> 0xFF5CE1E6;
            case 4 -> 0xFFB07CFF;
            case 5 -> 0xFFFF8BD1;
            default -> 0xFFFF5555;
        };
    }
}
