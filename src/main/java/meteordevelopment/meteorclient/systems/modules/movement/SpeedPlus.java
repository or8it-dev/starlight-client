/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.movement;

import net.minecraft.world.phys.Vec3;
import meteordevelopment.meteorclient.utils.starlight.AntiCheat;
import java.util.concurrent.ThreadLocalRandom;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.input.Input;
import meteordevelopment.orbit.EventHandler;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class SpeedPlus extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<AntiCheat> antiCheat = sgGeneral.add(new EnumSetting.Builder<AntiCheat>()
        .name("anticheat")
        .description("Sets jump timing. NCP also steers your speed toward where you look while airborne. Custom uses your own settings below.")
        .defaultValue(AntiCheat.Custom)
        .build()
    );

    private final Setting<Integer> maxDelay = sgGeneral.add(new IntSetting.Builder()
        .name("max-delay")
        .description("Random extra ticks on the ground before the next jump.")
        .defaultValue(1)
        .range(0, 5)
        .sliderRange(0, 5)
        .build()
    );

    private int wait;
    private boolean pressed;

    public SpeedPlus() {
        super(Categories.Movement, "speed++", "Sprint jumps for you while you hold forward. No speed changes for an anticheat to see.");
    }

    @Override
    public void onDeactivate() {
        release();
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null) return;

        boolean moving = mc.gui.screen() == null && mc.options.keyUp.isDown()
            && !mc.player.isShiftKeyDown() && !mc.player.isInWater() && !mc.player.isFallFlying();

        if (!moving) {
            release();
            return;
        }

        if (mc.player.getFoodData().getFoodLevel() > 6 && !mc.player.horizontalCollision) mc.player.setSprinting(true);

        if (!mc.player.onGround()) {
            release();
            wait = ThreadLocalRandom.current().nextInt(antiCheat.get().pick(maxDelay.get(), 1, 2, 0) + 1);
            if (antiCheat.get() == AntiCheat.NCP) strafe();
        }
        else if (wait-- <= 0) {
            mc.options.keyJump.setDown(true);
            pressed = true;
        }
    }

    /** Keeps the same speed but points it where you are looking. */
    private void strafe() {
        Vec3 velocity = mc.player.getDeltaMovement();
        double speed = velocity.horizontalDistance();
        double yaw = Math.toRadians(mc.player.getYRot());

        mc.player.setDeltaMovement(-Math.sin(yaw) * speed, velocity.y, Math.cos(yaw) * speed);
    }

    private void release() {
        if (!pressed) return;

        mc.options.keyJump.setDown(Input.isPressed(mc.options.keyJump));
        pressed = false;
    }
}
