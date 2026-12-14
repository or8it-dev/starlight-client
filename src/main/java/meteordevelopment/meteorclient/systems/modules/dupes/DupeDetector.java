/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.dupes;

import com.google.common.reflect.TypeToken;
import com.google.gson.Gson;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.game.GameJoinedEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class DupeDetector extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Keybind> snapshotKey = sgGeneral.add(new KeybindSetting.Builder()
        .name("snapshot")
        .description("Saves how many of each item you have. Do this before a test.")
        .defaultValue(Keybind.none())
        .action(this::snapshot)
        .build()
    );

    private final Setting<Keybind> compareKey = sgGeneral.add(new KeybindSetting.Builder()
        .name("compare")
        .description("Compares what you have now with the snapshot.")
        .defaultValue(Keybind.none())
        .action(this::compare)
        .build()
    );

    private final Setting<Boolean> openContainer = sgGeneral.add(new BoolSetting.Builder()
        .name("open-container")
        .description("Also counts the container you have open.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> compareOnJoin = sgGeneral.add(new BoolSetting.Builder()
        .name("compare-on-join")
        .description("Compares automatically after you reconnect.")
        .defaultValue(true)
        .build()
    );

    private static final Gson GSON = new Gson();
    private int joinTimer = -1;

    public DupeDetector() {
        super(Categories.Dupes, "dupe-detector", "Counts your items before and after a test and tells you if anything duplicated.");
    }

    @Override
    public void onActivate() {
        joinTimer = -1;
    }

    private void snapshot() {
        if (!DupeKeys.usable()) return;

        Map<String, Map<String, Integer>> all = load();
        all.put(Utils.getFileWorldName(), count());

        if (save(all)) info("Snapshot saved.");
    }

    private void compare() {
        if (!DupeKeys.usable()) return;

        Map<String, Integer> before = load().get(Utils.getFileWorldName());
        if (before == null) {
            warning("No snapshot for this server yet.");
            return;
        }

        Map<String, Integer> now = count();
        TreeSet<String> items = new TreeSet<>(before.keySet());
        items.addAll(now.keySet());

        List<String> gained = new ArrayList<>();
        List<String> lost = new ArrayList<>();

        for (String item : items) {
            int difference = now.getOrDefault(item, 0) - before.getOrDefault(item, 0);
            String name = item.replace("minecraft:", "");

            if (difference > 0) gained.add("+" + difference + " " + name);
            else if (difference < 0) lost.add(difference + " " + name);
        }

        if (!gained.isEmpty()) warning("Gained items: %s", String.join(", ", gained));
        if (!lost.isEmpty()) info("Lost items: %s", String.join(", ", lost));
        if (gained.isEmpty()) info("Nothing was duplicated.");
    }

    private Map<String, Integer> count() {
        Map<String, Integer> counts = new HashMap<>();

        for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) add(counts, mc.player.getInventory().getItem(i));
        add(counts, mc.player.containerMenu.getCarried());

        if (openContainer.get() && mc.player.containerMenu != mc.player.inventoryMenu) {
            for (Slot slot : mc.player.containerMenu.slots) {
                if (slot.container != mc.player.getInventory()) add(counts, slot.getItem());
            }
        }

        return counts;
    }

    private void add(Map<String, Integer> counts, ItemStack stack) {
        if (stack.isEmpty()) return;

        counts.merge(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), stack.getCount(), Integer::sum);

        // Count what is inside shulker boxes and bundles too
        ItemContainerContents container = stack.get(DataComponents.CONTAINER);
        if (container != null) container.itemCopies().toList().forEach(inner -> add(counts, inner));

        BundleContents bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
        if (bundle != null) {
            for (var template : bundle.items()) add(counts, template.create());
        }
    }

    private Path file() {
        return MeteorClient.FOLDER.toPath().resolve("dupe-detector.json");
    }

    private Map<String, Map<String, Integer>> load() {
        try {
            if (Files.exists(file())) {
                Map<String, Map<String, Integer>> data = GSON.fromJson(Files.readString(file()), new TypeToken<Map<String, Map<String, Integer>>>() {
                }.getType());
                if (data != null) return data;
            }
        } catch (IOException | RuntimeException e) {
            MeteorClient.LOG.error("Failed to read dupe detector data", e);
        }

        return new HashMap<>();
    }

    private boolean save(Map<String, Map<String, Integer>> data) {
        try {
            Files.writeString(file(), GSON.toJson(data));
            return true;
        } catch (IOException e) {
            MeteorClient.LOG.error("Failed to save dupe detector data", e);
            warning("Could not save the snapshot.");
            return false;
        }
    }

    @EventHandler
    private void onGameJoined(GameJoinedEvent event) {
        // Wait for the server to send the inventory
        joinTimer = compareOnJoin.get() ? 100 : -1;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (joinTimer < 0 || mc.player == null) return;
        if (joinTimer-- == 0 && load().containsKey(Utils.getFileWorldName())) compare();
    }
}
