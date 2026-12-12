/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.world;

import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.BlockUpdateEvent;
import meteordevelopment.meteorclient.events.world.ChunkDataEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.material.FluidState;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Liquids in freshly generated terrain have not flowed yet. A chunk that already contains flowing liquid when it
 * loads has been loaded before (old). A chunk where liquid starts flowing while you watch is probably new.
 */
public class NewChunks extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Integer> radius = sgGeneral.add(new IntSetting.Builder()
        .name("render-radius")
        .description("How many chunks around you to draw.")
        .defaultValue(16)
        .min(1)
        .sliderRange(4, 32)
        .build()
    );

    private final Setting<Integer> height = sgGeneral.add(new IntSetting.Builder()
        .name("render-height")
        .description("The Y level to draw chunks at.")
        .defaultValue(64)
        .sliderRange(-64, 128)
        .build()
    );

    private final Setting<Boolean> save = sgGeneral.add(new BoolSetting.Builder()
        .name("save")
        .description("Remember chunks between sessions.")
        .defaultValue(true)
        .build()
    );

    private final Setting<SettingColor> newColor = sgGeneral.add(new ColorSetting.Builder()
        .name("new-color")
        .description("Outline of new chunks.")
        .defaultValue(new SettingColor(255, 80, 80, 180))
        .build()
    );

    private final Setting<SettingColor> oldColor = sgGeneral.add(new ColorSetting.Builder()
        .name("old-color")
        .description("Outline of old chunks.")
        .defaultValue(new SettingColor(80, 220, 120, 180))
        .build()
    );

    private final LongSet newChunks = new LongOpenHashSet();
    private final LongSet oldChunks = new LongOpenHashSet();

    private Path file;
    private boolean dirty;
    private int saveTimer;

    public NewChunks() {
        super(Categories.World, "new-chunks", "Highlights newly generated and previously visited chunks.");
    }

    @Override
    public void onActivate() {
        file = null;
        checkWorld();
    }

    @Override
    public void onDeactivate() {
        write();
        newChunks.clear();
        oldChunks.clear();
        file = null;
    }

    public boolean isOld(int chunkX, int chunkZ) {
        return oldChunks.contains(key(chunkX, chunkZ));
    }

    @Override
    public String getInfoString() {
        return newChunks.size() + " new, " + oldChunks.size() + " old";
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        checkWorld();

        if (++saveTimer >= 20 * 60) {
            saveTimer = 0;
            write();
        }
    }

    @EventHandler
    private void onChunkData(ChunkDataEvent event) {
        checkWorld();

        LevelChunk chunk = event.chunk();
        long key = key(chunk.getPos().x(), chunk.getPos().z());
        if (newChunks.contains(key) || oldChunks.contains(key)) return;

        for (LevelChunkSection section : chunk.getSections()) {
            if (section.hasOnlyAir()) continue;

            if (section.maybeHas(state -> isFlowing(state.getFluidState()))) {
                oldChunks.add(key);
                dirty = true;
                return;
            }
        }
    }

    @EventHandler
    private void onBlockUpdate(BlockUpdateEvent event) {
        if (mc.player == null || !isFlowing(event.newState.getFluidState()) || !event.oldState.getFluidState().isEmpty()) return;

        // Liquid you released yourself says nothing about the chunk
        double dx = event.pos.getX() - mc.player.getX();
        double dz = event.pos.getZ() - mc.player.getZ();
        if (dx * dx + dz * dz < 64) return;

        long key = key(event.pos.getX() >> 4, event.pos.getZ() >> 4);
        if (!oldChunks.contains(key) && newChunks.add(key)) dirty = true;
    }

    @EventHandler
    private void onRender3D(Render3DEvent event) {
        if (mc.player == null) return;

        int centerX = mc.player.getBlockX() >> 4;
        int centerZ = mc.player.getBlockZ() >> 4;
        int r = radius.get();
        int y = height.get();

        for (int x = centerX - r; x <= centerX + r; x++) {
            for (int z = centerZ - r; z <= centerZ + r; z++) {
                long key = key(x, z);
                SettingColor color = newChunks.contains(key) ? newColor.get() : oldChunks.contains(key) ? oldColor.get() : null;
                if (color == null) continue;

                double minX = x * 16;
                double minZ = z * 16;
                event.renderer.box(minX + 0.5, y, minZ + 0.5, minX + 15.5, y + 0.1, minZ + 15.5, color, color, ShapeMode.Lines, 0);
            }
        }
    }

    private static boolean isFlowing(FluidState state) {
        return !state.isEmpty() && !state.isSource();
    }

    private static long key(int x, int z) {
        return ((long) x << 32) | (z & 0xFFFFFFFFL);
    }

    // Each world and dimension has its own file
    private void checkWorld() {
        if (!Utils.canUpdate()) return;

        Path current = MeteorClient.FOLDER.toPath()
            .resolve("new-chunks")
            .resolve(Utils.getFileWorldName())
            .resolve(PlayerUtils.getDimension().name() + ".txt");
        if (current.equals(file)) return;

        write();
        newChunks.clear();
        oldChunks.clear();
        file = current;
        read();
    }

    private void read() {
        if (!save.get() || !Files.exists(file)) return;

        try (BufferedReader reader = Files.newBufferedReader(file)) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split(" ");
                if (parts.length != 3) continue;
                long key = key(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]));
                (parts[2].equals("n") ? newChunks : oldChunks).add(key);
            }
        } catch (IOException | NumberFormatException e) {
            MeteorClient.LOG.error("Could not read saved chunks", e);
        }
    }

    private void write() {
        if (!dirty || file == null || !save.get()) return;

        try {
            Files.createDirectories(file.getParent());
            try (BufferedWriter writer = Files.newBufferedWriter(file)) {
                writeSet(writer, newChunks, "n");
                writeSet(writer, oldChunks, "o");
            }
            dirty = false;
        } catch (IOException e) {
            MeteorClient.LOG.error("Could not save chunks", e);
        }
    }

    private static void writeSet(BufferedWriter writer, LongSet set, String type) throws IOException {
        for (LongIterator it = set.iterator(); it.hasNext(); ) {
            long key = it.nextLong();
            writer.write((int) (key >> 32) + " " + (int) key + " " + type);
            writer.newLine();
        }
    }
}
