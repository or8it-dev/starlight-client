/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.misc;

import com.google.common.reflect.TypeToken;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.game.OpenScreenEvent;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.gui.widgets.containers.WTable;
import meteordevelopment.meteorclient.gui.widgets.containers.WVerticalList;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import meteordevelopment.meteorclient.utils.starlight.Notifications;
import meteordevelopment.meteorclient.utils.starlight.Privacy;
import meteordevelopment.meteorclient.utils.starlight.Travel;
import meteordevelopment.orbit.EventHandler;
import meteordevelopment.orbit.EventPriority;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.core.BlockPos;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class DeathLog extends Module {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());
    private static final int MAX_ENTRIES = 100;

    private long lastDeath;

    public DeathLog() {
        super(Categories.Misc, "death-log", "Saves the coordinates of your deaths.");
    }

    // Highest priority so this runs before Auto Respawn cancels the death screen
    @EventHandler(priority = EventPriority.HIGHEST)
    private void onOpenScreen(OpenScreenEvent event) {
        if (!(event.screen instanceof DeathScreen) || mc.player == null) return;
        if (System.currentTimeMillis() - lastDeath < 3000) return;
        lastDeath = System.currentTimeMillis();

        BlockPos pos = mc.player.blockPosition();
        List<Death> deaths = load();
        deaths.addFirst(new Death(pos.getX(), pos.getY(), pos.getZ(), PlayerUtils.getDimension().name(), lastDeath));
        while (deaths.size() > MAX_ENTRIES) deaths.removeLast();
        save(deaths);

        Notifications.info("Died at", Privacy.blockX(pos.getX()) + ", " + pos.getY() + ", " + Privacy.blockZ(pos.getZ()));
    }

    @Override
    public WWidget getWidget(GuiTheme theme) {
        WVerticalList list = theme.verticalList();
        if (!Utils.canUpdate()) {
            list.add(theme.label("Join a world to see its deaths."));
            return list;
        }

        WTable table = list.add(theme.table()).expandX().widget();
        fillTable(theme, table);

        WButton clear = list.add(theme.button("Clear")).expandX().widget();
        clear.action = () -> {
            save(new ArrayList<>());
            table.clear();
        };

        return list;
    }

    private void fillTable(GuiTheme theme, WTable table) {
        for (Death death : load()) {
            table.add(theme.label(DATE.format(Instant.ofEpochMilli(death.time))));
            table.add(theme.label(death.dimension));
            table.add(theme.label(Privacy.blockX(death.x) + ", " + death.y + ", " + Privacy.blockZ(death.z)));

            WButton go = table.add(theme.button("Goto")).widget();
            go.action = () -> {
                if (!Travel.available()) error("Goto needs Baritone.");
                else if (!PlayerUtils.getDimension().name().equals(death.dimension)) error("Go to the %s first.", death.dimension);
                else Travel.to(death.x, death.z, false);
            };

            table.row();
        }
    }

    private Path file() {
        return MeteorClient.FOLDER.toPath().resolve("deaths").resolve(Utils.getFileWorldName() + ".json");
    }

    private List<Death> load() {
        Path file = file();
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file)) {
                List<Death> deaths = GSON.fromJson(reader, new TypeToken<List<Death>>() {}.getType());
                if (deaths != null) return deaths;
            } catch (Exception e) {
                MeteorClient.LOG.error("Could not read the death log", e);
            }
        }
        return new ArrayList<>();
    }

    private void save(List<Death> deaths) {
        try {
            Path file = file();
            Files.createDirectories(file.getParent());
            try (Writer writer = Files.newBufferedWriter(file)) {
                GSON.toJson(deaths, writer);
            }
        } catch (IOException e) {
            MeteorClient.LOG.error("Could not save the death log", e);
        }
    }

    private record Death(int x, int y, int z, String dimension, long time) {
    }
}
