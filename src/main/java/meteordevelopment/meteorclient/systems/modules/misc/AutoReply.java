/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.misc;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import meteordevelopment.meteorclient.events.game.ReceiveMessageEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.phys.Vec3;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class AutoReply extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<String> reply = sgGeneral.add(new StringSetting.Builder()
        .name("reply")
        .description("What to send back.")
        .defaultValue("I am away right now.")
        .build()
    );

    private final Setting<Integer> away = sgGeneral.add(new IntSetting.Builder()
        .name("away-after")
        .description("Seconds without moving or looking around before you count as away.")
        .defaultValue(60)
        .range(0, 600)
        .sliderRange(0, 600)
        .build()
    );

    private final Setting<Integer> cooldown = sgGeneral.add(new IntSetting.Builder()
        .name("cooldown")
        .description("Seconds before the same player gets another reply.")
        .defaultValue(120)
        .range(10, 900)
        .sliderRange(10, 900)
        .build()
    );

    private static final Pattern WHISPER = Pattern.compile("^([A-Za-z0-9_]{1,16}) whispers(?: to you)?:");
    private final Map<String, Long> replied = new HashMap<>();
    private Vec3 lastPosition;
    private float lastYaw;
    private int idle;

    public AutoReply() {
        super(Categories.Misc, "auto-reply", "Answers private messages for you while you are away.");
    }

    @Override
    public void onActivate() {
        idle = 0;
        replied.clear();
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null) return;

        Vec3 position = mc.player.position();
        float yaw = mc.player.getYRot();

        if (position.equals(lastPosition) && yaw == lastYaw) idle++;
        else idle = 0;

        lastPosition = position;
        lastYaw = yaw;
    }

    @EventHandler
    private void onMessage(ReceiveMessageEvent event) {
        if (mc.player == null || idle < away.get() * 20) return;

        Matcher matcher = WHISPER.matcher(event.getMessage().getString());
        if (!matcher.find()) return;

        String name = matcher.group(1);
        long now = System.currentTimeMillis();
        Long last = replied.get(name);
        if (last != null && now - last < cooldown.get() * 1000L) return;

        replied.put(name, now);
        ChatUtils.sendPlayerMsg("/msg " + name + " " + reply.get(), false);
    }
}
