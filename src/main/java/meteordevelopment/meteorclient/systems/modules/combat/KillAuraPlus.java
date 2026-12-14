/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.combat;

import meteordevelopment.meteorclient.utils.starlight.AntiCheat;
import java.util.concurrent.ThreadLocalRandom;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.friends.Friends;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.entity.SortPriority;
import meteordevelopment.meteorclient.utils.entity.Target;
import meteordevelopment.meteorclient.utils.entity.TargetUtils;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import meteordevelopment.meteorclient.utils.player.Rotations;
import meteordevelopment.meteorclient.utils.player.SwingMode;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class KillAuraPlus extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<AntiCheat> antiCheat = sgGeneral.add(new EnumSetting.Builder<AntiCheat>()
        .name("anticheat")
        .description("Sets reach, turn speed and timing. Custom uses your own settings below.")
        .defaultValue(AntiCheat.Custom)
        .build()
    );

    private final Setting<Double> range = sgGeneral.add(new DoubleSetting.Builder()
        .name("range")
        .description("Reach. Vanilla is 3.")
        .defaultValue(3)
        .range(1, 3)
        .sliderRange(1, 3)
        .build()
    );

    private final Setting<Double> turnSpeed = sgGeneral.add(new DoubleSetting.Builder()
        .name("turn-speed")
        .description("Most degrees your view turns in one tick.")
        .defaultValue(18)
        .range(3, 60)
        .sliderRange(3, 60)
        .build()
    );

    private final Setting<Boolean> holding = sgGeneral.add(new BoolSetting.Builder()
        .name("only-while-attacking")
        .description("Only works while you hold the attack button.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> mobs = sgGeneral.add(new BoolSetting.Builder()
        .name("mobs")
        .description("Also attacks hostile mobs.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Boolean> weapon = sgGeneral.add(new BoolSetting.Builder()
        .name("only-weapon")
        .description("Only works while holding a sword or axe.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Integer> jitter = sgGeneral.add(new IntSetting.Builder()
        .name("click-jitter")
        .description("Random extra ticks between hits.")
        .defaultValue(2)
        .range(0, 8)
        .sliderRange(0, 8)
        .build()
    );

    private int wait;

    public KillAuraPlus() {
        super(Categories.Combat, "kill-aura++", "A kill aura that turns, reaches and clicks within what a real player can do.");
    }

    @Override
    public void onActivate() {
        wait = 0;
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.gameMode == null || mc.gui.screen() != null || mc.player.isUsingItem()) return;
        if (holding.get() && !mc.options.keyAttack.isDown()) return;
        if (weapon.get() && !mc.player.getMainHandItem().is(ItemTags.SWORDS) && !mc.player.getMainHandItem().is(ItemTags.AXES)) return;

        Entity target = TargetUtils.get(this::isValid, SortPriority.ClosestAngle);
        if (target == null) return;

        turnTowards(target);

        if (wait > 0) {
            wait--;
            return;
        }
        if (mc.player.getAttackStrengthScale(0.5f) < 0.95f) return;

        // Only hit what your crosshair is really on
        Vec3 eye = mc.player.getEyePosition();
        Vec3 end = eye.add(mc.player.getViewVector(1).scale(reach()));
        if (target.getBoundingBox().clip(eye, end).isEmpty()) return;

        mc.gameMode.attack(mc.player, target);
        SwingMode.Both.attackSwing(InteractionHand.MAIN_HAND);
        wait = ThreadLocalRandom.current().nextInt(antiCheat.get().pick(jitter.get(), 1, 3, 1) + 1);
    }

    private boolean isValid(Entity entity) {
        if (entity == mc.player || !(entity instanceof LivingEntity living) || !living.isAlive()) return false;
        if (!PlayerUtils.isWithin(entity, reach() + 1) || !mc.player.hasLineOfSight(entity)) return false;

        if (entity instanceof Player player) return !player.isCreative() && Friends.get().shouldAttack(player);
        return mobs.get() && entity.getType().getCategory() == MobCategory.MONSTER;
    }

    private void turnTowards(Entity target) {
        float yaw = mc.player.getYRot();
        float pitch = mc.player.getXRot();

        double noise = antiCheat.get() == AntiCheat.Vulcan ? 1.5 : 0;
        double yawDifference = Mth.wrapDegrees(Rotations.getYaw(target) - yaw) + noise * (ThreadLocalRandom.current().nextDouble() * 2 - 1);
        double pitchDifference = Rotations.getPitch(target, Target.Body) - pitch + noise * (ThreadLocalRandom.current().nextDouble() * 2 - 1);
        double limit = antiCheat.get().pick(turnSpeed.get(), 30.0, 14.0, 45.0) * (0.7 + ThreadLocalRandom.current().nextDouble() * 0.3);

        mc.player.setYRot(yaw + mouseStep(Math.clamp(yawDifference, -limit, limit)));
        mc.player.setXRot(Math.clamp(pitch + mouseStep(Math.clamp(pitchDifference, -limit, limit)), -90, 90));
    }

    private double reach() {
        return antiCheat.get().pick(range.get(), 2.98, 2.9, 3.0);
    }

    /** A real mouse can only turn in steps set by your sensitivity, and anticheats look for that. */
    private float mouseStep(double degrees) {
        double f = mc.options.sensitivity().get() * 0.6 + 0.2;
        double step = f * f * f * 8 * 0.15;
        return (float) (Math.round(degrees / step) * step);
    }
}
