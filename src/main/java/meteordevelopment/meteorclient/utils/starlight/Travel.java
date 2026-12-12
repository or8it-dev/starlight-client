/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.utils.starlight;

import meteordevelopment.meteorclient.pathing.BaritoneUtils;
import meteordevelopment.meteorclient.pathing.PathManagers;
import net.minecraft.core.BlockPos;

import static meteordevelopment.meteorclient.MeteorClient.mc;

/** All Starlight autopilots move through here, so they all use Baritone. */
public final class Travel {
    private Travel() {
    }

    public static boolean available() {
        return BaritoneUtils.IS_AVAILABLE;
    }

    /**
     * Heads to an X/Z position. With elytra enabled, Baritone flies there if it can (Nether only) and walks otherwise.
     *
     * @return true if flying
     */
    public static boolean to(int x, int z, boolean elytra) {
        if (elytra && mc.player != null) {
            int y = Math.clamp(mc.player.getBlockY(), 40, 100);
            if (PathManagers.get().flyTo(new BlockPos(x, y, z))) return true;
        }

        PathManagers.get().moveTo(new BlockPos(x, 0, z), true);
        return false;
    }

    public static void stop() {
        PathManagers.get().stop();
    }

    public static double horizontalDistance(int x, int z) {
        if (mc.player == null) return Double.MAX_VALUE;
        return Math.hypot(mc.player.getX() - x, mc.player.getZ() - z);
    }
}
