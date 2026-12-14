/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.dupes;

import meteordevelopment.meteorclient.events.entity.EntityRemovedEvent;
import meteordevelopment.meteorclient.events.game.GameLeftEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ClientboundDisconnectPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.equine.AbstractChestedHorse;
import net.minecraft.world.phys.EntityHitResult;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class MountDupe extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Keybind> targetKey = sgGeneral.add(new KeybindSetting.Builder()
        .name("target")
        .description("Tracks the donkey, mule or llama you are looking at or riding.")
        .defaultValue(Keybind.none())
        .action(this::pickTarget)
        .build()
    );

    private final Setting<Integer> chunks = sgGeneral.add(new IntSetting.Builder()
        .name("chunk-distance")
        .description("Fires when the animal is this many chunks away from you.")
        .defaultValue(8)
        .range(1, 32)
        .sliderRange(1, 32)
        .build()
    );

    private final Setting<Boolean> onUnload = sgGeneral.add(new BoolSetting.Builder()
        .name("on-unload")
        .description("Also fires when the animal unloads.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Action> action = sgGeneral.add(new EnumSetting.Builder<Action>()
        .name("action")
        .description("What to do when it fires. You always get a popup.")
        .defaultValue(Action.Notify)
        .build()
    );

    private Entity target;
    private boolean fired;

    public MountDupe() {
        super(Categories.Dupes, "mount-dupe-helper", "Times donkey or llama chunk unloading.");
    }

    @Override
    public void onActivate() {
        target = null;
        if (DupeKeys.usable()) pickTarget();
    }

    private void pickTarget() {
        if (!DupeKeys.usable()) return;

        Entity entity = mc.player.getVehicle();
        if (!(entity instanceof AbstractChestedHorse) && mc.hitResult instanceof EntityHitResult hit) entity = hit.getEntity();

        if (entity instanceof AbstractChestedHorse) {
            target = entity;
            fired = false;
            info("Tracking %s.", entity.getName().getString());
        }
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (target == null || mc.player == null) return;

        int distance = chunkDistance();
        if (distance >= chunks.get()) {
            if (!fired) fire("Target is " + distance + " chunks away.");
        }
        else fired = false;
    }

    @EventHandler
    private void onEntityRemoved(EntityRemovedEvent event) {
        if (event.entity != target || mc.player == null) return;

        int distance = chunkDistance();
        target = null;
        if (onUnload.get()) fire("Target unloaded at " + distance + " chunks.");
    }

    private int chunkDistance() {
        int x = Math.abs((target.blockPosition().getX() >> 4) - (mc.player.blockPosition().getX() >> 4));
        int z = Math.abs((target.blockPosition().getZ() >> 4) - (mc.player.blockPosition().getZ() >> 4));
        return Math.max(x, z);
    }

    private void fire(String message) {
        fired = true;
        warning(message);

        switch (action.get()) {
            case Notify -> {
            }
            case Disconnect -> mc.player.connection.handleDisconnect(new ClientboundDisconnectPacket(Component.literal("[Mount Dupe] " + message)));
            case ReleasePackets -> {
                PacketDelay packetDelay = Modules.get().get(PacketDelay.class);
                if (packetDelay.isActive()) packetDelay.release();
            }
            case PlayMacro -> {
                ClickMacro macro = Modules.get().get(ClickMacro.class);
                if (macro.isActive()) macro.play();
            }
        }
    }

    @EventHandler
    private void onGameLeft(GameLeftEvent event) {
        target = null;
    }

    @Override
    public String getInfoString() {
        return target == null || mc.player == null ? null : chunkDistance() + "c";
    }

    public enum Action {
        Notify,
        Disconnect,
        ReleasePackets,
        PlayMacro
    }
}
