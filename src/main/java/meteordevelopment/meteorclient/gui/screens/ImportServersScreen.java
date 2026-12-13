/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.gui.screens;

import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.WindowScreen;
import meteordevelopment.meteorclient.gui.widgets.WLabel;
import meteordevelopment.meteorclient.gui.widgets.input.WTextBox;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.multiplayer.resolver.ServerAddress;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class ImportServersScreen extends WindowScreen {
    public ImportServersScreen(GuiTheme theme) {
        super(theme, "Import Servers");
    }

    @Override
    public void initWidgets() {
        add(theme.label("Paste server addresses separated by spaces."));

        WTextBox addresses = add(theme.textBox("")).minWidth(400).expandX().widget();
        addresses.setFocused(true);

        WLabel result = theme.label("");

        WButton importButton = add(theme.button("Import")).expandX().widget();
        importButton.action = () -> {
            result.set(importServers(addresses.get()));
            addresses.set("");
        };
        enterAction = importButton.action;

        add(result);
    }

    /** Adds each address as a server named after itself and returns a summary. */
    private String importServers(String input) {
        ServerList servers = new ServerList(mc);
        servers.load();

        Set<String> known = new HashSet<>();
        for (int i = 0; i < servers.size(); i++) known.add(servers.get(i).ip.toLowerCase(Locale.ROOT));

        int added = 0, duplicate = 0, invalid = 0;

        for (String address : input.trim().split("[\\s,]+")) {
            if (address.isEmpty()) continue;

            if (!ServerAddress.isValidAddress(address)) invalid++;
            else if (!known.add(address.toLowerCase(Locale.ROOT))) duplicate++;
            else {
                servers.add(new ServerData(address, address, ServerData.Type.OTHER), false);
                added++;
            }
        }

        if (added > 0) {
            servers.save();

            // The previous multiplayer screen still holds the old list, so go back to a fresh one
            parent = new JoinMultiplayerScreen(new TitleScreen());
        }

        return "Added " + added + ", skipped " + duplicate + " already saved and " + invalid + " invalid.";
    }
}
