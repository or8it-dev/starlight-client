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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.phys.Vec3;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class PearlWarning extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Boolean> friends = sgGeneral.add(new BoolSetting.Builder()
        .name("ignore-friends")
        .description("No warning for friends.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Double> range = sgGeneral.add(new DoubleSetting.Builder()
        .name("warn-range")
        .description("Popup when a pearl will land within this many blocks of you.")
        .defaultValue(24)
        .range(4, 128)
        .sliderRange(4, 128)
        .build()
    );

    private static final Color COLOR = new Color(190, 90, 255, 230);
    private final ProjectileEntitySimulator simulator = new ProjectileEntitySimulator();
    private final List<Vec3> landings = new ArrayList<>();
    private final Set<Integer> warned = new HashSet<>();

    public PearlWarning() {
        super(Categories.Combat, "pearl-warning", "Shows where enemy ender pearls are going to land.");
    }

    @Override
    public void onDeactivate() {
        landings.clear();
        warned.clear();
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        landings.clear();
        if (mc.player == null || mc.level == null) return;

        Set<Integer> alive = new HashSet<>();

        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof ThrownEnderpearl pearl)) continue;
            alive.add(entity.getId());

            Entity owner = pearl.getOwner();
            if (owner == mc.player) continue;
            if (friends.get() && owner instanceof Player player && Friends.get().isFriend(player)) continue;
            if (!simulator.set(pearl)) continue;

            for (int tick = 0; tick < 200; tick++) {
                if (!simulator.tick().shouldStop) continue;

                Vec3 landing = new Vec3(simulator.pos.x, simulator.pos.y, simulator.pos.z);
                landings.add(landing);

                double distance = Math.sqrt(mc.player.distanceToSqr(landing));
                if (distance <= range.get() && warned.add(entity.getId())) {
                    String name = owner == null ? "Someone" : owner.getName().getString();
                    warning("%s's pearl lands %.0f blocks from you.", name, distance);
                }
                break;
            }
        }

        warned.retainAll(alive);
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        for (Vec3 p : landings) {
            event.renderer.line(p.x - 0.5, p.y, p.z, p.x + 0.5, p.y, p.z, COLOR);
            event.renderer.line(p.x, p.y, p.z - 0.5, p.x, p.y, p.z + 0.5, COLOR);
            event.renderer.line(p.x, p.y, p.z, p.x, p.y + 3, p.z, COLOR);
        }
    }
}
