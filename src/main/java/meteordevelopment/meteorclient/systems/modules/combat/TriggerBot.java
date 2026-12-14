/*
 * This file is part of Starlight (https://github.com/or8it-dev/starlight-client), a fork of Meteor Client.
 * Copyright (c) Meteor Development and Starlight contributors.
 */

package meteordevelopment.meteorclient.systems.modules.combat;

import java.util.concurrent.ThreadLocalRandom;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.friends.Friends;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.SwingMode;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class TriggerBot extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Boolean> mobs = sgGeneral.add(new BoolSetting.Builder()
        .name("mobs")
        .description("Also attacks mobs.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Boolean> weapon = sgGeneral.add(new BoolSetting.Builder()
        .name("only-weapon")
        .description("Only works while holding a sword or axe.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Integer> jitter = sgGeneral.add(new IntSetting.Builder()
        .name("delay-jitter")
        .description("Random extra ticks before each hit.")
        .defaultValue(1)
        .range(0, 8)
        .sliderRange(0, 8)
        .build()
    );

    private int wait;

    public TriggerBot() {
        super(Categories.Combat, "trigger-bot", "Attacks whatever is under your crosshair when your swing is charged.");
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.gameMode == null || mc.gui.screen() != null || mc.player.isUsingItem()) return;
        if (weapon.get() && !mc.player.getMainHandItem().is(ItemTags.SWORDS) && !mc.player.getMainHandItem().is(ItemTags.AXES)) return;
        if (!(mc.hitResult instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity target) || !target.isAlive()) return;

        if (target instanceof Player player) {
            if (!Friends.get().shouldAttack(player)) return;
        }
        else if (!mobs.get()) return;

        if (mc.player.getAttackStrengthScale(0.5f) < 0.95f) return;
        if (wait > 0) {
            wait--;
            return;
        }

        mc.gameMode.attack(mc.player, target);
        SwingMode.Both.attackSwing(InteractionHand.MAIN_HAND);
        wait = ThreadLocalRandom.current().nextInt(jitter.get() + 1);
    }
}
