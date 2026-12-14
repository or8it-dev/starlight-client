/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.dupes;

import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class CloseRace extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Keybind> raceKey = sgGeneral.add(new KeybindSetting.Builder()
        .name("race")
        .description("With a container open: takes and closes together.")
        .defaultValue(Keybind.none())
        .action(this::race)
        .build()
    );

    private final Setting<Order> order = sgGeneral.add(new EnumSetting.Builder<Order>()
        .name("order")
        .description("Which goes first.")
        .defaultValue(Order.TakeThenClose)
        .build()
    );

    public CloseRace() {
        super(Categories.Dupes, "close-race", "Takes everything from an open container and closes it in the same tick.");
    }

    private void race() {
        if (!DupeKeys.usable()) return;

        AbstractContainerMenu menu = mc.player.containerMenu;
        if (menu == mc.player.inventoryMenu) {
            warning("Open a container first.");
            return;
        }

        DupeKeys.snapshot();
        ServerboundContainerClosePacket close = new ServerboundContainerClosePacket(menu.containerId);

        if (order.get() == Order.CloseThenTake) mc.player.connection.send(close);

        // Everything except the last 36 slots belongs to the container
        for (int i = 0; i < menu.slots.size() - 36; i++) {
            if (!menu.slots.get(i).getItem().isEmpty()) {
                mc.gameMode.handleContainerInput(menu.containerId, i, 0, ContainerInput.QUICK_MOVE, mc.player);
            }
        }

        mc.player.closeContainer();
    }

    public enum Order {
        TakeThenClose,
        CloseThenTake
    }
}
