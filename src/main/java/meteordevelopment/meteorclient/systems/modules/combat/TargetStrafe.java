/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.combat;

import java.util.concurrent.ThreadLocalRandom;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.friends.Friends;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.input.Input;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import meteordevelopment.orbit.EventHandler;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class TargetStrafe extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Double> range = sgGeneral.add(new DoubleSetting.Builder()
        .name("range")
        .description("How close a player has to be.")
        .defaultValue(4)
        .range(2, 8)
        .sliderRange(2, 8)
        .build()
    );

    private final Setting<Integer> flip = sgGeneral.add(new IntSetting.Builder()
        .name("switch-after")
        .description("Changes direction after about this many ticks.")
        .defaultValue(30)
        .range(5, 100)
        .sliderRange(5, 100)
        .build()
    );

    private boolean right, strafing;
    private int ticks;

    public TargetStrafe() {
        super(Categories.Combat, "target-strafe", "Circles a nearby player while you hold attack.");
    }

    @Override
    public void onDeactivate() {
        restore();
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.level == null) return;

        boolean fighting = mc.gui.screen() == null && mc.options.keyAttack.isDown()
            && mc.level.players().stream().anyMatch(player -> player != mc.player && Friends.get().shouldAttack(player) && PlayerUtils.isWithin(player, range.get()));

        if (!fighting) {
            restore();
            return;
        }

        if (mc.player.horizontalCollision || --ticks <= 0) {
            right = !right;
            ticks = flip.get() / 2 + ThreadLocalRandom.current().nextInt(flip.get());
        }

        mc.options.keyRight.setDown(right);
        mc.options.keyLeft.setDown(!right);
        strafing = true;
    }

    private void restore() {
        if (!strafing) return;

        mc.options.keyRight.setDown(Input.isPressed(mc.options.keyRight));
        mc.options.keyLeft.setDown(Input.isPressed(mc.options.keyLeft));
        strafing = false;
    }
}
