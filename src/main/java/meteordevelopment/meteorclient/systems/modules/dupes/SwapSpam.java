/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.dupes;

import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class SwapSpam extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Keybind> spamKey = sgGeneral.add(new KeybindSetting.Builder()
        .name("spam")
        .description("With a container open: swaps the first item back and forth.")
        .defaultValue(Keybind.none())
        .action(this::spam)
        .build()
    );

    private final Setting<Integer> hotbar = sgGeneral.add(new IntSetting.Builder()
        .name("hotbar-slot")
        .description("Which hotbar slot to swap with.")
        .defaultValue(1)
        .range(1, 9)
        .sliderRange(1, 9)
        .build()
    );

    private final Setting<Integer> times = sgGeneral.add(new IntSetting.Builder()
        .name("times")
        .description("How many swaps to send.")
        .defaultValue(10)
        .range(1, 100)
        .sliderRange(1, 100)
        .build()
    );

    public SwapSpam() {
        super(Categories.Dupes, "swap-spam", "Swaps a container item with a hotbar slot many times in one tick.");
    }

    private void spam() {
        if (!DupeKeys.usable()) return;

        AbstractContainerMenu menu = mc.player.containerMenu;
        if (menu == mc.player.inventoryMenu) {
            warning("Open a container first.");
            return;
        }

        for (int i = 0; i < menu.slots.size() - 36; i++) {
            if (menu.slots.get(i).getItem().isEmpty()) continue;

            DupeKeys.snapshot();
            for (int n = 0; n < times.get(); n++) {
                mc.gameMode.handleContainerInput(menu.containerId, i, hotbar.get() - 1, ContainerInput.SWAP, mc.player);
            }
            return;
        }

        warning("That container is empty.");
    }
}
