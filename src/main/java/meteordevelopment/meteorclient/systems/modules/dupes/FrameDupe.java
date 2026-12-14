/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.dupes;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.player.SwingMode;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class FrameDupe extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Integer> delay = sgGeneral.add(new IntSetting.Builder()
        .name("delay")
        .description("Ticks between each step.")
        .defaultValue(4)
        .range(1, 40)
        .sliderRange(1, 40)
        .build()
    );

    private final Setting<Boolean> breakFrame = sgGeneral.add(new BoolSetting.Builder()
        .name("break-frame")
        .description("Also breaks the frame each cycle and places a new one.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Integer> cycles = sgGeneral.add(new IntSetting.Builder()
        .name("cycles")
        .description("Stops after this many cycles. 0 keeps going.")
        .defaultValue(0)
        .range(0, 500)
        .sliderRange(0, 500)
        .build()
    );

    private BlockHitResult support;
    private int itemSlot, timer, done;
    private boolean popped;

    public FrameDupe() {
        super(Categories.Dupes, "frame-dupe", "Place, fill and break loop for plugin servers that have a frame dupe. Hold the item and look at a block.");
    }

    @Override
    public void onActivate() {
        timer = 0;
        done = 0;
        popped = false;
        support = null;

        if (mc.player == null) return;
        itemSlot = mc.player.getInventory().getSelectedSlot();
        if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) support = hit;
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.gameMode == null || mc.gui.screen() != null) return;
        if (timer-- > 0) return;
        timer = delay.get();

        ItemFrame frame = findFrame();

        if (frame == null) {
            popped = false;
            placeFrame();
        }
        else if (frame.getItem().isEmpty()) {
            if (popped && breakFrame.get()) {
                attack(frame);
                popped = false;
                return;
            }

            popped = false;
            if (mc.player.getInventory().getItem(itemSlot).isEmpty()) {
                info("Out of items, stopping.");
                toggle();
                return;
            }

            InvUtils.swap(itemSlot, false);
            mc.gameMode.interact(mc.player, frame, new EntityHitResult(frame, frame.getBoundingBox().getCenter()), InteractionHand.MAIN_HAND);
        }
        else {
            attack(frame);
            popped = true;

            if (cycles.get() > 0 && ++done >= cycles.get()) toggle();
        }
    }

    private void attack(ItemFrame frame) {
        mc.gameMode.attack(mc.player, frame);
        SwingMode.Both.attackSwing(InteractionHand.MAIN_HAND);
    }

    private void placeFrame() {
        FindItemResult frames = InvUtils.findInHotbar(Items.ITEM_FRAME, Items.GLOW_ITEM_FRAME);
        if (support == null || !frames.found()) {
            warning("Look at a block and keep item frames in your hotbar, then turn this on again.");
            toggle();
            return;
        }

        InvUtils.swap(frames.slot(), false);
        mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, support);
    }

    private ItemFrame findFrame() {
        ItemFrame best = null;
        double bestDistance = 4.5 * 4.5;

        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof ItemFrame frame)) continue;

            double distance = mc.player.getEyePosition().distanceToSqr(frame.position());
            if (distance < bestDistance) {
                best = frame;
                bestDistance = distance;
            }
        }

        return best;
    }
}
