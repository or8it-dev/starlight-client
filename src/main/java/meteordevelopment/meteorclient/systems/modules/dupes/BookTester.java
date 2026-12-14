/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.dupes;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ClientboundDisconnectPacket;
import net.minecraft.network.protocol.game.ServerboundEditBookPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.item.Items;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class BookTester extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Keybind> writeKey = sgGeneral.add(new KeybindSetting.Builder()
        .name("write")
        .description("Writes the held book and quill, then does the follow-up in the same tick.")
        .defaultValue(Keybind.none())
        .action(this::write)
        .build()
    );

    private final Setting<FollowUp> followUp = sgGeneral.add(new EnumSetting.Builder<FollowUp>()
        .name("follow-up")
        .description("What happens right after the edit is sent.")
        .defaultValue(FollowUp.Drop)
        .build()
    );

    private final Setting<Integer> pages = sgGeneral.add(new IntSetting.Builder()
        .name("pages")
        .description("Pages to write (vanilla limit is 100).")
        .defaultValue(100)
        .range(1, 100)
        .sliderRange(1, 100)
        .build()
    );

    private final Setting<Integer> characters = sgGeneral.add(new IntSetting.Builder()
        .name("characters")
        .description("Characters per page (vanilla limit is 1024).")
        .defaultValue(256)
        .range(1, 1024)
        .sliderRange(1, 1024)
        .build()
    );

    private final Setting<Boolean> newlines = sgGeneral.add(new BoolSetting.Builder()
        .name("odd-text")
        .description("Mixes in line breaks and formatting symbols.")
        .defaultValue(false)
        .build()
    );

    private final Random random = new Random();

    public BookTester() {
        super(Categories.Dupes, "book-tester", "Writes a large or odd book, then drops, switches slot or leaves in the same tick.");
    }

    private void write() {
        if (!DupeKeys.usable()) return;
        if (!mc.player.getMainHandItem().is(Items.WRITABLE_BOOK)) {
            warning("Hold a book and quill.");
            return;
        }

        DupeKeys.snapshot();
        int slot = mc.player.getInventory().getSelectedSlot();
        String alphabet = newlines.get() ? "abcdefghij \n\u00a7klmnor" : "abcdefghijklmnopqrstuvwxyz ";

        List<String> content = new ArrayList<>(pages.get());
        for (int page = 0; page < pages.get(); page++) {
            StringBuilder text = new StringBuilder(characters.get());
            for (int i = 0; i < characters.get(); i++) text.append(alphabet.charAt(random.nextInt(alphabet.length())));
            content.add(text.toString());
        }

        mc.player.connection.send(new ServerboundEditBookPacket(slot, content, Optional.empty()));

        switch (followUp.get()) {
            case Nothing -> {
            }
            case Drop -> mc.player.connection.send(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.DROP_ALL_ITEMS, BlockPos.ZERO, Direction.DOWN));
            case SwitchSlot -> {
                int next = (slot + 1) % 9;
                InvUtils.swap(next, false);
                mc.player.connection.send(new ServerboundSetCarriedItemPacket(next));
            }
            case Disconnect -> leave();
            case DropInventory -> DupeKeys.dropInventory();
            case DropInventoryThenLeave -> {
                DupeKeys.dropInventory();
                leave();
            }
        }
    }

    private void leave() {
        mc.player.connection.handleDisconnect(new ClientboundDisconnectPacket(Component.literal("[Book Tester]")));
    }

    public enum FollowUp {
        Nothing,
        Drop,
        SwitchSlot,
        Disconnect,
        DropInventory,
        DropInventoryThenLeave
    }
}
