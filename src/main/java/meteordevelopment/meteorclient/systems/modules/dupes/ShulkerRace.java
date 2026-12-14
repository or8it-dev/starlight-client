/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.dupes;

import meteordevelopment.meteorclient.events.game.GameLeftEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class ShulkerRace extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Keybind> startKey = sgGeneral.add(new KeybindSetting.Builder()
        .name("race")
        .description("With the container open: starts breaking it and takes the items.")
        .defaultValue(Keybind.none())
        .action(this::start)
        .build()
    );

    private final Setting<Integer> takeAfter = sgGeneral.add(new IntSetting.Builder()
        .name("take-after")
        .description("Ticks of breaking before the items are taken. Tune this so it lands on the break.")
        .defaultValue(5)
        .range(0, 60)
        .sliderRange(0, 60)
        .build()
    );

    private final Setting<Boolean> anyContainer = sgGeneral.add(new BoolSetting.Builder()
        .name("any-container")
        .description("Also works on chests, barrels and other containers.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Boolean> autoStep = sgGeneral.add(new BoolSetting.Builder()
        .name("auto-step")
        .description("Raises take-after by one after every attempt, so you can find the right tick.")
        .defaultValue(false)
        .build()
    );

    private BlockPos target;
    private int containerId;
    private int elapsed = -1;
    private boolean taken;

    public ShulkerRace() {
        super(Categories.Dupes, "shulker-race", "Takes items out of an open shulker box while breaking it.");
    }

    @Override
    public void onDeactivate() {
        elapsed = -1;
    }

    private void start() {
        if (!DupeKeys.usable()) return;

        AbstractContainerMenu menu = mc.player.containerMenu;
        boolean valid = menu instanceof ShulkerBoxMenu || (anyContainer.get() && menu != mc.player.inventoryMenu);

        if (!valid || target == null) {
            warning("Open a shulker box first.");
            return;
        }

        DupeKeys.snapshot();
        containerId = menu.containerId;
        elapsed = 0;
        taken = false;
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null) return;

        // Remember the block you are looking at before its screen opens
        if (elapsed < 0) {
            if (mc.gui.screen() == null && mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) target = hit.getBlockPos();
            return;
        }

        if (!taken && elapsed >= takeAfter.get()) take();

        if (mc.level.getBlockState(target).isAir() || elapsed > 200) {
            elapsed = -1;
            if (autoStep.get()) {
                takeAfter.set(takeAfter.get() >= 40 ? 0 : takeAfter.get() + 1);
                info("Next try takes after %d ticks.", takeAfter.get());
            }
            return;
        }

        BlockUtils.breakBlock(target, true);
        elapsed++;
    }

    private void take() {
        taken = true;

        AbstractContainerMenu menu = mc.player.containerMenu;
        if (menu.containerId != containerId) return;

        // Everything except the last 36 slots belongs to the container
        for (int i = 0; i < menu.slots.size() - 36; i++) {
            if (!menu.slots.get(i).getItem().isEmpty()) {
                mc.gameMode.handleContainerInput(containerId, i, 0, ContainerInput.QUICK_MOVE, mc.player);
            }
        }
    }

    @EventHandler
    private void onGameLeft(GameLeftEvent event) {
        elapsed = -1;
        target = null;
    }
}
