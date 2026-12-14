/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.dupes;

import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.AbstractContainerMenu;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.gui.WidgetScreen;
import net.minecraft.client.gui.screens.ChatScreen;

import static meteordevelopment.meteorclient.MeteorClient.mc;

final class DupeKeys {
    private DupeKeys() {
    }

    /** Dupe keybinds work inside container screens, but not while typing in chat or using the client GUI. */
    static boolean usable() {
        return mc.player != null && mc.level != null && mc.gameMode != null
            && !(mc.gui.screen() instanceof ChatScreen) && !(mc.gui.screen() instanceof WidgetScreen);
    }

    /** Takes a Dupe Detector snapshot before a test, if that module is on. */
    static void snapshot() {
        DupeDetector detector = Modules.get().get(DupeDetector.class);
        if (detector.isActive()) detector.snapshot();
    }

    /** Throws everything you are carrying on the ground, all in this tick. */
    static void dropInventory() {
        AbstractContainerMenu menu = mc.player.containerMenu;

        if (!menu.getCarried().isEmpty()) mc.gameMode.handleContainerInput(menu.containerId, -999, 0, ContainerInput.PICKUP, mc.player);

        // Your own screen has armor and offhand too, containers only show the last 36 slots
        boolean own = menu == mc.player.inventoryMenu;
        int first = own ? 5 : menu.slots.size() - 36;

        for (int i = first; i < menu.slots.size(); i++) {
            if (!menu.slots.get(i).getItem().isEmpty()) {
                mc.gameMode.handleContainerInput(menu.containerId, i, 1, ContainerInput.THROW, mc.player);
            }
        }
    }
}
