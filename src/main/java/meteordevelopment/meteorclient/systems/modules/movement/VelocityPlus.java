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

public class VelocityPlus extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<AntiCheat> antiCheat = sgGeneral.add(new EnumSetting.Builder<AntiCheat>()
        .name("anticheat")
        .description("Sets how often it reacts. NCP also shrinks the knockback a little. Custom uses your own settings below.")
        .defaultValue(AntiCheat.Custom)
        .build()
    );

    private final Setting<Integer> chance = sgGeneral.add(new IntSetting.Builder()
        .name("chance")
        .description("Percent of hits it reacts to.")
        .defaultValue(85)
        .range(1, 100)
        .sliderRange(1, 100)
        .build()
    );

    private final Setting<Boolean> sprinting = sgGeneral.add(new BoolSetting.Builder()
        .name("only-sprinting")
        .description("Only reacts while you are sprinting.")
        .defaultValue(false)
        .build()
    );

    private int lastHurt;
    private boolean pressed;

    public VelocityPlus() {
        super(Categories.Movement, "velocity++", "Takes less knockback by jumping the moment you are hit, using only a normal key press.");
    }

    @Override
    public void onDeactivate() {
        release();
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null) return;
        release();

        int hurt = mc.player.hurtTime;
        boolean newHit = hurt > lastHurt;
        lastHurt = hurt;

        if (!newHit || !mc.player.onGround() || mc.gui.screen() != null) return;
        if (sprinting.get() && !mc.player.isSprinting()) return;
        // Fall and fire damage do not push you
        if (mc.player.getDeltaMovement().horizontalDistanceSqr() < 0.01) return;
        if (ThreadLocalRandom.current().nextInt(100) >= antiCheat.get().pick(chance.get(), 90, 70, 100)) return;

        if (antiCheat.get() == AntiCheat.NCP) {
            Vec3 velocity = mc.player.getDeltaMovement();
            mc.player.setDeltaMovement(velocity.x * 0.8, velocity.y, velocity.z * 0.8);
        }

        mc.options.keyJump.setDown(true);
        pressed = true;
    }

    private void release() {
        if (!pressed) return;

        mc.options.keyJump.setDown(Input.isPressed(mc.options.keyJump));
        pressed = false;
    }
}
