/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.movement;

import meteordevelopment.meteorclient.utils.starlight.AntiCheat;
import java.util.concurrent.ThreadLocalRandom;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.input.Input;
import meteordevelopment.meteorclient.utils.player.SwingMode;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class ScaffoldPlus extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<AntiCheat> antiCheat = sgGeneral.add(new EnumSetting.Builder<AntiCheat>()
        .name("anticheat")
        .description("Sets how early it sneaks and how fast it places. Custom uses your own settings below.")
        .defaultValue(AntiCheat.Custom)
        .build()
    );

    private final Setting<Double> edge = sgGeneral.add(new DoubleSetting.Builder()
        .name("edge")
        .description("How close to the edge before it sneaks.")
        .defaultValue(0.1)
        .range(0, 0.29)
        .sliderRange(0, 0.29)
        .build()
    );

    private final Setting<Boolean> place = sgGeneral.add(new BoolSetting.Builder()
        .name("auto-place")
        .description("Right clicks for you when you look at the side of the block under you.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Integer> maxDelay = sgGeneral.add(new IntSetting.Builder()
        .name("max-delay")
        .description("Longest random wait between placements, in ticks.")
        .defaultValue(3)
        .range(1, 8)
        .sliderRange(1, 8)
        .build()
    );

    private int wait;
    private boolean sneaking;

    public ScaffoldPlus() {
        super(Categories.Movement, "scaffold++", "Helps you bridge like a player: sneaks at edges and places the block you are looking at.");
    }

    @Override
    public void onDeactivate() {
        release();
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.level == null) return;

        boolean bridging = mc.gui.screen() == null && mc.player.getMainHandItem().getItem() instanceof BlockItem && mc.player.getXRot() > 60;
        if (!bridging) {
            release();
            return;
        }

        double margin = antiCheat.get().pick(edge.get(), 0.1, 0.15, 0.05);
        boolean atEdge = mc.player.onGround()
            && mc.level.noCollision(mc.player, mc.player.getBoundingBox().move(0, -0.5, 0).inflate(-margin, 0, -margin));

        if (atEdge) {
            mc.options.keyShift.setDown(true);
            sneaking = true;
        }
        else release();

        if (wait > 0) {
            wait--;
            return;
        }

        if (place.get() && mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
            && hit.getDirection().getAxis().isHorizontal() && hit.getBlockPos().getY() < mc.player.getY()) {
            mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hit);
            SwingMode.Both.interactSwing(InteractionHand.MAIN_HAND);
            wait = 1 + ThreadLocalRandom.current().nextInt(antiCheat.get().pick(maxDelay.get(), 3, 4, 1));
        }
    }

    private void release() {
        if (!sneaking) return;

        mc.options.keyShift.setDown(Input.isPressed(mc.options.keyShift));
        sneaking = false;
    }
}
