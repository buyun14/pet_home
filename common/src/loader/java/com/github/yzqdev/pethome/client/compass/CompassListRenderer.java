package com.github.yzqdev.pethome.client.compass;

import com.github.yzqdev.pethome.client.compass.CompassEntry.Action;
import com.github.yzqdev.pethome.client.compass.CompassEntry.Filter;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import javax.annotation.Nullable;
import java.util.Locale;

/** 标题、筛选、列表和操作共用布局。仅为可见行生成文本和按钮。 */
public final class CompassListRenderer {
    private static final int BUTTON_HEIGHT = 16;
    private static final int GAP = 4;
    private static final int PANEL_BG = 0xF2101721;
    private static final int PANEL_EDGE = 0xFF405066;
    private static final int ACCENT = 0xFF80DEC6;
    private static final int SCROLL_BAR_WIDTH = 5;
    private static final int SCROLL_BAR_MARGIN = 3;
    private static final int SCROLL_HIT_PAD = 4;
    private static final int SCROLL_TRACK = 0x33000000;
    private static final int SCROLL_THUMB = 0xFF7A8FB5;
    private static final int THUMB_MIN_HEIGHT = 12;
    private static final Filter[] FILTERS = Filter.values();

    private CompassListRenderer() {}

    public static Layout layoutOf(int width, int height) {
        int x = Math.max(6, (width - 476) / 2);
        int y = Math.min(30, Math.max(5, height / 16));
        return new Layout(x, width - x, y, height - y, y + 46, height - y - 6);
    }

    public record Layout(int panelX0, int panelX1, int panelTop, int panelBottom, int listTop, int listBottom) {
        public int rowWidth() { return panelX1 - panelX0 - 26; }
        public int listLeft() { return panelX0 + 10; }
        public int trackHeight() { return listBottom - listTop; }

        public Rect refresh() {
            return new Rect(panelX1 - 75, panelTop + 4, 66);
        }

        private Rect tab(int index) {
            int width = (panelX1 - panelX0 - 14) / FILTERS.length;
            return new Rect(panelX0 + 7 + index * width, panelTop + 24, width - 2);
        }

        @Nullable
        public Filter filterAt(double x, double y) {
            for (int i = 0; i < FILTERS.length; i++) if (tab(i).contains(x, y)) return FILTERS[i];
            return null;
        }

        private Rect button(int rowBottom, int count, int index) {
            int width = Math.min(86, (rowWidth() - GAP * (count - 1)) / count);
            return new Rect(listLeft() + (width + GAP) * index,
                    rowBottom - CompassListState.ROW_PADDING - BUTTON_HEIGHT, width);
        }

        @Nullable
        public Action actionAt(CompassEntry entry, boolean toPet, boolean toPlayer, int bottom, double x, double y) {
            var actions = entry.actions(toPet, toPlayer, CompassMarker.tracks(entry.petId()));
            for (int i = 0; i < actions.size(); i++) {
                if (button(bottom, actions.size(), i).contains(x, y)) return actions.get(i);
            }
            return null;
        }
    }

    public record Rect(int x, int y, int width) {
        public boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + BUTTON_HEIGHT;
        }
    }

    public static boolean renderPanel(GuiGraphicsExtractor g, Font font, Component title,
                                      CompassListState state, Layout l, int mouseX, int mouseY) {
        g.fill(l.panelX0(), l.panelTop(), l.panelX1(), l.panelBottom(), PANEL_BG);
        g.outline(l.panelX0(), l.panelTop(), l.panelX1() - l.panelX0(), l.panelBottom() - l.panelTop(), PANEL_EDGE);
        g.fill(l.panelX0() + 1, l.panelTop() + 1, l.panelX1() - 1, l.panelTop() + 2, ACCENT);
        var heading = title.copy().append(Component.literal("   " + state.entries().size()).withStyle(ChatFormatting.GRAY));
        text(g, font, heading, l.listLeft(), l.panelTop() + 8, l.rowWidth() - 75, mouseX, mouseY);
        button(g, font, CompassTexts.msg("refresh"), l.refresh(), 0xFF233347, mouseX, mouseY);
        for (int i = 0; i < FILTERS.length; i++) {
            var tab = l.tab(i);
            boolean selected = state.filter() == FILTERS[i];
            button(g, font, CompassTexts.msg("filter_" + FILTERS[i].name().toLowerCase(Locale.ROOT)),
                    tab, selected ? 0xFF20534E : 0xFF1E2A39, mouseX, mouseY);
            if (selected) g.fill(tab.x(), tab.y() + 15, tab.x() + tab.width(), tab.y() + 16, ACCENT);
        }
        if (!state.isEmpty()) return true;
        var empty = CompassTexts.msg(state.filter() == Filter.ALL ? "empty" : "filter_empty");
        g.centeredText(font, empty, (l.panelX0() + l.panelX1()) / 2, (l.listTop() + l.listBottom()) / 2 - 4, 0xFFB6C2D2);
        return false;
    }

    public static void renderRows(GuiGraphicsExtractor g, Font font, CompassListState state, Layout l, int scrollY,
                                  boolean toPet, boolean toPlayer, int mouseX, int mouseY) {
        if (mouseY < l.listTop() || mouseY >= l.listBottom()) mouseY = -1000;
        for (int i = state.firstVisibleIndex(scrollY); i < state.entries().size(); i++) {
            int top = l.listTop() + state.rowTop(i) - scrollY;
            if (top >= l.listBottom()) break;
            var e = state.entries().get(i);
            int bottom = top + state.rowHeightOf(e);
            int left = l.listLeft(), width = l.rowWidth();
            boolean hover = mouseX >= left && mouseX < left + width && mouseY >= top && mouseY < bottom;
            int color = state.isSelected(e) ? 0xFF243950 : hover ? 0xFF202F41 : 0xFF172332;
            g.fill(left - 4, top, left + width + 4, bottom - 1, color);
            if (e.lost() || state.isSelected(e)) g.fill(left - 4, top, left - 2, bottom - 1, e.lost() ? 0xFFF4BB60 : ACCENT);
            int y = top + CompassListState.ROW_PADDING;
            int step = font.lineHeight + CompassListState.ROW_LINE_PADDING;
            boolean tracked = CompassMarker.tracks(e.petId());
            var name = Component.literal(e.name()).withStyle(ChatFormatting.GOLD)
                    .append(Component.literal("   " + e.type()).withStyle(ChatFormatting.GRAY));
            text(g, font, name, left, y, width, mouseX, mouseY);
            y += step;
            var status = e.alive() ? CompassTexts.statusOf(e) : CompassTexts.msg("status_dead").withStyle(ChatFormatting.RED);
            var info = status.copy();
            if (e.alive() && !e.inNet()) info.append("   ").append(CompassTexts.dimName(e.dim()).withStyle(ChatFormatting.GRAY));
            text(g, font, info, left, y, width, mouseX, mouseY);
            y += step;
            if (e.alive() && !e.inNet()) {
                var location = CompassTexts.msg(e.loaded() ? "position" : "last_known_pos")
                        .append(e.x() + ", " + e.y() + ", " + e.z()).withStyle(ChatFormatting.GRAY);
                if (e.sameDim()) location.append("   ").append(CompassTexts.msg("distance", e.dist()).withStyle(ChatFormatting.AQUA));
                text(g, font, location, left, y, width, mouseX, mouseY);
                y += step;
            }
            if (e.home() != null) {
                var home = e.home();
                var coords = home.x() + ", " + home.y() + ", " + home.z();
                var line = CompassTexts.msg(home.missing() ? "bed_missing" : "home", coords, CompassTexts.dimName(home.dim()));
                text(g, font, line.withStyle(home.missing() ? ChatFormatting.YELLOW : ChatFormatting.GREEN),
                        left, y, width, mouseX, mouseY);
                y += step;
            }
            if (e.hasDetailLine()) {
                text(g, font, CompassTexts.buildDetailLine(e), left, y, width, mouseX, mouseY);
            }
            var actions = e.actions(toPet, toPlayer, tracked);
            for (int j = 0; j < actions.size(); j++) {
                Action action = actions.get(j);
                String key = switch (action) {
                    case FORGET -> e.petId().equals(state.pendingForget()) ? "button_confirm_forget" : "button_forget";
                    case TO_PLAYER -> "button_recall";
                    case TO_PET -> "button_tp";
                    case RESCUE -> e.rescue().equals("paused") ? "button_resume" : "button_rescue";
                    default -> "button_" + action.name().toLowerCase(Locale.ROOT);
                };
                int bg = switch (action) {
                    case FORGET -> 0xFF64383E;
                    case RESCUE, UNTRACK -> 0xFF1F5955;
                    default -> 0xFF31445B;
                };
                button(g, font, CompassTexts.msg(key), l.button(bottom, actions.size(), j), bg, mouseX, mouseY);
            }
        }
    }

    private static void button(GuiGraphicsExtractor g, Font font, Component label, Rect r, int color, int mx, int my) {
        boolean hover = r.contains(mx, my);
        g.fill(r.x(), r.y(), r.x() + r.width(), r.y() + BUTTON_HEIGHT, color);
        if (hover) g.outline(r.x(), r.y(), r.width(), BUTTON_HEIGHT, ACCENT);
        int limit = r.width() - 4;
        if (font.width(label) <= limit) g.centeredText(font, label, r.x() + r.width() / 2, r.y() + 4, 0xFFFFFFFF);
        else {
            g.text(font, font.plainSubstrByWidth(label.getString(), limit), r.x() + 2, r.y() + 4, 0xFFFFFFFF);
            if (hover) g.setTooltipForNextFrame(font, label, mx, my);
        }
    }

    private static void text(GuiGraphicsExtractor g, Font font, Component label, int x, int y, int width, int mx, int my) {
        if (font.width(label) <= width) {
            g.text(font, label, x, y, 0xFFFFFFFF);
            return;
        }
        var trimmed = font.substrByWidth(label, width - 10);
        g.text(font, net.minecraft.locale.Language.getInstance().getVisualOrder(trimmed), x, y, 0xFFFFFFFF);
        g.text(font, "…", x + width - 9, y, 0xFF9CAEC4);
        if (mx >= x && mx < x + width && my >= y && my < y + font.lineHeight) {
            g.setTooltipForNextFrame(font, label, mx, my);
        }
    }

    /** 滚动条：内容超一屏时在面板右缘绘制轨道与滑块（滑块位置按像素滚动偏移占比）。 */
    public static void renderScrollbar(
            GuiGraphicsExtractor graphics, CompassListState state, Layout layout, int scrollY) {
        int trackHeight = layout.trackHeight();
        int scrollable = state.totalContentHeight() - trackHeight;
        if (scrollable <= 0) {
            return;
        }
        int barX = layout.panelX1() - SCROLL_BAR_WIDTH - SCROLL_BAR_MARGIN;
        graphics.fill(
                barX, layout.listTop(), barX + SCROLL_BAR_WIDTH, layout.listBottom(), SCROLL_TRACK);
        // 滑块：高度按内容/可视比例，最小 12px；位置按滚动像素占比
        int thumbHeight = thumbHeight(trackHeight, state.totalContentHeight());
        int thumbY =
                layout.listTop()
                        + (int)
                        ((long) (trackHeight - thumbHeight) * Math.min(scrollY, scrollable) / scrollable);
        graphics.fill(barX, thumbY, barX + SCROLL_BAR_WIDTH, thumbY + thumbHeight, SCROLL_THUMB);
    }

    /** 滑块高度（渲染与拖拽换算共用一套公式） */
    public static int thumbHeight(int trackHeight, int totalContentHeight) {
        return Math.max(
                THUMB_MIN_HEIGHT, (int) ((long) trackHeight * trackHeight / totalContentHeight));
    }

    /** 滚动条命中区（x 覆盖滑块绘制区 + 命中加宽；调用方需先确认内容可滚动） */
    public static boolean isScrollbarArea(double mouseX, double mouseY, Layout layout) {
        return mouseX >= layout.panelX1() - SCROLL_BAR_WIDTH - SCROLL_BAR_MARGIN - SCROLL_HIT_PAD
                && mouseX <= layout.panelX1() - SCROLL_BAR_MARGIN
                && mouseY >= layout.listTop()
                && mouseY < layout.listBottom();
    }
}
