/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.combat;

import meteordevelopment.meteorclient.events.entity.player.AttackEntityEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.input.Input;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.entity.LivingEntity;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class WTap extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Integer> length = sgGeneral.add(new IntSetting.Builder()
        .name("length")
        .description("Ticks forward is released.")
        .defaultValue(1)
        .range(1, 5)
        .sliderRange(1, 5)
        .build()
    );

    private boolean pending, released;
    private int left;

    public WTap() {
        super(Categories.Combat, "w-tap", "Lets go of forward for a moment after each sprint hit, for more knockback.");
    }

    @Override
    public void onDeactivate() {
        restore();
        pending = false;
    }

    @EventHandler
    private void onAttack(AttackEntityEvent event) {
        if (mc.player != null && mc.player.isSprinting() && event.entity instanceof LivingEntity) pending = true;
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null) return;

        if (pending) {
            pending = false;
            left = length.get();
        }

        if (left > 0) {
            left--;
            mc.options.keyUp.setDown(false);
            released = true;
        }
        else restore();
    }

    private void restore() {
        if (!released) return;

        mc.options.keyUp.setDown(Input.isPressed(mc.options.keyUp));
        released = false;
    }
}
