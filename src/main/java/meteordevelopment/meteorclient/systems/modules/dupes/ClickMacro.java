/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.dupes;

import java.nio.file.Path;
import java.nio.file.Files;
import java.io.IOException;
import meteordevelopment.meteorclient.MeteorClient;
import java.util.ArrayList;
import java.util.List;
import meteordevelopment.meteorclient.events.entity.player.ContainerClickEvent;
import meteordevelopment.meteorclient.events.game.GameLeftEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.inventory.ContainerInput;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class ClickMacro extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Keybind> recordKey = sgGeneral.add(new KeybindSetting.Builder()
        .name("record")
        .description("Starts or stops recording inventory clicks.")
        .defaultValue(Keybind.none())
        .action(this::toggleRecording)
        .build()
    );

    private final Setting<Keybind> playKey = sgGeneral.add(new KeybindSetting.Builder()
        .name("play")
        .description("Replays the recorded clicks on the open container.")
        .defaultValue(Keybind.none())
        .action(this::play)
        .build()
    );

    private final Setting<Boolean> recordedTiming = sgGeneral.add(new BoolSetting.Builder()
        .name("recorded-timing")
        .description("Waits between clicks as long as you did.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Integer> delay = sgGeneral.add(new IntSetting.Builder()
        .name("delay")
        .description("Ticks between clicks when recorded timing is off. 0 sends them all in one tick.")
        .defaultValue(0)
        .range(0, 40)
        .sliderRange(0, 40)
        .build()
    );

    private final Setting<Integer> loops = sgGeneral.add(new IntSetting.Builder()
        .name("loops")
        .description("How many times to replay.")
        .defaultValue(1)
        .range(1, 50)
        .sliderRange(1, 50)
        .build()
    );

    private final List<Step> steps = new ArrayList<>();
    private boolean recording;
    private int sinceLast, wait, loop;
    private int index = -1;

    public ClickMacro() {
        super(Categories.Dupes, "click-macro", "Records and replays exact inventory clicks.");
    }

    @Override
    public void onDeactivate() {
        recording = false;
        index = -1;
    }

    private void toggleRecording() {
        if (!DupeKeys.usable() || index >= 0) return;

        recording = !recording;
        if (recording) {
            steps.clear();
            sinceLast = 0;
            info("Recording clicks.");
        }
        else {
            save();
            info("Recorded %d clicks.", steps.size());
        }
    }

    @Override
    public void onActivate() {
        if (steps.isEmpty()) load();
    }

    private Path file() {
        return MeteorClient.FOLDER.toPath().resolve("click-macro.txt");
    }

    private void save() {
        List<String> lines = new ArrayList<>();
        for (Step step : steps) lines.add(step.slot() + " " + step.button() + " " + step.input().name() + " " + step.ticks());

        try {
            Files.write(file(), lines);
        } catch (IOException e) {
            MeteorClient.LOG.error("Failed to save click macro", e);
        }
    }

    private void load() {
        if (!Files.exists(file())) return;

        try {
            for (String line : Files.readAllLines(file())) {
                String[] parts = line.split(" ");
                if (parts.length != 4) continue;
                steps.add(new Step(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), ContainerInput.valueOf(parts[2]), Integer.parseInt(parts[3])));
            }
        } catch (IOException | IllegalArgumentException e) {
            MeteorClient.LOG.error("Failed to load click macro", e);
        }
    }

    public void play() {
        if (!DupeKeys.usable()) return;
        if (steps.isEmpty()) {
            warning("Nothing recorded yet.");
            return;
        }

        recording = false;
        index = 0;
        loop = 0;
        wait = 0;
    }

    @EventHandler
    private void onClick(ContainerClickEvent event) {
        if (!recording) return;

        steps.add(new Step(event.slot, event.button, event.input, steps.isEmpty() ? 0 : sinceLast));
        sinceLast = 0;
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (recording) sinceLast++;
        if (index < 0 || mc.player == null) return;

        if (wait > 0) {
            wait--;
            return;
        }

        while (index >= 0) {
            Step step = steps.get(index);
            mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, step.slot, step.button, step.input, mc.player);

            index++;
            if (index >= steps.size()) {
                index = 0;
                if (++loop >= loops.get()) {
                    index = -1;
                    break;
                }
            }

            wait = recordedTiming.get() ? steps.get(index).ticks : delay.get();
            if (wait > 0) {
                wait--;
                break;
            }
        }
    }

    @EventHandler
    private void onGameLeft(GameLeftEvent event) {
        recording = false;
        index = -1;
    }

    @Override
    public String getInfoString() {
        return recording ? "recording" : Integer.toString(steps.size());
    }

    private record Step(int slot, int button, ContainerInput input, int ticks) {
    }
}
