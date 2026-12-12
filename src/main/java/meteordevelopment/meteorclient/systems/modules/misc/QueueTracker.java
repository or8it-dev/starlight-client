/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.misc;

import meteordevelopment.meteorclient.events.game.GameJoinedEvent;
import meteordevelopment.meteorclient.events.game.ReceiveMessageEvent;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.starlight.Notifications;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.sounds.SoundEvents;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class QueueTracker extends Module {
    private static final Pattern POSITION = Pattern.compile("position in queue:?\\s*(\\d+)", Pattern.CASE_INSENSITIVE);
    // Forget the queue if no update arrives for this long
    private static final long STALE_MS = 5 * 60 * 1000;

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Integer> alertAt = sgGeneral.add(new IntSetting.Builder()
        .name("alert-at")
        .description("Alert when your queue position reaches this.")
        .defaultValue(10)
        .min(1)
        .sliderRange(1, 100)
        .build()
    );

    private int position = -1;
    private int startPosition;
    private long startTime, lastUpdate;
    private boolean alerted;

    public QueueTracker() {
        super(Categories.Misc, "queue-tracker", "Shows your server queue position and estimated wait.");
    }

    @Override
    public void onActivate() {
        reset();
    }

    public boolean inQueue() {
        return isActive() && position >= 0 && System.currentTimeMillis() - lastUpdate < STALE_MS;
    }

    public int getPosition() {
        return position;
    }

    public String getEta() {
        int moved = startPosition - position;
        long elapsed = lastUpdate - startTime;
        if (moved <= 0 || elapsed <= 0) return "calculating";

        long minutes = Math.round(position * (elapsed / (double) moved) / 60000);
        if (minutes < 1) return "<1m";
        return minutes < 60 ? minutes + "m" : (minutes / 60) + "h " + (minutes % 60) + "m";
    }

    @Override
    public String getInfoString() {
        return inQueue() ? position + " (" + getEta() + ")" : null;
    }

    @EventHandler
    private void onMessage(ReceiveMessageEvent event) {
        parse(event.getMessage().getString());
    }

    @EventHandler
    private void onPacket(PacketEvent.Receive event) {
        String text = null;
        if (event.packet instanceof ClientboundSetSubtitleTextPacket packet) text = packet.text().getString();
        else if (event.packet instanceof ClientboundSetTitleTextPacket packet) text = packet.text().getString();

        if (text != null) {
            // Packets arrive on the network thread
            String message = text;
            mc.execute(() -> parse(message));
        }
    }

    @EventHandler
    private void onGameJoined(GameJoinedEvent event) {
        reset();
    }

    private void parse(String message) {
        Matcher matcher = POSITION.matcher(message);
        if (!matcher.find() || matcher.group(1).length() > 7) return;

        int newPosition = Integer.parseInt(matcher.group(1));
        long now = System.currentTimeMillis();

        if (position < 0 || newPosition > position || now - lastUpdate > STALE_MS) {
            startPosition = newPosition;
            startTime = now;
            alerted = false;
        }

        position = newPosition;
        lastUpdate = now;

        if (!alerted && position <= alertAt.get()) {
            alerted = true;
            Notifications.info("Queue position", String.valueOf(position));
            if (mc.player != null) mc.player.playSound(SoundEvents.NOTE_BLOCK_HARP.value(), 2f, 1.5f);
        }
    }

    private void reset() {
        position = -1;
        startPosition = 0;
        startTime = 0;
        lastUpdate = 0;
        alerted = false;
    }
}
