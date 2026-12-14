/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.misc;

import meteordevelopment.meteorclient.events.game.GameJoinedEvent;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.sounds.SoundEvents;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class RubberbandAlert extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Boolean> sound = sgGeneral.add(new BoolSetting.Builder()
        .name("sound")
        .description("Plays a sound with the warning.")
        .defaultValue(false)
        .build()
    );

    private int count, grace;

    public RubberbandAlert() {
        super(Categories.Misc, "rubberband-alert", "Tells you when the server drags you back, which usually means an anticheat flagged you.");
    }

    @Override
    public void onActivate() {
        count = 0;
        grace = 100;
    }

    @EventHandler
    private void onJoin(GameJoinedEvent event) {
        count = 0;
        grace = 100;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (grace > 0) grace--;
    }

    @EventHandler
    private void onReceive(PacketEvent.Receive event) {
        if (grace > 0 || !(event.packet instanceof ClientboundPlayerPositionPacket)) return;

        // Packets arrive on the network thread
        mc.execute(() -> {
            if (mc.player == null) return;

            warning("Server moved you back (%d this session).", ++count);
            if (sound.get()) mc.player.playSound(SoundEvents.NOTE_BLOCK_HARP.value(), 2f, 0.8f);
        });
    }

    @Override
    public String getInfoString() {
        return Integer.toString(count);
    }
}
