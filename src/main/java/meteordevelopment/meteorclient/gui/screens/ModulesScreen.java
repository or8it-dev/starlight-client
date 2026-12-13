/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.screens;

import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.gui.utils.WindowConfig;
import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import com.mojang.datafixers.util.Pair;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.tabs.TabScreen;
import meteordevelopment.meteorclient.gui.tabs.Tabs;
import meteordevelopment.meteorclient.gui.utils.Cell;
import meteordevelopment.meteorclient.gui.widgets.containers.WContainer;
import meteordevelopment.meteorclient.gui.widgets.containers.WSection;
import meteordevelopment.meteorclient.gui.widgets.containers.WVerticalList;
import meteordevelopment.meteorclient.gui.widgets.containers.WWindow;
import meteordevelopment.meteorclient.gui.widgets.input.WTextBox;
import meteordevelopment.meteorclient.systems.config.Config;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.misc.NbtUtils;
import meteordevelopment.meteorclient.utils.misc.input.Input;
import meteordevelopment.meteorclient.utils.render.DisplayItemUtils;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Items;
import org.apache.commons.lang3.SystemUtils;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.mojang.blaze3d.platform.InputConstants.*;
import static meteordevelopment.meteorclient.utils.Utils.getWindowHeight;
import static meteordevelopment.meteorclient.utils.Utils.getWindowWidth;

public class ModulesScreen extends TabScreen {
    private WCategoryController controller;
    private WWindow searchWindow;
    private WTextBox searchTextBox;

    public ModulesScreen(GuiTheme theme) {
        super(theme, Tabs.get().getFirst());
    }

    @Override
    public void initWidgets() {
        controller = add(new WCategoryController()).widget();

        // Help
        if (theme.modulesHelpText()) {
            WVerticalList help = add(theme.verticalList()).pad(4).bottom().widget();
            help.add(theme.label("Left click - Toggle module"));
            help.add(theme.label("Right click - Open module settings"));
            help.add(theme.label("Middle click - Add or remove favorite"));
        }
    }

    @Override
    protected void init() {
        super.init();
        controller.refresh();
    }

    // Category

    protected WWindow createCategory(WContainer c, Category category, List<Module> moduleList) {
        WWindow w = theme.window(category.name);
        w.id = category.name;
        w.padding = 0;
        w.spacing = 0;

        if (theme.categoryIcons()) {
            w.beforeHeaderInit = wContainer -> wContainer.add(theme.item(category.icon.get())).pad(2);
        }

        c.add(w);
        w.view.scrollOnlyWhenMouseOver = true;
        w.view.hasScrollBar = false;
        w.view.spacing = 0;

        for (Module module : moduleList) {
            w.add(theme.module(module)).expandX();
        }

        return w;
    }

    // Search

    protected void createSearchW(WContainer w, String text) {
        if (!text.isEmpty()) {
            // Titles
            List<Pair<Module, String>> modules = Modules.get().searchTitles(text);

            if (!modules.isEmpty()) {
                WSection section = w.add(theme.section("Modules")).expandX().widget();
                section.spacing = 0;

                int count = 0;
                for (Pair<Module, String> p : modules) {
                    if (count >= Config.get().moduleSearchCount.get() || count >= modules.size()) break;
                    section.add(theme.module(p.getFirst(), p.getSecond())).expandX();
                    count++;
                }
            }

            // Settings
            Set<Module> settings = Modules.get().searchSettingTitles(text);

            if (!settings.isEmpty()) {
                WSection section = w.add(theme.section("Settings")).expandX().widget();
                section.spacing = 0;

                int count = 0;
                for (Module module : settings) {
                    if (count >= Config.get().moduleSearchCount.get() || count >= settings.size()) break;
                    section.add(theme.module(module)).expandX();
                    count++;
                }
            }
        }
    }

    protected WWindow createSearch(WContainer c) {
        WWindow w = theme.window("Search");
        w.id = "search";
        searchWindow = w;

        if (theme.categoryIcons()) {
            w.beforeHeaderInit = wContainer -> wContainer.add(theme.item(DisplayItemUtils.toStack(Items.COMPASS))).pad(2);
        }

        c.add(w);
        w.view.scrollOnlyWhenMouseOver = true;
        w.view.hasScrollBar = false;
        w.view.maxHeight -= 20;

        WVerticalList l = theme.verticalList();

        WTextBox text = w.add(theme.textBox("")).minWidth(140).expandX().widget();
        text.setFocused(true);
        searchTextBox = text;
        text.action = () -> {
            l.clear();
            createSearchW(l, text.get());
        };

        w.add(l).expandX();
        createSearchW(l, text.get());

        return w;
    }

    @Override
    public boolean keyPressed(@NonNull KeyEvent input) {
        if (locked) return false;

        boolean ctrl = SystemUtils.IS_OS_MAC
            ? Input.modsMatch(input.modifiers(), MOD_SUPER)
            : Input.modsMatch(input.modifiers(), MOD_CONTROL);

        if (ctrl && input.key() == KEY_F) {
            if (searchWindow != null) searchWindow.setExpanded(true);
            if (searchTextBox != null) {
                searchTextBox.setFocused(true);
                searchTextBox.setCursorMax();
            }

            return true;
        }

        return super.keyPressed(input);
    }

    // Favorites

    protected Cell<WWindow> createFavorites(WContainer c) {
        boolean hasFavorites = Modules.get().getAll().stream().anyMatch(module -> module.favorite);
        if (!hasFavorites) return null;

        WWindow w = theme.window("Favorites");
        w.id = "favorites";
        w.padding = 0;
        w.spacing = 0;

        if (theme.categoryIcons()) {
            w.beforeHeaderInit = wContainer -> wContainer.add(theme.item(DisplayItemUtils.toStack(Items.NETHER_STAR))).pad(2);
        }

        Cell<WWindow> cell = c.add(w);
        w.view.scrollOnlyWhenMouseOver = true;
        w.view.hasScrollBar = false;
        w.view.spacing = 0;

        createFavoritesW(w);
        return cell;
    }

    protected boolean createFavoritesW(WWindow w) {
        List<Module> modules = new ArrayList<>();

        for (Module module : Modules.get().getAll()) {
            if (module.favorite) {
                modules.add(module);
            }
        }

        modules.sort((o1, o2) -> String.CASE_INSENSITIVE_ORDER.compare(o1.title, o2.title));

        for (Module module : modules) {
            w.add(theme.module(module)).expandX();
        }

        return !modules.isEmpty();
    }

    public void refreshFavorites() {
        if (controller != null) controller.refresh();
    }

    @Override
    public boolean toClipboard() {
        return NbtUtils.toClipboard(Modules.get());
    }

    @Override
    public boolean fromClipboard() {
        return NbtUtils.fromClipboard(Modules.get());
    }

    @Override
    public void reload() {
    }

    // Stuff

    protected class WCategoryController extends WContainer {
        public final List<WWindow> windows = new ArrayList<>();
        private Cell<WWindow> favorites;

        @Override
        public void init() {
            List<Module> moduleList = new ArrayList<>();
            for (Category category : Modules.loopCategories()) {
                for (Module module : Modules.get().getGroup(category)) {
                    if (!Config.get().hiddenModules.get().contains(module)) {
                        moduleList.add(module);
                    }
                }

                // Ensure empty categories are not shown
                if (!moduleList.isEmpty()) {
                    windows.add(createCategory(this, category, moduleList));
                    moduleList.clear();
                }
            }

            windows.add(createSearch(this));

            refresh();
        }

        protected void refresh() {
            if (favorites == null) {
                favorites = createFavorites(this);
                if (favorites != null) windows.add(favorites.widget());
            } else {
                favorites.widget().clear();

                if (!createFavoritesW(favorites.widget())) {
                    remove(favorites);
                    windows.remove(favorites.widget());
                    favorites = null;
                }
            }
        }

        @Override
        protected void onCalculateWidgetPositions() {
            if (theme.gridSnapping()) {
                calculateGridPositions();
                return;
            }

            double pad = theme.scale(4);
            double h = theme.scale(40);

            double x = this.x + pad;
            double y = this.y;

            for (Cell<?> cell : cells) {
                double windowWidth = getWindowWidth();
                double windowHeight = getWindowHeight();

                if (x + cell.width > windowWidth) {
                    x = x + pad;
                    y += h;
                }

                if (x > windowWidth) {
                    x = windowWidth / 2.0 - cell.width / 2.0;
                    if (x < 0) x = 0;
                }
                if (y > windowHeight) {
                    y = windowHeight / 2.0 - cell.height / 2.0;
                    if (y < 0) y = 0;
                }

                cell.x = x;
                cell.y = y;

                cell.width = cell.widget().width;
                cell.height = cell.widget().height;

                cell.alignWidget();

                x += cell.width + pad;
            }
        }

        // Grid

        private static class Slot {
            private int column, row;
            private double x, y;
        }

        private double columnWidth;
        private int columns = 1;

        // Scrolling, for rows that do not fit on the screen
        private double scroll, targetScroll, contentHeight;

        private void calculateGridPositions() {
            // Every column is as wide as the widest window
            columnWidth = 0;
            for (Cell<?> cell : cells) columnWidth = Math.max(columnWidth, cell.widget().width);

            double gap = theme.gridGap();
            int fit = (int) Math.max(1, (getWindowWidth() - gap) / (columnWidth + gap));
            columns = Math.max(1, Math.min(fit, cells.size()));

            for (Cell<?> cell : cells) {
                WWindow window = (WWindow) cell.widget();
                window.gridManaged = true;
                window.onDrop = () -> drop(window);
                window.width = columnWidth;
            }

            Map<WWindow, Slot> slots = layout(null);

            for (Cell<?> cell : cells) {
                WWindow window = (WWindow) cell.widget();
                Slot slot = slots.get(window);

                if (Double.isNaN(window.gridX)) {
                    window.gridX = slot.x;
                    window.gridY = slot.y;
                }

                cell.x = window.gridX;
                cell.y = window.gridY;
                cell.width = window.width;
                cell.height = window.height;

                cell.alignWidget();
            }
        }

        private double gridLeft() {
            double gap = theme.gridGap();
            return Math.max(gap, (getWindowWidth() - columns * (columnWidth + gap) + gap) / 2);
        }

        private double gridTop() {
            // Leaves room for the tab bar
            return theme.scale(40);
        }

        /** Works out where every window goes. A dragged window gets the slot it would drop into. */
        private Map<WWindow, Slot> layout(WWindow dragged) {
            double gap = theme.gridGap();
            double left = gridLeft();
            double top = gridTop();

            List<WWindow> order = new ArrayList<>();
            Map<WWindow, Double> rows = new HashMap<>();

            for (Cell<?> cell : cells) {
                WWindow window = (WWindow) cell.widget();
                if (window == dragged) continue;

                WindowConfig config = theme.getWindowConfig(window.id);
                order.add(window);
                rows.put(window, config.row >= 0 ? (double) config.row : 1000.0 + order.size());
            }

            if (dragged != null) {
                int column = (int) Math.floor((dragged.x + dragged.width / 2 - left + gap / 2) / (columnWidth + gap));
                column = Math.max(0, Math.min(column, columns - 1));

                // Count the windows above the drop point, using the layout without the dragged window
                Map<WWindow, Slot> others = stack(order, rows, null, 0, left, top, gap);
                int row = 0;

                for (WWindow window : order) {
                    Slot slot = others.get(window);
                    if (slot.column == column && slot.y + window.shownHeight() / 2 < dragged.y + dragged.headerHeight() / 2) row++;
                }

                // Make room by moving everything from that row down
                for (WWindow window : order) {
                    Slot slot = others.get(window);
                    rows.put(window, (double) slot.row);
                }

                order.add(dragged);
                rows.put(dragged, row - 0.5);

                return stack(order, rows, dragged, column, left, top, gap);
            }

            return stack(order, rows, null, 0, left, top, gap);
        }

        private Map<WWindow, Slot> stack(List<WWindow> windows, Map<WWindow, Double> rows, WWindow dragged, int draggedColumn, double left, double top, double gap) {
            List<WWindow> sorted = new ArrayList<>(windows);
            sorted.sort(Comparator.comparingDouble(rows::get));

            double[] bottoms = new double[columns];
            int[] counts = new int[columns];
            Arrays.fill(bottoms, top);

            Map<WWindow, Slot> slots = new HashMap<>();
            int index = 0;
            contentHeight = 0;

            for (WWindow window : sorted) {
                WindowConfig config = theme.getWindowConfig(window.id);
                double height = window.shownHeight();
                int column;

                if (window == dragged) column = draggedColumn;
                else {
                    if (config.column >= 0) column = Math.min(config.column, columns - 1);
                    else column = index < columns ? index : shortest(bottoms);
                }

                Slot slot = new Slot();
                slot.column = column;
                slot.row = counts[column]++;
                slot.x = left + column * (columnWidth + gap);
                slot.y = bottoms[column] - scroll;

                bottoms[column] += height + gap;
                contentHeight = Math.max(contentHeight, bottoms[column]);
                slots.put(window, slot);
                index++;
            }

            return slots;
        }

        private int shortest(double[] bottoms) {
            int shortest = 0;

            for (int i = 1; i < bottoms.length; i++) {
                if (bottoms[i] < bottoms[shortest]) shortest = i;
            }

            return shortest;
        }

        private void drop(WWindow dropped) {
            Map<WWindow, Slot> slots = layout(dropped);

            // Save every slot so the arrangement stays the same next time
            slots.forEach((window, slot) -> {
                WindowConfig config = theme.getWindowConfig(window.id);
                config.column = slot.column;
                config.row = slot.row;
            });

            dropped.gridX = dropped.x;
            dropped.gridY = dropped.y;
        }

        @Override
        public boolean render(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
            if (!theme.gridSnapping()) return super.render(renderer, mouseX, mouseY, delta);

            WWindow dragged = null;

            for (Cell<?> cell : cells) {
                WWindow window = (WWindow) cell.widget();
                if (window.isBeingDragged()) dragged = window;
            }

            double previousScroll = scroll;
            updateScroll(dragged, mouseY, delta);

            // Scrolling moves everything at once, only rearranging glides
            if (scroll != previousScroll) {
                for (Cell<?> cell : cells) {
                    WWindow window = (WWindow) cell.widget();
                    if (window != dragged) window.move(0, previousScroll - scroll);
                }
            }

            Map<WWindow, Slot> slots = layout(dragged);

            // Glide windows into their slots
            double step = Math.min(1, delta * 18);

            for (Cell<?> cell : cells) {
                WWindow window = (WWindow) cell.widget();

                if (window != dragged) {
                    Slot slot = slots.get(window);
                    double dx = slot.x - window.x;
                    double dy = slot.y - window.y;

                    if (Math.abs(dx) > 0.5 || Math.abs(dy) > 0.5) window.move(dx * step, dy * step);
                }

                window.gridX = window.x;
                window.gridY = window.y;
            }

            if (dragged != null) renderGrid(renderer, dragged, slots.get(dragged));

            // Keep scrolled windows from covering the tab bar
            boolean clip = scroll > 0.5;
            if (clip) renderer.scissorStart(0, gridTop(), getWindowWidth(), getWindowHeight() - gridTop());

            boolean result = super.render(renderer, mouseX, mouseY, delta);

            if (clip) renderer.scissorEnd();

            // Drawn last so it stays on top of the others
            if (dragged != null) dragged.render(renderer, mouseX, mouseY, delta);

            return result;
        }

        private void updateScroll(WWindow dragged, double mouseY, double delta) {
            double max = Math.max(0, contentHeight + theme.gridGap() - getWindowHeight());

            if (dragged != null) {
                // Leave empty space below to drop into, and scroll when dragging near an edge
                max = Math.max(0, contentHeight + theme.scale(250) - getWindowHeight());

                if (mouseY > getWindowHeight() - theme.scale(60)) targetScroll += delta * theme.scale(700);
                else if (mouseY < gridTop() + theme.scale(20)) targetScroll -= delta * theme.scale(700);
            }

            targetScroll = Mth.clamp(targetScroll, 0, max);
            scroll += (targetScroll - scroll) * Math.min(1, delta * 18);
            if (Math.abs(targetScroll - scroll) < 0.5) scroll = targetScroll;
        }

        @Override
        public boolean onMouseScrolled(double amount) {
            // Only reached when no window list used the scroll
            if (!theme.gridSnapping()) return false;

            targetScroll -= theme.scale(amount * 60);
            return true;
        }

        @Override
        protected boolean isSortedVertically() {
            return !theme.gridSnapping();
        }

        @Override
        protected void renderWidget(WWidget widget, GuiRenderer renderer, double mouseX, double mouseY, double delta) {
            if (theme.gridSnapping() && widget instanceof WWindow window && window.isBeingDragged()) return;

            super.renderWidget(widget, renderer, mouseX, mouseY, delta);
        }

        private void renderGrid(GuiRenderer renderer, WWindow dragged, Slot target) {
            Color accent = theme.gridColor();
            Color column = new Color(accent.r, accent.g, accent.b, 25);
            Color line = new Color(accent.r, accent.g, accent.b, 90);
            Color slot = new Color(accent.r, accent.g, accent.b, 70);

            double gap = theme.gridGap();
            double left = gridLeft();
            double top = gridTop();
            double height = getWindowHeight() - top - gap;
            double thickness = theme.scale(1);

            for (int i = 0; i < columns; i++) {
                double x = left + i * (columnWidth + gap);

                renderer.quad(x, top, columnWidth, height, column);
                renderer.quad(x, top, thickness, height, line);
                renderer.quad(x + columnWidth - thickness, top, thickness, height, line);
            }

            // Row lines above every window in the grid
            for (Cell<?> cell : cells) {
                WWindow window = (WWindow) cell.widget();
                if (window != dragged) renderer.quad(window.x, window.y - gap / 2 - thickness, columnWidth, thickness, line);
            }

            // Where the window will land
            renderer.quad(target.x, target.y, columnWidth, dragged.shownHeight(), slot);
        }
    }
}
