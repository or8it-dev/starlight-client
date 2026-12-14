/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.player;

import java.util.EnumSet;
import java.util.Set;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class GearAlert extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Integer> percent = sgGeneral.add(new IntSetting.Builder()
        .name("percent")
        .description("Warns below this much durability.")
        .defaultValue(10)
        .range(1, 50)
        .sliderRange(1, 50)
        .build()
    );

    private final Setting<Boolean> sound = sgGeneral.add(new BoolSetting.Builder()
        .name("sound")
        .description("Plays a sound with the warning.")
        .defaultValue(true)
        .build()
    );

    private final Set<EquipmentSlot> warned = EnumSet.noneOf(EquipmentSlot.class);

    public GearAlert() {
        super(Categories.Player, "gear-alert", "Warns you when armor, tools or your elytra are close to breaking.");
    }

    @Override
    public void onActivate() {
        warned.clear();
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null || mc.player.tickCount % 20 != 0) return;

        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = mc.player.getItemBySlot(slot);
            boolean low = !stack.isEmpty() && stack.isDamageableItem()
                && (stack.getMaxDamage() - stack.getDamageValue()) * 100 <= stack.getMaxDamage() * percent.get();

            if (!low) warned.remove(slot);
            else if (warned.add(slot)) {
                warning("%s has %d uses left.", stack.getHoverName().getString(), stack.getMaxDamage() - stack.getDamageValue());
                if (sound.get()) mc.player.playSound(SoundEvents.NOTE_BLOCK_HARP.value(), 2f, 0.6f);
            }
        }
    }
}
