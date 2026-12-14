/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.misc;

import com.google.common.reflect.TypeToken;
import com.google.gson.Gson;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.game.GameJoinedEvent;
import meteordevelopment.meteorclient.events.game.ReceiveMessageEvent;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.network.protocol.game.ServerboundChatCommandPacket;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class AutoLogin extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<String> fallback = sgGeneral.add(new StringSetting.Builder()
        .name("password")
        .description("Used on servers it has not learned yet. Leave empty to only use learned ones.")
        .defaultValue("")
        .build()
    );

    private final Setting<Integer> delay = sgGeneral.add(new IntSetting.Builder()
        .name("delay")
        .description("Ticks to wait before answering the prompt.")
        .defaultValue(20)
        .range(0, 100)
        .sliderRange(0, 100)
        .build()
    );

    private final Setting<Boolean> learn = sgGeneral.add(new BoolSetting.Builder()
        .name("learn")
        .description("Saves the password you type, per server, in a plain text file in your Starlight folder.")
        .defaultValue(true)
        .build()
    );

    private static final Gson GSON = new Gson();
    private int window, tries;
    private int timer = -1;
    private boolean sending;

    public AutoLogin() {
        super(Categories.Misc, "auto-login", "Logs you in on servers that ask for /login. It learns the password the first time you type it.");
    }

    @Override
    public void onActivate() {
        timer = -1;
    }

    @EventHandler
    private void onSend(PacketEvent.Send event) {
        if (!learn.get() || sending || !(event.packet instanceof ServerboundChatCommandPacket packet)) return;

        String[] parts = packet.command().split(" ");
        if (parts.length < 2) return;
        if (!parts[0].equalsIgnoreCase("login") && !parts[0].equalsIgnoreCase("l") && !parts[0].equalsIgnoreCase("register")) return;

        Map<String, String> saved = load();
        if (!parts[1].equals(saved.put(Utils.getFileWorldName(), parts[1]))) save(saved);
    }

    @EventHandler
    private void onJoin(GameJoinedEvent event) {
        // Prompts are only answered for the first minute, so chat later on cannot trigger it
        window = 1200;
        timer = -1;
        tries = 0;
    }

    @EventHandler
    private void onMessage(ReceiveMessageEvent event) {
        if (window <= 0 || timer >= 0 || tries >= 1) return;

        String text = event.getMessage().getString().toLowerCase(Locale.ROOT);
        if (text.startsWith("<")) return;

        if (text.contains("/login")) timer = delay.get();
        else if (text.contains("/register") && password() == null) warning("This server wants you to register. Do it once by hand and it will be remembered.");
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (window > 0) window--;
        if (timer < 0 || mc.player == null) return;
        if (timer-- > 0) return;

        String password = password();
        if (password == null) {
            warning("No password saved for this server.");
            return;
        }

        tries++;
        sending = true;
        ChatUtils.sendPlayerMsg("/login " + password, false);
        sending = false;
        info("Logged in.");
    }

    private String password() {
        String saved = load().get(Utils.getFileWorldName());
        if (saved != null) return saved;
        return fallback.get().isBlank() ? null : fallback.get();
    }

    private Path file() {
        return MeteorClient.FOLDER.toPath().resolve("auto-login.json");
    }

    private Map<String, String> load() {
        try {
            if (Files.exists(file())) {
                Map<String, String> data = GSON.fromJson(Files.readString(file()), new TypeToken<Map<String, String>>() {
                }.getType());
                if (data != null) return data;
            }
        } catch (IOException | RuntimeException e) {
            MeteorClient.LOG.error("Failed to read auto login data", e);
        }

        return new HashMap<>();
    }

    private void save(Map<String, String> data) {
        try {
            Files.writeString(file(), GSON.toJson(data));
            info("Password remembered for this server.");
        } catch (IOException e) {
            MeteorClient.LOG.error("Failed to save auto login data", e);
        }
    }
}
