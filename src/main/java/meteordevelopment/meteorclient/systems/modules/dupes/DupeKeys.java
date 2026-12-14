/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.dupes;

import meteordevelopment.meteorclient.gui.WidgetScreen;
import net.minecraft.client.gui.screens.ChatScreen;

import static meteordevelopment.meteorclient.MeteorClient.mc;

final class DupeKeys {
    private DupeKeys() {
    }

    /** Dupe keybinds work inside container screens, but not while typing in chat or using the client GUI. */
    static boolean usable() {
        return mc.player != null && mc.level != null && mc.gameMode != null
            && !(mc.gui.screen() instanceof ChatScreen) && !(mc.gui.screen() instanceof WidgetScreen);
    }
}
