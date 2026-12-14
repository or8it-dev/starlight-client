/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.dupes;

import meteordevelopment.meteorclient.events.world.TickEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import meteordevelopment.meteorclient.events.game.GameLeftEvent;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.orbit.EventHandler;
import meteordevelopment.orbit.EventPriority;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketType;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import org.jspecify.annotations.NonNull;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class PacketDelay extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Boolean> containerClicks = sgGeneral.add(new BoolSetting.Builder()
        .name("container-clicks")
        .description("Holds inventory and container clicks.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Set<PacketType<? extends @NonNull Packet<?>>>> packets = sgGeneral.add(new PacketListSetting.Builder()
        .name("other-packets")
        .description("Other client-to-server packets to hold. Holding keep-alive packets will time you out.")
        .serverbound()
        .build()
    );

    private final Setting<Keybind> releaseKey = sgGeneral.add(new KeybindSetting.Builder()
        .name("release")
        .description("Sends everything that is being held, in order.")
        .defaultValue(Keybind.none())
        .action(this::release)
        .build()
    );

    private final Setting<Keybind> dropKey = sgGeneral.add(new KeybindSetting.Builder()
        .name("discard")
        .description("Throws the held packets away.")
        .defaultValue(Keybind.none())
        .action(this::discard)
        .build()
    );

    private final Setting<Boolean> releaseOnDisable = sgGeneral.add(new BoolSetting.Builder()
        .name("release-on-disable")
        .description("Sends the held packets when you turn the module off.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Integer> autoRelease = sgGeneral.add(new IntSetting.Builder()
        .name("auto-release")
        .description("Releases by itself this many ticks after it starts holding. 0 turns this off.")
        .defaultValue(0)
        .range(0, 400)
        .sliderRange(0, 400)
        .build()
    );

    private int holding;
    private final List<Packet<?>> held = new ArrayList<>();
    private volatile boolean sending;

    public PacketDelay() {
        super(Categories.Dupes, "packet-delay", "Holds chosen packets and releases them on a key.");
        runInMainMenu = true;
    }

    @Override
    public void onDeactivate() {
        if (releaseOnDisable.get()) release();
        else discard();
    }

    @EventHandler(priority = EventPriority.HIGHEST + 1)
    private void onSendPacket(PacketEvent.Send event) {
        if (sending) return;

        boolean hold = (containerClicks.get() && event.packet instanceof ServerboundContainerClickPacket)
            || packets.get().contains(event.packet.type());

        if (hold) {
            event.cancel();
            synchronized (held) {
                held.add(event.packet);
            }
        }
    }

    public void release() {
        List<Packet<?>> copy;
        synchronized (held) {
            copy = new ArrayList<>(held);
            held.clear();
        }

        if (mc.player == null || copy.isEmpty()) return;

        sending = true;
        copy.forEach(mc.player.connection::send);
        sending = false;
        info("Released %d packets.", copy.size());
    }

    private void discard() {
        synchronized (held) {
            held.clear();
        }
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (held.isEmpty()) holding = 0;
        else if (autoRelease.get() > 0 && ++holding >= autoRelease.get()) {
            holding = 0;
            release();
        }
    }

    @EventHandler
    private void onGameLeft(GameLeftEvent event) {
        discard();
    }

    @Override
    public String getInfoString() {
        return Integer.toString(held.size());
    }
}
