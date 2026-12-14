/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.movement;

import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import meteordevelopment.meteorclient.utils.starlight.AntiCheat;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import meteordevelopment.meteorclient.utils.world.Dimension;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class NoFallPlus extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<AntiCheat> antiCheat = sgGeneral.add(new EnumSetting.Builder<AntiCheat>()
        .name("anticheat")
        .description("Grim and Vulcan use the water bucket. NCP tells the server you are on the ground instead. Custom uses your own settings below.")
        .defaultValue(AntiCheat.Custom)
        .build()
    );

    private final Setting<Double> height = sgGeneral.add(new DoubleSetting.Builder()
        .name("fall-distance")
        .description("Only acts after falling this far.")
        .defaultValue(4)
        .range(3, 30)
        .sliderRange(3, 30)
        .build()
    );

    private final Setting<Boolean> pickUp = sgGeneral.add(new BoolSetting.Builder()
        .name("pick-up")
        .description("Takes the water back after you land.")
        .defaultValue(true)
        .build()
    );

    private int stage, ticks;
    private float oldPitch;

    public NoFallPlus() {
        super(Categories.Movement, "no-fall++", "Saves you with a water bucket like a player would, then picks the water back up.");
    }

    @Override
    public void onActivate() {
        stage = 0;
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.level == null || mc.gameMode == null) return;

        if (antiCheat.get() == AntiCheat.NCP && stage == 0) {
            if (!mc.player.isFallFlying() && mc.player.fallDistance > 2) {
                mc.player.connection.send(new ServerboundMovePlayerPacket.StatusOnly(true, mc.player.horizontalCollision));
            }
            return;
        }

        if (stage == 0) {
            if (mc.gui.screen() != null || mc.player.isFallFlying() || mc.player.fallDistance < height.get()) return;
            if (PlayerUtils.getDimension() == Dimension.Nether) return;

            FindItemResult bucket = InvUtils.findInHotbar(Items.WATER_BUCKET);
            if (!bucket.found() || !groundBelow(3)) return;

            oldPitch = mc.player.getXRot();
            InvUtils.swap(bucket.slot(), true);
            mc.player.setXRot(90);
            mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
            stage = 1;
            ticks = 0;
            return;
        }

        ticks++;
        if (pickUp.get() && (mc.player.isInWater() || mc.player.onGround()) && ticks > 3 && mc.player.getMainHandItem().getItem() == Items.BUCKET) {
            mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
            finish();
        }
        else if (ticks > 30 || (!pickUp.get() && ticks > 3)) finish();
    }

    private boolean groundBelow(int distance) {
        return !mc.level.noCollision(mc.player, mc.player.getBoundingBox().expandTowards(0, -distance, 0));
    }

    private void finish() {
        mc.player.setXRot(oldPitch);
        InvUtils.swapBack();
        stage = 0;
    }
}
