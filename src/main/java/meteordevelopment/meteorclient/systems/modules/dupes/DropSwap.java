/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.dupes;

import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class DropSwap extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Keybind> raceKey = sgGeneral.add(new KeybindSetting.Builder()
        .name("race")
        .description("Sends drop and swap-hands together.")
        .defaultValue(Keybind.none())
        .action(this::race)
        .build()
    );

    private final Setting<Order> order = sgGeneral.add(new EnumSetting.Builder<Order>()
        .name("order")
        .description("Which packet goes first.")
        .defaultValue(Order.SwapThenDrop)
        .build()
    );

    private final Setting<Integer> repeat = sgGeneral.add(new IntSetting.Builder()
        .name("repeat")
        .description("How many pairs to send.")
        .defaultValue(1)
        .range(1, 20)
        .sliderRange(1, 20)
        .build()
    );

    public DropSwap() {
        super(Categories.Dupes, "drop-swap", "Races dropping an item against swapping hands in one tick.");
    }

    private void race() {
        if (!DupeKeys.usable()) return;
        DupeKeys.snapshot();

        for (int i = 0; i < repeat.get(); i++) {
            if (order.get() == Order.SwapThenDrop) {
                send(ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND);
                send(ServerboundPlayerActionPacket.Action.DROP_ALL_ITEMS);
            }
            else {
                send(ServerboundPlayerActionPacket.Action.DROP_ALL_ITEMS);
                send(ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND);
            }
        }
    }

    private void send(ServerboundPlayerActionPacket.Action action) {
        mc.player.connection.send(new ServerboundPlayerActionPacket(action, BlockPos.ZERO, Direction.DOWN));
    }

    public enum Order {
        SwapThenDrop,
        DropThenSwap
    }
}
