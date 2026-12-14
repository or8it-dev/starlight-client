/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.dupes;

import meteordevelopment.meteorclient.events.game.GameLeftEvent;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.world.inventory.AbstractContainerMenu;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class GuiTools extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Keybind> closeKey = sgGeneral.add(new KeybindSetting.Builder()
        .name("close-locally")
        .description("Closes the open screen without telling the server.")
        .defaultValue(Keybind.none())
        .action(this::closeLocally)
        .build()
    );

    private final Setting<Keybind> restoreKey = sgGeneral.add(new KeybindSetting.Builder()
        .name("restore")
        .description("Reopens the screen you closed locally.")
        .defaultValue(Keybind.none())
        .action(this::restore)
        .build()
    );

    private final Setting<Keybind> serverCloseKey = sgGeneral.add(new KeybindSetting.Builder()
        .name("close-on-server")
        .description("Tells the server you closed it, but keeps the screen open.")
        .defaultValue(Keybind.none())
        .action(this::closeOnServer)
        .build()
    );

    private final Setting<Boolean> keepOpen = sgGeneral.add(new BoolSetting.Builder()
        .name("never-send-close")
        .description("Never tells the server when you close a container.")
        .defaultValue(false)
        .build()
    );

    private Screen savedScreen;
    private AbstractContainerMenu savedMenu;
    private boolean sending;

    public GuiTools() {
        super(Categories.Dupes, "gui-tools", "Desyncs container screens: close them on only your side or only the server side.");
    }

    @Override
    public void onDeactivate() {
        savedScreen = null;
        savedMenu = null;
    }

    private void closeLocally() {
        if (!DupeKeys.usable() || mc.gui.screen() == null) return;

        savedScreen = mc.gui.screen();
        savedMenu = mc.player.containerMenu;
        mc.gui.setScreen(null);
        info("Screen closed on your side only.");
    }

    private void restore() {
        if (!DupeKeys.usable() || savedScreen == null) return;

        if (mc.player.containerMenu != savedMenu) {
            warning("The server already closed that container.");
            savedScreen = null;
            return;
        }

        mc.gui.setScreen(savedScreen);
    }

    private void closeOnServer() {
        if (!DupeKeys.usable()) return;

        sending = true;
        mc.player.connection.send(new ServerboundContainerClosePacket(mc.player.containerMenu.containerId));
        sending = false;
        info("Told the server the container is closed.");
    }

    @EventHandler
    private void onSendPacket(PacketEvent.Send event) {
        if (!sending && keepOpen.get() && event.packet instanceof ServerboundContainerClosePacket) event.cancel();
    }

    @EventHandler
    private void onGameLeft(GameLeftEvent event) {
        savedScreen = null;
        savedMenu = null;
    }
}
