/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.combat;

import java.util.HashSet;
import java.util.Set;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.item.PrimedTnt;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class ExplosionWarning extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Double> range = sgGeneral.add(new DoubleSetting.Builder()
        .name("range")
        .description("How close counts.")
        .defaultValue(8)
        .range(2, 32)
        .sliderRange(2, 32)
        .build()
    );

    private final Setting<Boolean> tnt = sgGeneral.add(new BoolSetting.Builder()
        .name("tnt")
        .description("Lit TNT.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> creepers = sgGeneral.add(new BoolSetting.Builder()
        .name("creepers")
        .description("Creepers.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> crystals = sgGeneral.add(new BoolSetting.Builder()
        .name("end-crystals")
        .description("End crystals.")
        .defaultValue(true)
        .build()
    );

    private final Set<Integer> warned = new HashSet<>();

    public ExplosionWarning() {
        super(Categories.Combat, "explosion-warning", "Warns you about lit TNT, creepers and end crystals nearby.");
    }

    @Override
    public void onDeactivate() {
        warned.clear();
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null || mc.level == null) return;

        Set<Integer> near = new HashSet<>();

        for (Entity entity : mc.level.entitiesForRendering()) {
            String name;
            if (tnt.get() && entity instanceof PrimedTnt) name = "Lit TNT";
            else if (creepers.get() && entity.getType() == EntityTypes.CREEPER) name = "Creeper";
            else if (crystals.get() && entity instanceof EndCrystal) name = "End crystal";
            else continue;

            if (!PlayerUtils.isWithin(entity, range.get())) continue;

            near.add(entity.getId());
            if (warned.add(entity.getId())) warning("%s %.0f blocks away.", name, Math.sqrt(mc.player.distanceToSqr(entity)));
        }

        warned.retainAll(near);
    }
}
