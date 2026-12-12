/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.utils.starlight;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.systems.hud.HudRenderer;
import meteordevelopment.meteorclient.utils.PostInit;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.orbit.EventHandler;

import java.util.ArrayList;
import java.util.List;

import static meteordevelopment.meteorclient.MeteorClient.mc;

/** Small popups in the bottom right corner. */
public final class Notifications {
    private static final long LIFETIME_MS = 2500;
    private static final long SLIDE_MS = 150;
    private static final int MAX = 6;

    private static final Color BACKGROUND = new Color(18, 20, 34, 215);
    private static final Color TEXT = new Color(255, 255, 255, 255);
    private static final Color ON = new Color(90, 220, 130, 255);
    private static final Color OFF = new Color(235, 90, 100, 255);
    private static final Color INFO = new Color(108, 142, 255, 255);

    private static final List<Popup> popups = new ArrayList<>();

    private Notifications() {
    }

    @PostInit
    public static void init() {
        MeteorClient.EVENT_BUS.subscribe(Notifications.class);
    }

    public static void toggled(String title, boolean on) {
        add(title, title, on ? "ON" : "OFF", on ? ON : OFF);
    }

    public static void info(String title, String message) {
        add(title + message, title, message, INFO);
    }

    private static void add(String key, String title, String status, Color color) {
        mc.execute(() -> {
            // Toggling the same module again replaces its popup instead of stacking
            popups.removeIf(popup -> popup.key.equals(key));
            popups.add(new Popup(key, title, status, color, System.currentTimeMillis()));
            while (popups.size() > MAX) popups.removeFirst();
        });
    }

    @EventHandler
    private static void onRender(Render2DEvent event) {
        if (popups.isEmpty() || Utils.isLoading()) return;

        long now = System.currentTimeMillis();
        popups.removeIf(popup -> now - popup.created > LIFETIME_MS);
        if (popups.isEmpty() || mc.gameRenderer.gameRenderState().guiRenderState.isHudHidden) return;

        HudRenderer renderer = HudRenderer.INSTANCE;
        renderer.begin(event.graphics);

        double pad = 6;
        double margin = 8;
        double height = renderer.textHeight(true) + pad * 2;
        double y = Utils.getWindowHeight() - margin - height;

        for (int i = popups.size() - 1; i >= 0; i--) {
            Popup popup = popups.get(i);

            double titleWidth = renderer.textWidth(popup.title + "  ", true);
            double width = titleWidth + renderer.textWidth(popup.status, true) + pad * 2;

            long age = now - popup.created;
            double slide = Math.min(1, Math.min(age, LIFETIME_MS - age) / (double) SLIDE_MS);
            double x = Utils.getWindowWidth() - (width + margin) * slide;

            renderer.quad(x, y, width, height, BACKGROUND);
            renderer.quad(x, y, 3, height, popup.color);
            renderer.text(popup.title, x + pad, y + pad, TEXT, true);
            renderer.text(popup.status, x + pad + titleWidth, y + pad, popup.color, true);

            y -= height + 4;
        }

        renderer.end();
    }

    private record Popup(String key, String title, String status, Color color, long created) {
    }
}
