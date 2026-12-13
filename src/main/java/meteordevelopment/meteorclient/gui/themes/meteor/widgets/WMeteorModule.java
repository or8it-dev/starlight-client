/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.themes.meteor.widgets;

import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.screens.ModulesScreen;
import meteordevelopment.meteorclient.gui.themes.meteor.MeteorGuiTheme;
import meteordevelopment.meteorclient.gui.themes.meteor.MeteorWidget;
import meteordevelopment.meteorclient.gui.utils.AlignmentX;
import meteordevelopment.meteorclient.gui.widgets.pressable.WPressable;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.Color;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.util.Mth;

import static com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT;
import static com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_MIDDLE;
import static com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT;
import static meteordevelopment.meteorclient.MeteorClient.mc;

public class WMeteorModule extends WPressable implements MeteorWidget {
    private final Module module;
    private final String title;

    private double titleWidth;

    private double hoverProgress;
    private double activeProgress;

    private double rippleX;
    private double rippleProgress = 1;

    public WMeteorModule(Module module, String title) {
        this.module = module;
        this.title = title;
        this.tooltip = module.description;

        activeProgress = module.isActive() ? 1 : 0;
    }

    @Override
    public double pad() {
        return theme.scale(4);
    }

    @Override
    protected void onCalculateSize() {
        double pad = pad();

        if (titleWidth == 0) titleWidth = theme.textWidth(title);

        width = pad + titleWidth + pad;
        height = pad + theme.textHeight() + pad;
    }

    @Override
    public boolean onMouseClicked(MouseButtonEvent click, boolean doubled) {
        if (mouseOver) {
            rippleX = click.x();
            rippleProgress = 0;
        }

        if (mouseOver && click.button() == MOUSE_BUTTON_MIDDLE) {
            module.favorite = !module.favorite;

            // Refresh after this click has been handled, as it rebuilds the widgets
            mc.execute(() -> {
                if (mc.gui.screen() instanceof ModulesScreen screen) screen.refreshFavorites();
            });

            return true;
        }

        return super.onMouseClicked(click, doubled);
    }

    @Override
    protected void onPressed(int button) {
        if (button == MOUSE_BUTTON_LEFT) module.toggle();
        else if (button == MOUSE_BUTTON_RIGHT) mc.gui.setScreen(theme.moduleScreen(module));
    }

    @Override
    protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
        MeteorGuiTheme theme = theme();
        double pad = pad();
        boolean animate = theme.animations.get();

        hoverProgress = animate ? Mth.clamp(hoverProgress + delta * 8 * (mouseOver ? 1 : -1), 0, 1) : (mouseOver ? 1 : 0);
        activeProgress = animate ? Mth.clamp(activeProgress + delta * 6 * (module.isActive() ? 1 : -1), 0, 1) : (module.isActive() ? 1 : 0);

        double hover = 1 - Math.pow(1 - hoverProgress, 3);
        double active = 1 - Math.pow(1 - activeProgress, 3);

        Color background = theme.moduleBackground.get();
        Color accent = theme.accentColor.get();

        if (hover > 0) {
            renderer.quad(x, y, width, height, withAlpha(background, (int) (background.a * 0.7 * hover)));
        }

        if (active > 0) {
            Color start = withAlpha(accent, (int) (110 * active));
            Color end = withAlpha(background, (int) (background.a * active));

            renderer.quad(x, y, width, height, start, end);
            renderer.quad(x, y + height * (1 - active) / 2, theme.scale(2), height * active, accent);
        }

        if (theme.clickRipple.get() && rippleProgress < 1) {
            rippleProgress = Math.min(1, rippleProgress + delta * 3);

            double spread = width * rippleProgress;
            double from = Math.max(x, rippleX - spread);
            double to = Math.min(x + width, rippleX + spread);

            renderer.quad(from, y, to - from, height, withAlpha(accent, (int) (90 * (1 - rippleProgress))));
        }

        double x = this.x + pad;
        double w = width - pad * 2;

        if (theme.moduleAlignment.get() == AlignmentX.Center) {
            x += w / 2 - titleWidth / 2;
        } else if (theme.moduleAlignment.get() == AlignmentX.Right) {
            x += w - titleWidth;
        }

        // Nudge the title towards the middle while hovered
        if (animate) x += theme.scale(3) * hover * (theme.moduleAlignment.get() == AlignmentX.Right ? -1 : 1);

        renderer.text(title, x, y + pad, theme.textColor.get(), false);

        if (module.favorite) {
            double size = theme.scale(3);
            renderer.quad(this.x + width - size, y, size, size, theme.favoriteColor.get());
        }
    }

    private static Color withAlpha(Color color, int alpha) {
        return new Color(color.r, color.g, color.b, alpha);
    }
}
