/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.utils.starlight;

import com.mojang.blaze3d.platform.InputConstants;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.meteor.KeyInputEvent;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.misc.StreamerMode;
import meteordevelopment.meteorclient.systems.modules.render.CoordinateHider;
import meteordevelopment.meteorclient.utils.PostInit;
import meteordevelopment.orbit.EventHandler;
import meteordevelopment.orbit.EventPriority;

import java.util.Random;

import static meteordevelopment.meteorclient.MeteorClient.mc;

/** Single place that decides what private information may be shown. */
public final class Privacy {
    // New random offsets every launch, so screenshots from different sessions don't line up.
    private static final int OFFSET_X = randomOffset();
    private static final int OFFSET_Z = randomOffset();

    private Privacy() {
    }

    @PostInit
    public static void init() {
        MeteorClient.EVENT_BUS.subscribe(Privacy.class);
    }

    public static boolean isStreaming() {
        Modules modules = Modules.get();
        return modules != null && modules.isActive(StreamerMode.class);
    }

    public static boolean isHidingCoords() {
        Modules modules = Modules.get();
        return modules != null && (modules.isActive(CoordinateHider.class) || modules.isActive(StreamerMode.class));
    }

    public static double x(double real) {
        return isHidingCoords() ? real + OFFSET_X : real;
    }

    public static double z(double real) {
        return isHidingCoords() ? real + OFFSET_Z : real;
    }

    public static int blockX(int real) {
        return isHidingCoords() ? real + OFFSET_X : real;
    }

    public static int blockZ(int real) {
        return isHidingCoords() ? real + OFFSET_Z : real;
    }

    private static int randomOffset() {
        Random random = new Random();
        int offset = (random.nextInt(30000) + 1000) * 16;
        return random.nextBoolean() ? offset : -offset;
    }

    // F3 shows real coordinates and F3+C copies them, so don't let it open while hiding.
    // It can still be pressed to close an overlay that is already open.
    @EventHandler(priority = EventPriority.HIGHEST)
    private static void onKey(KeyInputEvent event) {
        if (event.key() == InputConstants.KEY_F3 && isHidingCoords() && !mc.debugEntries.isOverlayVisible()) {
            event.cancel();
        }
    }
}
