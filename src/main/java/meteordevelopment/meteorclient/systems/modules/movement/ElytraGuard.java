/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.movement;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class ElytraGuard extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Integer> remaining = sgGeneral.add(new IntSetting.Builder()
        .name("durability")
        .description("Swaps when this many uses are left.")
        .defaultValue(20)
        .range(2, 100)
        .sliderRange(2, 100)
        .build()
    );

    private boolean warnedEmpty;

    public ElytraGuard() {
        super(Categories.Movement, "elytra-guard", "Swaps to a fresh elytra before the one you are wearing breaks.");
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null || mc.gui.screen() != null || mc.player.tickCount % 10 != 0) return;

        ItemStack worn = mc.player.getItemBySlot(EquipmentSlot.CHEST);
        if (worn.getItem() != Items.ELYTRA || left(worn) > remaining.get()) {
            warnedEmpty = false;
            return;
        }

        FindItemResult fresh = InvUtils.find(stack -> stack.getItem() == Items.ELYTRA && left(stack) > remaining.get(), 0, 35);
        if (fresh.found()) {
            InvUtils.move().from(fresh.slot()).toArmor(2);
            info("Swapped to a fresh elytra.");
        }
        else if (!warnedEmpty) {
            warnedEmpty = true;
            warning("Your elytra is almost broken and you have no spare.");
        }
    }

    private int left(ItemStack stack) {
        return stack.getMaxDamage() - stack.getDamageValue();
    }
}
