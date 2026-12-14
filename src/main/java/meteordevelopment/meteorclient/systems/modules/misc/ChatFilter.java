/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.misc;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import meteordevelopment.meteorclient.events.game.ReceiveMessageEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.friends.Friends;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import meteordevelopment.orbit.EventPriority;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class ChatFilter extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<List<String>> words = sgGeneral.add(new StringListSetting.Builder()
        .name("words")
        .description("Hides messages containing any of these.")
        .defaultValue(List.of())
        .build()
    );

    private final Setting<List<String>> ignored = sgGeneral.add(new StringListSetting.Builder()
        .name("ignored-players")
        .description("Hides everything these players say.")
        .defaultValue(List.of())
        .build()
    );

    private final Setting<Boolean> links = sgGeneral.add(new BoolSetting.Builder()
        .name("links-and-ads")
        .description("Hides messages with links, invites or IP addresses.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> repeats = sgGeneral.add(new BoolSetting.Builder()
        .name("repeats")
        .description("Hides a message that was already shown recently.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Integer> memory = sgGeneral.add(new IntSetting.Builder()
        .name("repeat-seconds")
        .description("How long a message counts as recent.")
        .defaultValue(30)
        .range(5, 600)
        .sliderRange(5, 600)
        .build()
    );

    private final Setting<Boolean> joins = sgGeneral.add(new BoolSetting.Builder()
        .name("join-leave")
        .description("Hides join and leave messages.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Boolean> deaths = sgGeneral.add(new BoolSetting.Builder()
        .name("death-messages")
        .description("Hides common death messages.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Boolean> friends = sgGeneral.add(new BoolSetting.Builder()
        .name("never-hide-friends")
        .description("Messages from friends always show.")
        .defaultValue(true)
        .build()
    );

    private static final Pattern SENDER = Pattern.compile("^(?:<\\d{2}:\\d{2}(?::\\d{2})?> )?<([A-Za-z0-9_]{1,16})> ?");
    private static final Pattern LINK = Pattern.compile("https?://|www\\.|discord\\.gg|\\.gg/|\\b\\d{1,3}(\\.\\d{1,3}){3}\\b|\\b[a-z0-9-]+\\.(com|net|org|gg|xyz|io)\\b");
    private static final Pattern JOIN_LEAVE = Pattern.compile("^[A-Za-z0-9_]{1,16} (joined|left)( the game)?\\.?$");
    private static final Pattern DEATH = Pattern.compile("^[A-Za-z0-9_]{1,16} (was (slain|shot|blown up|killed|fireballed|pummeled)|fell |drowned|burned|blew up|hit the ground|tried to swim|died|starved|suffocated|withered)");
    private final Map<String, Long> recent = new HashMap<>();
    private int hidden;

    public ChatFilter() {
        super(Categories.Misc, "chat-filter", "Hides spam, ads, ignored players and words you do not want to see.");
    }

    @Override
    public void onDeactivate() {
        recent.clear();
        hidden = 0;
    }

    @EventHandler(priority = EventPriority.HIGH)
    private void onMessage(ReceiveMessageEvent event) {
        String text = event.getMessage().getString();
        Matcher matcher = SENDER.matcher(text);
        String sender = matcher.find() ? matcher.group(1) : null;
        String body = sender == null ? text : text.substring(matcher.end());

        if (sender != null) {
            if (mc.player != null && sender.equalsIgnoreCase(mc.player.getName().getString())) return;
            if (friends.get() && Friends.get().get(sender) != null) return;
        }

        if (hide(text, body, sender)) {
            hidden++;
            event.cancel();
        }
    }

    private boolean hide(String text, String body, String sender) {
        String lower = body.toLowerCase(Locale.ROOT);

        if (sender != null && ignored.get().stream().anyMatch(sender::equalsIgnoreCase)) return true;

        for (String word : words.get()) {
            if (!word.isBlank() && lower.contains(word.toLowerCase(Locale.ROOT))) return true;
        }

        if (links.get() && sender != null && LINK.matcher(lower).find()) return true;
        if (sender == null && joins.get() && JOIN_LEAVE.matcher(text).find()) return true;
        if (sender == null && deaths.get() && DEATH.matcher(text).find()) return true;

        if (repeats.get() && sender != null) {
            long now = System.currentTimeMillis();
            recent.values().removeIf(time -> now - time > memory.get() * 1000L);
            return recent.put(sender + ":" + lower.trim(), now) != null;
        }

        return false;
    }

    @Override
    public String getInfoString() {
        return Integer.toString(hidden);
    }
}
