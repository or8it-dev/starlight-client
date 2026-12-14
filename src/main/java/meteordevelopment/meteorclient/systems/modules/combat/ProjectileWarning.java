/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.combat;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.friends.Friends;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.entity.simulator.ProjectileEntitySimulator;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.arrow.SpectralArrow;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class ProjectileWarning extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Double> margin = sgGeneral.add(new DoubleSetting.Builder()
        .name("margin")
        .description("How close to you a path has to pass to count.")
        .defaultValue(0.5)
        .range(0, 3)
        .sliderRange(0, 3)
        .build()
    );

    private final Setting<Boolean> arrowsOnly = sgGeneral.add(new BoolSetting.Builder()
        .name("arrows-only")
        .description("Ignores snowballs, potions, fireballs and other projectiles.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Boolean> ignoreFriends = sgGeneral.add(new BoolSetting.Builder()
        .name("ignore-friends")
        .description("No warning for projectiles thrown by friends.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Boolean> sound = sgGeneral.add(new BoolSetting.Builder()
        .name("sound")
        .description("Plays a sound with the warning.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> render = sgGeneral.add(new BoolSetting.Builder()
        .name("render-path")
        .description("Draws the path of incoming projectiles.")
        .defaultValue(true)
        .build()
    );

    private static final Color LINE = new Color(255, 80, 80, 220);
    private final ProjectileEntitySimulator simulator = new ProjectileEntitySimulator();
    private final Set<Integer> warned = new HashSet<>();
    private final List<List<Vec3>> paths = new ArrayList<>();

    public ProjectileWarning() {
        super(Categories.Combat, "projectile-warning", "Warns you when an arrow or other projectile is about to hit you.");
    }

    @Override
    public void onDeactivate() {
        warned.clear();
        paths.clear();
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        paths.clear();
        if (mc.player == null || mc.level == null) return;

        AABB body = mc.player.getBoundingBox().inflate(margin.get());
        Set<Integer> alive = new HashSet<>();

        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof Projectile projectile)) continue;
            if (arrowsOnly.get() && !(projectile instanceof Arrow || projectile instanceof SpectralArrow)) continue;

            alive.add(entity.getId());

            Entity owner = projectile.getOwner();
            if (owner == mc.player) continue;
            if (ignoreFriends.get() && owner instanceof Player player && Friends.get().isFriend(player)) continue;
            if (!simulator.set(projectile)) continue;

            List<Vec3> path = new ArrayList<>();
            Vec3 last = new Vec3(simulator.pos.x, simulator.pos.y, simulator.pos.z);
            path.add(last);

            for (int tick = 1; tick <= 100; tick++) {
                boolean stop = simulator.tick().shouldStop;
                Vec3 next = new Vec3(simulator.pos.x, simulator.pos.y, simulator.pos.z);
                path.add(next);

                if (body.contains(next) || body.clip(last, next).isPresent()) {
                    paths.add(path);
                    if (warned.add(entity.getId())) warn(projectile, tick);
                    break;
                }

                if (stop) break;
                last = next;
            }
        }

        warned.retainAll(alive);
    }

    private void warn(Projectile projectile, int ticks) {
        double yaw = Math.toDegrees(Math.atan2(-(projectile.getX() - mc.player.getX()), projectile.getZ() - mc.player.getZ()));
        double relative = Mth.wrapDegrees(yaw - mc.player.getYRot());

        String side;
        if (Math.abs(relative) <= 45) side = "in front";
        else if (Math.abs(relative) >= 135) side = "behind you";
        else side = relative > 0 ? "on your right" : "on your left";

        warning("%s %s, hits in %.1fs.", projectile.getName().getString(), side, ticks / 20.0);
        if (sound.get()) mc.player.playSound(SoundEvents.NOTE_BLOCK_HARP.value(), 2f, 2f);
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (!render.get()) return;

        for (List<Vec3> path : paths) {
            for (int i = 1; i < path.size(); i++) {
                Vec3 from = path.get(i - 1);
                Vec3 to = path.get(i);
                event.renderer.line(from.x, from.y, from.z, to.x, to.y, to.z, LINE);
            }
        }
    }
}
