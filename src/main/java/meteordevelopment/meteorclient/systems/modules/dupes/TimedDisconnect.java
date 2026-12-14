/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.dupes;

import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ClientboundDisconnectPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class TimedDisconnect extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Trigger> trigger = sgGeneral.add(new EnumSetting.Builder<Trigger>()
        .name("trigger")
        .description("What starts the countdown. The keybind always works.")
        .defaultValue(Trigger.Keybind)
        .build()
    );

    private final Setting<Keybind> startKey = sgGeneral.add(new KeybindSetting.Builder()
        .name("start")
        .description("Starts the countdown now.")
        .defaultValue(Keybind.none())
        .action(this::start)
        .build()
    );

    private final Setting<Integer> delay = sgGeneral.add(new IntSetting.Builder()
        .name("delay")
        .description("Ticks to wait before leaving. 0 leaves right away.")
        .defaultValue(0)
        .range(0, 100)
        .sliderRange(0, 100)
        .build()
    );

    private final Setting<Boolean> dropFirst = sgGeneral.add(new BoolSetting.Builder()
        .name("drop-inventory")
        .description("Drops everything you carry right before leaving.")
        .defaultValue(false)
        .build()
    );

    private int timer = -1;
    private boolean leaving;

    public TimedDisconnect() {
        super(Categories.Dupes, "timed-disconnect", "Leaves the server a set number of ticks after an action.");
    }

    @Override
    public void onActivate() {
        timer = -1;
    }

    private void start() {
        if (!DupeKeys.usable()) return;

        if (delay.get() == 0) disconnect();
        else timer = delay.get();
    }

    @EventHandler
    private void onPacketSent(PacketEvent.Sent event) {
        if (timer >= 0 || leaving) return;

        boolean matches = switch (trigger.get()) {
            case Keybind -> false;
            case Click -> event.packet instanceof ServerboundContainerClickPacket;
            case Drop -> event.packet instanceof ServerboundPlayerActionPacket action
                && (action.getAction() == ServerboundPlayerActionPacket.Action.DROP_ITEM
                || action.getAction() == ServerboundPlayerActionPacket.Action.DROP_ALL_ITEMS);
            case CloseContainer -> event.packet instanceof ServerboundContainerClosePacket;
        };

        if (matches) start();
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (timer < 0) return;
        if (--timer <= 0) disconnect();
    }

    private void disconnect() {
        timer = -1;
        if (mc.player == null || leaving) return;

        // Dropping sends clicks, which must not start this again
        leaving = true;
        if (dropFirst.get()) DupeKeys.dropInventory();
        leaving = false;

        toggle();
        mc.player.connection.handleDisconnect(new ClientboundDisconnectPacket(Component.literal("[Timed Disconnect]")));
    }

    public enum Trigger {
        Keybind,
        Click,
        Drop,
        CloseContainer
    }
}
