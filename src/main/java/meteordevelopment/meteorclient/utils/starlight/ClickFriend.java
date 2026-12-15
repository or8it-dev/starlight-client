/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.utils.starlight;

import com.mojang.blaze3d.platform.InputConstants;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.meteor.KeyInputEvent;
import meteordevelopment.meteorclient.events.meteor.MouseClickEvent;
import meteordevelopment.meteorclient.systems.friends.Friend;
import meteordevelopment.meteorclient.systems.friends.Friends;
import meteordevelopment.meteorclient.utils.PreInit;
import meteordevelopment.meteorclient.utils.misc.input.Input;
import meteordevelopment.meteorclient.utils.misc.input.KeyAction;
import meteordevelopment.orbit.EventHandler;
import meteordevelopment.orbit.EventPriority;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import static meteordevelopment.meteorclient.MeteorClient.mc;

/** Hold Shift and F, then left click a player to add or remove them as a friend. */
public class ClickFriend {
    private static final double RANGE = 64;

    private ClickFriend() {
    }

    @PreInit
    public static void init() {
        MeteorClient.EVENT_BUS.subscribe(ClickFriend.class);
    }

    // F also swaps hands in vanilla, so hold that back while aiming at a player with shift down
    @EventHandler(priority = EventPriority.HIGH)
    private static void onKey(KeyInputEvent event) {
        if (event.action == KeyAction.Release || event.key() != InputConstants.KEY_F) return;
        if (shiftDown() && lookedAtPlayer() != null) event.cancel();
    }

    @EventHandler(priority = EventPriority.HIGH)
    private static void onClick(MouseClickEvent event) {
        if (event.action != KeyAction.Press || event.button() != InputConstants.MOUSE_BUTTON_LEFT) return;
        if (!shiftDown() || !Input.isKeyPressed(InputConstants.KEY_F)) return;

        Player player = lookedAtPlayer();
        if (player == null) return;

        event.cancel();
        String name = player.getName().getString();

        Friend friend = Friends.get().get(player);

        if (friend == null) {
            if (Friends.get().add(new Friend(player))) Notifications.info("Friends", "Added " + name + " as a friend.");
        }
        else if (Friends.get().remove(friend)) Notifications.info("Friends", "Removed " + name + " from your friends.");
    }

    private static boolean shiftDown() {
        return Input.isKeyPressed(InputConstants.KEY_LSHIFT) || Input.isKeyPressed(InputConstants.KEY_RSHIFT);
    }

    private static Player lookedAtPlayer() {
        if (mc.player == null || mc.level == null || mc.gui.screen() != null) return null;

        Vec3 start = mc.player.getEyePosition();
        Vec3 end = start.add(mc.player.getViewVector(1).scale(RANGE));
        Player best = null;
        double bestDistance = Double.MAX_VALUE;

        for (Player player : mc.level.players()) {
            if (player == mc.player || !mc.player.hasLineOfSight(player)) continue;

            Vec3 hit = player.getBoundingBox().inflate(0.2).clip(start, end).orElse(null);
            if (hit == null) continue;

            double distance = start.distanceToSqr(hit);
            if (distance < bestDistance) {
                best = player;
                bestDistance = distance;
            }
        }

        return best;
    }
}
