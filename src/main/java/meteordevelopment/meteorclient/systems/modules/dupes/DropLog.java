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
import meteordevelopment.orbit.EventHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ClientboundDisconnectPacket;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class DropLog extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Keybind> goKey = sgGeneral.add(new KeybindSetting.Builder()
        .name("go")
        .description("Drops everything, then disconnects.")
        .defaultValue(Keybind.none())
        .action(this::go)
        .build()
    );

    private final Setting<Integer> delay = sgGeneral.add(new IntSetting.Builder()
        .name("delay")
        .description("Ticks between dropping and leaving. 0 is the same tick.")
        .defaultValue(0)
        .range(0, 40)
        .sliderRange(0, 40)
        .build()
    );

    private int timer = -1;

    public DropLog() {
        super(Categories.Dupes, "drop-log", "Drops your whole inventory and leaves the server.");
    }

    @Override
    public void onActivate() {
        timer = -1;
    }

    private void go() {
        if (!DupeKeys.usable() || timer >= 0) return;

        DupeKeys.snapshot();
        DupeKeys.dropInventory();

        if (delay.get() == 0) leave();
        else timer = delay.get();
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (timer >= 0 && --timer <= 0) leave();
    }

    private void leave() {
        timer = -1;
        if (mc.player != null) mc.player.connection.handleDisconnect(new ClientboundDisconnectPacket(Component.literal("[Drop Log]")));
    }

    @EventHandler
    private void onGameLeft(GameLeftEvent event) {
        timer = -1;
    }
}
