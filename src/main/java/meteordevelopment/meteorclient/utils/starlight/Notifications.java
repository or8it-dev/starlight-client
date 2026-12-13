/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.utils.starlight;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.systems.config.Config;
import meteordevelopment.meteorclient.systems.hud.HudRenderer;
import meteordevelopment.meteorclient.utils.PostInit;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.orbit.EventHandler;

import java.util.ArrayList;
import java.util.List;

import static meteordevelopment.meteorclient.MeteorClient.mc;

/** Popups for module toggles and messages. Sizes and colors come from the Notifications settings in Config. */
public final class Notifications {
    public enum Corner {
        BottomRight,
        BottomLeft,
        TopRight,
        TopLeft
    }

    public enum Animation {
        Slide,
        Fade,
        Rise,
        None
    }

    public enum Level {
        Info,
        Warning,
        Error
    }

    private static final double ANIMATION_MS = 220;
    private static final int MAX_LINES = 8;

    private static final List<Popup> popups = new ArrayList<>();
    private static long lastFrame;

    private Notifications() {
    }

    @PostInit
    public static void init() {
        MeteorClient.EVENT_BUS.subscribe(Notifications.class);
    }

    public static void toggled(String title, boolean on) {
        Config config = Config.get();
        add("toggle:" + title, title, on ? "ON" : "OFF", on ? config.notificationOnColor.get() : config.notificationOffColor.get(), true);
    }

    public static void info(String title, String message) {
        message(title, message, Level.Info, title + ":" + message);
    }

    /** A message with the same key as one already on screen replaces it. */
    public static void message(String title, String message, Level level, String key) {
        Config config = Config.get();

        Color color = switch (level) {
            case Info -> config.notificationInfoColor.get();
            case Warning -> config.notificationWarningColor.get();
            case Error -> config.notificationErrorColor.get();
        };

        add(key, title, message.replaceAll("§.", ""), color, false);
    }

    private static void add(String key, String title, String text, Color color, boolean toggle) {
        mc.execute(() -> {
            long now = System.currentTimeMillis();
            Popup popup = null;

            for (Popup other : popups) {
                if (other.key.equals(key)) popup = other;
            }

            if (popup == null) {
                popup = new Popup(key);
                popup.created = now;
                popups.add(popup);
            } else {
                // Keep it where it is and restart its timer without replaying the entrance
                popup.count = !toggle && popup.text.equals(text) ? popup.count + 1 : 1;
                popup.created = Math.max(popup.created, now - (long) ANIMATION_MS);
            }

            popup.title = title;
            popup.text = text;
            popup.color = color;
            popup.toggle = toggle;

            while (popups.size() > Config.get().notificationMax.get()) popups.removeFirst();
        });
    }

    @EventHandler
    private static void onRender(Render2DEvent event) {
        long now = System.currentTimeMillis();
        double frameSeconds = Math.min(0.1, (now - lastFrame) / 1000.0);
        lastFrame = now;

        if (popups.isEmpty() || Utils.isLoading()) return;

        Config config = Config.get();
        popups.removeIf(popup -> now - popup.created > lifetime(popup, config));
        if (popups.isEmpty() || mc.gameRenderer.gameRenderState().guiRenderState.isHudHidden) return;

        HudRenderer renderer = HudRenderer.INSTANCE;
        renderer.begin(event.graphics);

        double scale = config.notificationScale.get();
        double pad = config.notificationPadding.get() * scale;
        double spacing = config.notificationSpacing.get() * scale;
        double margin = config.notificationMargin.get();
        double bar = 3 * scale;
        double lineHeight = renderer.textHeight(true, scale);
        double maxTextWidth = config.notificationMaxWidth.get() * scale;

        Corner corner = config.notificationCorner.get();
        boolean right = corner == Corner.BottomRight || corner == Corner.TopRight;
        boolean bottom = corner == Corner.BottomRight || corner == Corner.BottomLeft;
        Animation animation = config.notificationAnimation.get();

        double edge = bottom ? Utils.getWindowHeight() - margin : margin;

        // Newest is closest to the corner
        for (int i = popups.size() - 1; i >= 0; i--) {
            Popup popup = popups.get(i);
            String title = popup.count > 1 ? popup.title + " (x" + popup.count + ")" : popup.title;

            List<String> lines = popup.toggle ? List.of() : wrap(renderer, popup.text, maxTextWidth, scale);

            double contentWidth = renderer.textWidth(title, true, scale);
            if (popup.toggle) contentWidth += renderer.textWidth("  " + popup.text, true, scale);
            for (String line : lines) contentWidth = Math.max(contentWidth, renderer.textWidth(line, true, scale));

            double width = Math.max(config.notificationMinWidth.get() * scale, contentWidth + pad * 2 + bar);
            double height = lineHeight * (1 + lines.size()) + pad * 2;

            double life = lifetime(popup, config);
            double age = now - popup.created;
            double t = animation == Animation.None ? 1 : Math.max(0, Math.min(1, Math.min(age, life - age) / ANIMATION_MS));
            double eased = 1 - Math.pow(1 - t, 3);

            double targetY = bottom ? edge - height : edge;
            if (Double.isNaN(popup.y) || animation == Animation.None) popup.y = targetY;
            else popup.y += (targetY - popup.y) * Math.min(1, frameSeconds * 15);

            double x = right ? Utils.getWindowWidth() - margin - width : margin;
            double y = popup.y;
            double alpha = 1;

            switch (animation) {
                case Slide -> x += (right ? 1 : -1) * (width + margin) * (1 - eased);
                case Fade -> alpha = eased;
                case Rise -> {
                    alpha = eased;
                    y += (bottom ? 1 : -1) * 16 * scale * (1 - eased);
                }
                case None -> {
                }
            }

            renderer.quad(x, y, width, height, fade(config.notificationBackground.get(), alpha));

            Color accent = fade(popup.color, alpha);
            Color textColor = fade(config.notificationTextColor.get(), alpha);
            double textX = x + bar + pad;

            renderer.quad(x, y, bar, height, accent);

            double titleEnd = textX + renderer.textWidth(title, true, scale);
            renderer.text(title, textX, y + pad, popup.toggle ? textColor : accent, true, scale);
            if (popup.toggle) renderer.text("  " + popup.text, titleEnd, y + pad, accent, true, scale);

            for (int line = 0; line < lines.size(); line++) {
                renderer.text(lines.get(line), textX, y + pad + lineHeight * (line + 1), textColor, true, scale);
            }

            if (config.notificationProgressBar.get()) {
                double remaining = Math.max(0, 1 - age / life);
                renderer.quad(x, y + height - 2 * scale, width * remaining, 2 * scale, accent);
            }

            edge = bottom ? targetY - spacing : targetY + height + spacing;
        }

        renderer.end();
    }

    private static double lifetime(Popup popup, Config config) {
        double seconds = config.notificationDuration.get();

        // Longer messages stay up longer
        if (!popup.toggle) seconds += Math.min(6, popup.text.length() / 25.0);

        return seconds * 1000;
    }

    private static Color fade(Color color, double alpha) {
        return new Color(color.r, color.g, color.b, (int) (color.a * alpha));
    }

    private static List<String> wrap(HudRenderer renderer, String text, double maxWidth, double scale) {
        List<String> lines = new ArrayList<>();

        for (String paragraph : text.split("\n")) {
            StringBuilder line = new StringBuilder();

            for (String word : paragraph.split(" ")) {
                String candidate = line.isEmpty() ? word : line + " " + word;

                if (renderer.textWidth(candidate, true, scale) <= maxWidth) {
                    line = new StringBuilder(candidate);
                    continue;
                }

                if (!line.isEmpty()) lines.add(line.toString());

                // Break up words that are too long for a line of their own
                String rest = word;
                while (rest.length() > 1 && renderer.textWidth(rest, true, scale) > maxWidth) {
                    int cut = rest.length() - 1;
                    while (cut > 1 && renderer.textWidth(rest.substring(0, cut), true, scale) > maxWidth) cut--;

                    lines.add(rest.substring(0, cut));
                    rest = rest.substring(cut);
                }

                line = new StringBuilder(rest);
            }

            if (!line.isEmpty()) lines.add(line.toString());
        }

        if (lines.size() > MAX_LINES) {
            lines = new ArrayList<>(lines.subList(0, MAX_LINES));
            lines.set(MAX_LINES - 1, lines.get(MAX_LINES - 1) + " ...");
        }

        return lines;
    }

    private static class Popup {
        private final String key;
        private String title;
        private String text;
        private Color color;
        private boolean toggle;
        private long created;
        private int count = 1;
        private double y = Double.NaN;

        private Popup(String key) {
            this.key = key;
        }
    }
}
