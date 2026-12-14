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
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import meteordevelopment.meteorclient.utils.player.Rotations;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class PanicPearl extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Double> health = sgGeneral.add(new DoubleSetting.Builder()
        .name("health")
        .description("Throws when health plus absorption is at or below this.")
        .defaultValue(8)
        .range(1, 30)
        .sliderRange(1, 30)
        .build()
    );

    private final Setting<Integer> cooldown = sgGeneral.add(new IntSetting.Builder()
        .name("cooldown")
        .description("Ticks before it can throw again.")
        .defaultValue(100)
        .range(20, 400)
        .sliderRange(20, 400)
        .build()
    );

    private int wait;

    public PanicPearl() {
        super(Categories.Combat, "panic-pearl", "Throws an ender pearl away from danger when your health gets low.");
    }

    @Override
    public void onActivate() {
        wait = 0;
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.gameMode == null || mc.gui.screen() != null) return;
        if (wait > 0) {
            wait--;
            return;
        }
        if (PlayerUtils.getTotalHealth() > health.get()) return;

        Player enemy = null;
        for (Player player : mc.level.players()) {
            if (player == mc.player || Friends.get().isFriend(player)) continue;
            if (enemy == null || mc.player.distanceToSqr(player) < mc.player.distanceToSqr(enemy)) enemy = player;
        }

        // Only panic when somebody is actually around
        if (enemy == null || mc.player.distanceToSqr(enemy) > 24 * 24) return;

        FindItemResult pearl = InvUtils.findInHotbar(Items.ENDER_PEARL);
        if (!pearl.found()) return;

        wait = cooldown.get();
        double away = Rotations.getYaw(enemy) + 180;

        Rotations.rotate(away, -30, 100, () -> {
            InvUtils.swap(pearl.slot(), true);
            mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
            InvUtils.swapBack();
            warning("Panic pearl thrown.");
        });
    }
}
