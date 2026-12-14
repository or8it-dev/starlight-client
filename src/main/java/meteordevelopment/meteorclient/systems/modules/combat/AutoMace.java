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
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.item.Items;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class AutoMace extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Double> height = sgGeneral.add(new DoubleSetting.Builder()
        .name("min-fall")
        .description("How far you must have fallen.")
        .defaultValue(2)
        .range(0, 20)
        .sliderRange(0, 20)
        .build()
    );

    private final Setting<Boolean> back = sgGeneral.add(new BoolSetting.Builder()
        .name("swap-back")
        .description("Goes back to your old item afterwards.")
        .defaultValue(true)
        .build()
    );

    private boolean swapped;
    private int ticks;

    public AutoMace() {
        super(Categories.Combat, "auto-mace", "Switches to your mace for hits made while falling.");
    }

    @Override
    public void onActivate() {
        swapped = false;
    }

    // This runs before the attack is sent, so the mace is the item that lands
    @EventHandler
    private void onAttack(AttackEntityEvent event) {
        if (mc.player == null || mc.player.fallDistance < height.get() || mc.player.getMainHandItem().getItem() == Items.MACE) return;

        FindItemResult mace = InvUtils.findInHotbar(Items.MACE);
        if (!mace.found()) return;

        InvUtils.swap(mace.slot(), back.get());
        swapped = back.get();
        ticks = 0;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (swapped && ++ticks >= 2) {
            InvUtils.swapBack();
            swapped = false;
        }
    }
}
