/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.gui.themes.meteor;

import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.render.color.Color;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Dimmed night sky with twinkling and shooting stars behind the GUI. */
public final class StarlightBackground {
    private static final Random random = new Random();
    private static final List<Star> stars = new ArrayList<>();

    private static double time;
    private static double nextShootingStar = 2;
    private static double shootingStarted = -10;
    private static double shootingX, shootingY;

    private StarlightBackground() {
    }

    public static void render(GuiRenderer renderer, MeteorGuiTheme theme, double deltaSeconds) {
        double width = Utils.getWindowWidth();
        double height = Utils.getWindowHeight();

        if (theme.dimBackground.get()) {
            Color top = new Color(8, 10, 24, 120);
            Color bottom = new Color(30, 42, 100, 160);
            renderer.quad(0, 0, width, height, top, top, bottom, bottom);
        }

        time += deltaSeconds;

        if (!theme.starfield.get()) return;

        while (stars.size() < theme.starCount.get()) stars.add(new Star(random.nextDouble(), random.nextDouble(), random.nextDouble() * 6.28, 0.6 + random.nextDouble() * 2, 1 + random.nextInt(3)));
        while (stars.size() > theme.starCount.get()) stars.removeLast();

        for (Star star : stars) {
            int alpha = (int) (60 + 150 * (0.5 + 0.5 * Math.sin(time * star.speed + star.phase)));
            double size = theme.scale(star.size);

            // Slow sideways drift that wraps around the screen
            double x = ((star.x + time * 0.002 * star.size) % 1) * width;

            renderer.quad(x, star.y * height, size, size, new Color(190, 205, 255, alpha));
        }

        if (theme.shootingStars.get()) renderShootingStar(renderer, theme, width, height);
    }

    private static void renderShootingStar(GuiRenderer renderer, MeteorGuiTheme theme, double width, double height) {
        if (time >= nextShootingStar) {
            shootingStarted = time;
            shootingX = random.nextDouble() * width * 0.8;
            shootingY = random.nextDouble() * height * 0.4;
            nextShootingStar = time + 3 + random.nextDouble() * 4;
        }

        double progress = (time - shootingStarted) / 0.9;
        if (progress < 0 || progress > 1) return;

        double headX = shootingX + progress * width * 0.25;
        double headY = shootingY + progress * height * 0.25;
        double size = theme.scale(3);

        for (int i = 0; i < 24; i++) {
            double back = i * theme.scale(4);
            int alpha = (int) (230 * (1 - i / 24.0) * (1 - progress));

            renderer.quad(headX - back, headY - back * (height / width), size, size, new Color(150, 178, 255, alpha));
        }
    }

    private record Star(double x, double y, double phase, double speed, int size) {
    }
}
