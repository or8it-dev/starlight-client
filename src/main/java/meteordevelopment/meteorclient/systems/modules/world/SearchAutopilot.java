/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.world;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.pathing.PathManagers;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import meteordevelopment.meteorclient.utils.starlight.Notifications;
import meteordevelopment.meteorclient.utils.starlight.Travel;
import meteordevelopment.orbit.EventHandler;

public class SearchAutopilot extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Pattern> pattern = sgGeneral.add(new EnumSetting.Builder<Pattern>()
        .name("pattern")
        .description("Spiral outwards, sweep a grid, or fly straight.")
        .defaultValue(Pattern.Spiral)
        .build()
    );

    private final Setting<Integer> spacing = sgGeneral.add(new IntSetting.Builder()
        .name("spacing")
        .description("Chunks between passes.")
        .defaultValue(8)
        .min(1)
        .sliderRange(1, 32)
        .visible(() -> pattern.get() != Pattern.Straight)
        .build()
    );

    private final Setting<Integer> gridLength = sgGeneral.add(new IntSetting.Builder()
        .name("grid-length")
        .description("Length of each grid pass in blocks.")
        .defaultValue(2000)
        .min(100)
        .sliderRange(500, 10000)
        .visible(() -> pattern.get() == Pattern.Grid)
        .build()
    );

    private final Setting<Boolean> elytra = sgGeneral.add(new BoolSetting.Builder()
        .name("use-elytra")
        .description("Let Baritone fly with an elytra. Nether only.")
        .defaultValue(false)
        .build()
    );

    // Kept across reconnects so a search can resume
    private String world;
    private int originX, originZ, targetX, targetZ, leg;
    private float startYaw;
    private int idleTicks;
    private boolean pathing;

    public SearchAutopilot() {
        super(Categories.World, "search-autopilot", "Uses Baritone to search an area in a spiral, grid or straight line.");
    }

    @Override
    public void onActivate() {
        if (!Travel.available()) {
            error("This needs Baritone.");
            toggle();
            return;
        }

        String current = Utils.getFileWorldName() + "/" + PlayerUtils.getDimension().name();
        if (!current.equals(world)) {
            world = current;
            originX = targetX = mc.player.getBlockX();
            originZ = targetZ = mc.player.getBlockZ();
            startYaw = mc.player.getYRot();
            leg = 0;
            nextTarget();
        }

        idleTicks = 0;
        pathing = false;
    }

    @Override
    public void onDeactivate() {
        Travel.stop();
        // Turning it off by hand starts fresh next time, disconnecting does not
        if (!Modules.get().isDeactivating()) world = null;
    }

    @Override
    public String getInfoString() {
        return pattern.get() + " " + leg;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (!(Utils.getFileWorldName() + "/" + PlayerUtils.getDimension().name()).equals(world)) {
            Notifications.info("Search Autopilot", "stopped: world changed");
            toggle();
            return;
        }

        if (Travel.horizontalDistance(targetX, targetZ) < (elytra.get() ? 64 : 24)) {
            nextTarget();
            pathing = false;
        }

        if (!pathing) {
            Travel.to(targetX, targetZ, elytra.get());
            pathing = true;
            idleTicks = 0;
            return;
        }

        // Ask again if Baritone gave up or was stopped
        if (PathManagers.get().isPathing()) idleTicks = 0;
        else if (++idleTicks > 100) pathing = false;
    }

    private void nextTarget() {
        int step = spacing.get() * 16;

        switch (pattern.get()) {
            case Spiral -> {
                // Leg lengths grow 1, 1, 2, 2, 3, 3...
                int length = (leg / 2 + 1) * step;
                switch (leg % 4) {
                    case 0 -> targetX += length;
                    case 1 -> targetZ += length;
                    case 2 -> targetX -= length;
                    default -> targetZ -= length;
                }
            }
            case Grid -> {
                // Long pass, step over, long pass back, step over
                switch (leg % 4) {
                    case 0 -> targetX = originX + gridLength.get();
                    case 2 -> targetX = originX;
                    default -> targetZ += step;
                }
            }
            case Straight -> {
                double radians = Math.toRadians(startYaw);
                targetX += (int) Math.round(-Math.sin(radians) * 2000);
                targetZ += (int) Math.round(Math.cos(radians) * 2000);
            }
        }

        leg++;
    }

    public enum Pattern {
        Spiral,
        Grid,
        Straight
    }
}
