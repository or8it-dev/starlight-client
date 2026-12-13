/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.themes.meteor.widgets;

import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.themes.meteor.MeteorGuiTheme;
import meteordevelopment.meteorclient.gui.themes.meteor.MeteorWidget;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.gui.widgets.containers.WWindow;
import meteordevelopment.meteorclient.utils.render.color.Color;

public class WMeteorWindow extends WWindow implements MeteorWidget {
    private double intro;

    public WMeteorWindow(WWidget icon, String title) {
        super(icon, title);
    }

    @Override
    protected WHeader header(WWidget icon) {
        return new WMeteorHeader(icon);
    }

    @Override
    public boolean render(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
        if (!visible || intro >= 1 || !theme().animations.get()) {
            intro = 1;
            return super.render(renderer, mouseX, mouseY, delta);
        }

        // Unfold the window when the screen opens
        intro = Math.min(1, intro + delta * 4);
        double eased = 1 - Math.pow(1 - intro, 3);

        renderer.scissorStart(x, y, width, header.height + (height - header.height) * eased);
        boolean result = super.render(renderer, mouseX, mouseY, delta);
        renderer.scissorEnd();

        return result;
    }

    @Override
    protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
        if (expanded || animProgress > 0) {
            renderer.quad(x, y + header.height, width, height - header.height, theme().backgroundColor.get());
        }
    }

    private class WMeteorHeader extends WHeader {
        public WMeteorHeader(WWidget icon) {
            super(icon);
        }

        @Override
        protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
            MeteorGuiTheme theme = theme();
            Color left = theme.accentColor.get();
            Color right = theme.headerGradient.get();

            boolean closed = !expanded && animProgress == 0;

            renderer.quad(x, y, width, height, left, right);

            // Soft glow under the header
            if (!closed) {
                Color glow = new Color(right.r, right.g, right.b, 90);
                Color clear = new Color(right.r, right.g, right.b, 0);
                renderer.quad(x, y + height, width, theme.scale(5), glow, glow, clear, clear);
            }
        }
    }
}
