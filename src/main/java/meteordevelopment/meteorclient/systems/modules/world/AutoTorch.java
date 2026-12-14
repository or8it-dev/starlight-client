/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.world;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LightLayer;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class AutoTorch extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Integer> light = sgGeneral.add(new IntSetting.Builder()
        .name("light-level")
        .description("Places when the block light here is at or below this.")
        .defaultValue(0)
        .range(0, 14)
        .sliderRange(0, 14)
        .build()
    );

    private final Setting<Integer> delay = sgGeneral.add(new IntSetting.Builder()
        .name("delay")
        .description("Ticks between torches.")
        .defaultValue(20)
        .range(5, 100)
        .sliderRange(5, 100)
        .build()
    );

    private int wait;

    public AutoTorch() {
        super(Categories.World, "auto-torch", "Places a torch at your feet when it gets dark.");
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.level == null || mc.gui.screen() != null) return;
        if (wait > 0) {
            wait--;
            return;
        }
        if (!mc.player.onGround()) return;

        BlockPos pos = mc.player.blockPosition();
        if (mc.level.getBrightness(LightLayer.BLOCK, pos) > light.get()) return;

        FindItemResult torch = InvUtils.findInHotbar(Items.TORCH, Items.SOUL_TORCH);
        if (!torch.found()) return;

        // Entities are not checked because you are standing in the spot
        if (BlockUtils.place(pos, torch, true, 20, false)) wait = delay.get();
    }
}
