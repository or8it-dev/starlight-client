/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.combat;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.friends.Friends;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.entity.Target;
import meteordevelopment.meteorclient.utils.entity.simulator.ProjectileEntitySimulator;
import meteordevelopment.meteorclient.utils.misc.input.Input;
import meteordevelopment.meteorclient.utils.player.Rotations;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class AutoShield extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Boolean> projectiles = sgGeneral.add(new BoolSetting.Builder()
        .name("projectiles")
        .description("Blocks incoming arrows and other projectiles.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> bows = sgGeneral.add(new BoolSetting.Builder()
        .name("drawn-bows")
        .description("Blocks when a nearby player is drawing a bow at you.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> explosives = sgGeneral.add(new BoolSetting.Builder()
        .name("explosives")
        .description("Blocks lit TNT and creepers that are close.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> face = sgGeneral.add(new BoolSetting.Builder()
        .name("face-threat")
        .description("Turns toward the threat, since shields only block the front.")
        .defaultValue(true)
        .build()
    );

    private final ProjectileEntitySimulator simulator = new ProjectileEntitySimulator();
    private int hold;
    private boolean blocking;

    public AutoShield() {
        super(Categories.Combat, "auto-shield", "Raises the shield in your offhand when something is about to hit you.");
    }

    @Override
    public void onDeactivate() {
        release();
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.level == null) return;

        Entity threat = null;
        if (mc.gui.screen() == null && mc.player.getOffhandItem().getItem() == Items.SHIELD) threat = findThreat();

        if (threat == null) {
            // Stay up for a few ticks so it does not flicker
            if (hold > 0) hold--;
            else release();
        }
        else {
            hold = 5;
            if (face.get()) Rotations.rotate(Rotations.getYaw(threat), Rotations.getPitch(threat, Target.Body), 30);
        }

        if (hold > 0) {
            mc.options.keyUse.setDown(true);
            blocking = true;
        }
    }

    private Entity findThreat() {
        AABB body = mc.player.getBoundingBox().inflate(0.5);

        for (Entity entity : mc.level.entitiesForRendering()) {
            if (projectiles.get() && entity instanceof Projectile projectile && projectile.getOwner() != mc.player && simulator.set(projectile)) {
                Vec3 last = new Vec3(simulator.pos.x, simulator.pos.y, simulator.pos.z);

                for (int tick = 0; tick < 20; tick++) {
                    boolean stop = simulator.tick().shouldStop;
                    Vec3 next = new Vec3(simulator.pos.x, simulator.pos.y, simulator.pos.z);
                    if (body.contains(next) || body.clip(last, next).isPresent()) return entity;
                    if (stop) break;
                    last = next;
                }
            }

            if (bows.get() && entity instanceof Player player && player != mc.player && Friends.get().shouldAttack(player)
                && player.isUsingItem() && player.getUseItem().getItem() == Items.BOW && mc.player.distanceToSqr(player) < 30 * 30) {
                Vec3 toYou = mc.player.getEyePosition().subtract(player.getEyePosition()).normalize();
                if (player.getViewVector(1).dot(toYou) > 0.97) return entity;
            }

            if (explosives.get() && (entity instanceof PrimedTnt || entity.getType() == EntityTypes.CREEPER) && mc.player.distanceToSqr(entity) < 5 * 5) return entity;
        }

        return null;
    }

    private void release() {
        hold = 0;
        if (!blocking) return;

        mc.options.keyUse.setDown(Input.isPressed(mc.options.keyUse));
        blocking = false;
    }
}
