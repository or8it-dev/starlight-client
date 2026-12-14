/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.combat;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.entity.DamageUtils;
import meteordevelopment.meteorclient.utils.entity.Target;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import meteordevelopment.meteorclient.utils.player.Rotations;
import meteordevelopment.meteorclient.utils.player.SwingMode;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class CrystalGuard extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Double> damage = sgGeneral.add(new DoubleSetting.Builder()
        .name("min-damage")
        .description("Only breaks crystals that would do at least this much damage.")
        .defaultValue(6)
        .range(1, 36)
        .sliderRange(1, 36)
        .build()
    );

    private final Setting<Double> range = sgGeneral.add(new DoubleSetting.Builder()
        .name("range")
        .description("Reach.")
        .defaultValue(4.5)
        .range(1, 6)
        .sliderRange(1, 6)
        .build()
    );

    private final Setting<Integer> delay = sgGeneral.add(new IntSetting.Builder()
        .name("delay")
        .description("Ticks between hits.")
        .defaultValue(2)
        .range(0, 20)
        .sliderRange(0, 20)
        .build()
    );

    private int wait;

    public CrystalGuard() {
        super(Categories.Combat, "crystal-guard", "Breaks end crystals that would hurt you badly.");
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.level == null || mc.gameMode == null) return;
        if (wait > 0) {
            wait--;
            return;
        }

        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof EndCrystal) || !PlayerUtils.isWithin(entity, range.get())) continue;

            float hurt = DamageUtils.crystalDamage(mc.player, entity.position());
            // Breaking it sets it off, so never do that if it would kill you
            if (hurt < damage.get() || hurt >= PlayerUtils.getTotalHealth()) continue;

            Rotations.rotate(Rotations.getYaw(entity), Rotations.getPitch(entity, Target.Body), 40, () -> {
                mc.gameMode.attack(mc.player, entity);
                SwingMode.Both.attackSwing(InteractionHand.MAIN_HAND);
            });
            wait = delay.get();
            return;
        }
    }
}
