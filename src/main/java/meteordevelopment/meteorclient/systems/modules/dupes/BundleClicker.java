/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.dupes;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.component.BundleContents;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class BundleClicker extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Keybind> startKey = sgGeneral.add(new KeybindSetting.Builder()
        .name("start")
        .description("Takes an item out of the first filled bundle and puts it back, over and over.")
        .defaultValue(Keybind.none())
        .action(this::start)
        .build()
    );

    private final Setting<Integer> perTick = sgGeneral.add(new IntSetting.Builder()
        .name("cycles-per-tick")
        .description("Extract and insert pairs sent each tick.")
        .defaultValue(5)
        .range(1, 50)
        .sliderRange(1, 50)
        .build()
    );

    private final Setting<Integer> duration = sgGeneral.add(new IntSetting.Builder()
        .name("duration")
        .description("How many ticks to keep going.")
        .defaultValue(10)
        .range(1, 200)
        .sliderRange(1, 200)
        .build()
    );

    private int bundleSlot, containerId, ticks;

    public BundleClicker() {
        super(Categories.Dupes, "bundle-clicker", "Fast bundle insert and extract sequences.");
    }

    @Override
    public void onDeactivate() {
        ticks = 0;
    }

    private void start() {
        if (!DupeKeys.usable()) return;
        if (!mc.player.containerMenu.getCarried().isEmpty()) {
            warning("Your cursor has to be empty.");
            return;
        }

        bundleSlot = -1;
        for (Slot slot : mc.player.containerMenu.slots) {
            BundleContents contents = slot.getItem().get(DataComponents.BUNDLE_CONTENTS);
            if (contents != null && contents.size() > 0) {
                bundleSlot = slot.index;
                break;
            }
        }

        if (bundleSlot == -1) {
            warning("No filled bundle found.");
            return;
        }

        containerId = mc.player.containerMenu.containerId;
        ticks = duration.get();
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (ticks <= 0 || mc.player == null) return;

        if (mc.player.containerMenu.containerId != containerId) {
            ticks = 0;
            return;
        }

        ticks--;
        for (int i = 0; i < perTick.get(); i++) {
            // Right click takes the last item out, left click puts it back
            mc.gameMode.handleContainerInput(containerId, bundleSlot, 1, ContainerInput.PICKUP, mc.player);
            mc.gameMode.handleContainerInput(containerId, bundleSlot, 0, ContainerInput.PICKUP, mc.player);
        }
    }
}
