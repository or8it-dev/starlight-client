/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.dupes;

import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class ClickMultiplier extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Integer> times = sgGeneral.add(new IntSetting.Builder()
        .name("times")
        .description("How many copies of each click the server receives.")
        .defaultValue(2)
        .range(2, 20)
        .sliderRange(2, 20)
        .build()
    );

    public ClickMultiplier() {
        super(Categories.Dupes, "click-multiplier", "Sends every inventory click several times.");
    }

    @EventHandler
    private void onSendPacket(PacketEvent.Send event) {
        if (!(event.packet instanceof ServerboundContainerClickPacket)) return;

        // Silent sends do not post this event again
        for (int i = 1; i < times.get(); i++) event.sendSilently(event.packet);
    }

    @Override
    public String getInfoString() {
        return "x" + times.get();
    }
}
