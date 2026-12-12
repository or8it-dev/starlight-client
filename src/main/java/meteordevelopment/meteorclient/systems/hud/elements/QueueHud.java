/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.hud.elements;

import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.systems.hud.HudElement;
import meteordevelopment.meteorclient.systems.hud.HudElementInfo;
import meteordevelopment.meteorclient.systems.hud.HudRenderer;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.misc.QueueTracker;
import meteordevelopment.meteorclient.utils.render.color.Color;

public class QueueHud extends HudElement {
    public static final HudElementInfo<QueueHud> INFO = new HudElementInfo<>(Hud.GROUP, "queue", "Displays queue position and ETA.", QueueHud::new);

    private static final Color WHITE = new Color(255, 255, 255, 255);

    public QueueHud() {
        super(INFO);
    }

    @Override
    public void render(HudRenderer renderer) {
        QueueTracker tracker = Modules.get().get(QueueTracker.class);
        boolean queued = tracker != null && tracker.inQueue();

        if (!queued && !isInEditor()) {
            setSize(0, 0);
            return;
        }

        String text = queued ? "Queue: " + tracker.getPosition() + "  ETA: " + tracker.getEta() : "Queue: 123  ETA: 45m";
        double scale = Hud.get().getTextScale();

        renderer.text(text, x, y, WHITE, true, scale);
        setSize(renderer.textWidth(text, true, scale), renderer.textHeight(true, scale));
    }
}
