/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.world;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.starlight.Notifications;
import meteordevelopment.meteorclient.utils.starlight.Travel;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.util.Mth;

/** Follows old chunks, as detected by {@link NewChunks}, in the direction you were facing. */
public class TrailFollower extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Integer> lookAhead = sgGeneral.add(new IntSetting.Builder()
        .name("look-ahead")
        .description("How many chunks ahead to look for the trail.")
        .defaultValue(8)
        .min(2)
        .sliderRange(2, 16)
        .build()
    );

    private final Setting<Integer> cone = sgGeneral.add(new IntSetting.Builder()
        .name("turn-limit")
        .description("The largest turn in degrees to stay on a trail.")
        .defaultValue(60)
        .range(15, 120)
        .sliderRange(15, 120)
        .build()
    );

    private final Setting<Boolean> elytra = sgGeneral.add(new BoolSetting.Builder()
        .name("use-elytra")
        .description("Let Baritone fly with an elytra. Nether only.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Integer> giveUp = sgGeneral.add(new IntSetting.Builder()
        .name("give-up-after")
        .description("Seconds without any trail before stopping.")
        .defaultValue(30)
        .min(5)
        .sliderRange(5, 120)
        .build()
    );

    private final LongSet visited = new LongOpenHashSet();
    private float heading;
    private int targetX, targetZ;
    private boolean hasTarget;
    private int timer, lostSeconds;

    public TrailFollower() {
        super(Categories.World, "trail-follower", "Uses Baritone to follow trails of old chunks.");
    }

    @Override
    public void onActivate() {
        if (!Travel.available()) {
            error("This needs Baritone.");
            toggle();
            return;
        }

        Modules.get().get(NewChunks.class).enable();
        heading = mc.player.getYRot();
        visited.clear();
        hasTarget = false;
        timer = 0;
        lostSeconds = 0;
    }

    @Override
    public void onDeactivate() {
        if (hasTarget) Travel.stop();
        hasTarget = false;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        int chunkX = mc.player.getBlockX() >> 4;
        int chunkZ = mc.player.getBlockZ() >> 4;
        visited.add(((long) chunkX << 32) | (chunkZ & 0xFFFFFFFFL));

        if (++timer < 20) return;
        timer = 0;

        NewChunks chunks = Modules.get().get(NewChunks.class);
        double bestScore = -Double.MAX_VALUE;
        int bestX = 0, bestZ = 0;
        float bestBearing = 0;
        int range = lookAhead.get();

        for (int dx = -range; dx <= range; dx++) {
            for (int dz = -range; dz <= range; dz++) {
                double distance = Math.hypot(dx, dz);
                if (distance < 1.5 || distance > range) continue;

                int x = chunkX + dx;
                int z = chunkZ + dz;
                if (!chunks.isOld(x, z) || visited.contains(((long) x << 32) | (z & 0xFFFFFFFFL))) continue;

                float bearing = (float) Math.toDegrees(Math.atan2(-dx, dz));
                float turn = Math.abs(Mth.wrapDegrees(bearing - heading));
                if (turn > cone.get()) continue;

                // Prefer far chunks, but not ones that need a sharp turn
                double score = distance - range * 0.5 * (turn / cone.get());
                if (score > bestScore) {
                    bestScore = score;
                    bestX = x * 16 + 8;
                    bestZ = z * 16 + 8;
                    bestBearing = bearing;
                }
            }
        }

        if (bestScore == -Double.MAX_VALUE) {
            if (++lostSeconds >= giveUp.get()) {
                Notifications.info("Trail Follower", "lost the trail");
                toggle();
            }
            return;
        }

        lostSeconds = 0;

        // Recalculating a path is expensive, so keep the old target until it is close or clearly wrong
        boolean close = hasTarget && Travel.horizontalDistance(targetX, targetZ) < (elytra.get() ? 64 : 24);
        boolean changed = !hasTarget || Math.hypot(bestX - targetX, bestZ - targetZ) > 48;
        if (!close && !changed) return;

        heading += Mth.wrapDegrees(bestBearing - heading) * 0.5f;
        targetX = bestX;
        targetZ = bestZ;
        hasTarget = true;
        Travel.to(targetX, targetZ, elytra.get());
    }
}
