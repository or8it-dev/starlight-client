/*
 * This file is part of Starlight Client, a fork of Meteor Client.
 * Based on Meteor Client's BowAimbot (https://github.com/MeteorDevelopment/meteor-client), Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.combat;

import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.mixin.CrossbowItemAccessor;
import meteordevelopment.meteorclient.pathing.PathManagers;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.friends.Friends;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.entity.EntityUtils;
import meteordevelopment.meteorclient.utils.entity.SortPriority;
import meteordevelopment.meteorclient.utils.entity.Target;
import meteordevelopment.meteorclient.utils.entity.TargetUtils;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import meteordevelopment.meteorclient.utils.player.Rotations;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class PredictiveBowAimbot extends Module {
    // Vanilla arrow physics, applied every tick in this order: move, drag, gravity
    private static final double GRAVITY = 0.05;
    private static final double AIR_DRAG = 0.99;
    private static final double WATER_DRAG = 0.6;

    // Vanilla falling entity physics
    private static final double ENTITY_GRAVITY = 0.08;
    private static final double ENTITY_DRAG = 0.98;

    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgPrediction = settings.createGroup("Prediction");
    private final SettingGroup sgRender = settings.createGroup("Render");

    // General

    private final Setting<Double> range = sgGeneral.add(new DoubleSetting.Builder()
        .name("range")
        .description("The maximum range the entity can be to aim at it.")
        .defaultValue(60)
        .range(0, 150)
        .sliderMax(150)
        .build()
    );

    private final Setting<Set<EntityType<?>>> entities = sgGeneral.add(new EntityTypeListSetting.Builder()
        .name("entities")
        .description("Entities to attack.")
        .onlyAttackable()
        .build()
    );

    private final Setting<SortPriority> priority = sgGeneral.add(new EnumSetting.Builder<SortPriority>()
        .name("priority")
        .description("What type of entities to target.")
        .defaultValue(SortPriority.ClosestAngle)
        .build()
    );

    private final Setting<Target> aimAt = sgGeneral.add(new EnumSetting.Builder<Target>()
        .name("aim-at")
        .description("Which part of the target to aim at.")
        .defaultValue(Target.Body)
        .build()
    );

    private final Setting<Boolean> babies = sgGeneral.add(new BoolSetting.Builder()
        .name("babies")
        .description("Whether or not to attack baby variants of the entity.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> nametagged = sgGeneral.add(new BoolSetting.Builder()
        .name("nametagged")
        .description("Whether or not to attack mobs with a name tag.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Boolean> pauseOnCombat = sgGeneral.add(new BoolSetting.Builder()
        .name("pause-on-combat")
        .description("Freezes Baritone temporarily until you released the bow.")
        .defaultValue(false)
        .build()
    );

    // Prediction

    private final Setting<Boolean> ownVelocity = sgPrediction.add(new BoolSetting.Builder()
        .name("own-velocity")
        .description("Compensates for your movement being added to the arrow. Bows only.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> targetVelocity = sgPrediction.add(new BoolSetting.Builder()
        .name("target-velocity")
        .description("Leads moving, jumping and falling targets.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Double> smoothing = sgPrediction.add(new DoubleSetting.Builder()
        .name("smoothing")
        .description("Smooths the target's speed. Higher is steadier but reacts slower to turns.")
        .defaultValue(0.5)
        .range(0, 0.9)
        .sliderMax(0.9)
        .visible(targetVelocity::get)
        .build()
    );

    private final Setting<Boolean> pingCompensation = sgPrediction.add(new BoolSetting.Builder()
        .name("ping-compensation")
        .description("Leads the target further based on your ping.")
        .defaultValue(true)
        .visible(targetVelocity::get)
        .build()
    );

    private final Setting<Integer> extraLead = sgPrediction.add(new IntSetting.Builder()
        .name("extra-lead-ticks")
        .description("Raise this if arrows land behind moving targets, lower it if they land in front.")
        .defaultValue(2)
        .range(-10, 20)
        .sliderRange(-5, 10)
        .visible(targetVelocity::get)
        .build()
    );

    private final Setting<Boolean> checkPath = sgPrediction.add(new BoolSetting.Builder()
        .name("check-path")
        .description("Skips targets when a block is in the way of the arrow's arc.")
        .defaultValue(true)
        .build()
    );

    // Render

    private final Setting<Boolean> render = sgRender.add(new BoolSetting.Builder()
        .name("render-prediction")
        .description("Draws a box where the target is predicted to be when the arrow arrives.")
        .defaultValue(true)
        .build()
    );

    private final Setting<SettingColor> sideColor = sgRender.add(new ColorSetting.Builder()
        .name("side-color")
        .description("Fill color of the box.")
        .defaultValue(new SettingColor(108, 142, 255, 40))
        .visible(render::get)
        .build()
    );

    private final Setting<SettingColor> lineColor = sgRender.add(new ColorSetting.Builder()
        .name("line-color")
        .description("Outline color of the box.")
        .defaultValue(new SettingColor(108, 142, 255, 255))
        .visible(render::get)
        .build()
    );

    private static class Track {
        private Vec3 lastPos;
        private Vec3 velocity = Vec3.ZERO;

        private Track(Vec3 pos) {
            this.lastPos = pos;
        }
    }

    private record Shot(double yaw, double pitch, AABB predictedBox) {
    }

    private final Map<Entity, Track> tracks = new HashMap<>();
    private final List<Entity> candidates = new ArrayList<>();

    private Vec3 lastSelfPos;
    private Vec3 selfVelocity = Vec3.ZERO;
    private boolean wasPathing;
    private Entity target;
    private AABB predictedBox;

    public PredictiveBowAimbot() {
        super(Categories.Combat, "predictive-bow-aimbot", "Aims your bow or crossbow, accounting for your movement, the target's movement, gravity, drag and ping.");
    }

    @Override
    public void onActivate() {
        // Both aimbots would fight over your rotation
        BowAimbot basic = Modules.get().get(BowAimbot.class);
        if (basic.isActive()) basic.toggle();
    }

    @Override
    public void onDeactivate() {
        tracks.clear();
        candidates.clear();
        lastSelfPos = null;
        selfVelocity = Vec3.ZERO;
        target = null;
        predictedBox = null;
        resumePathing();
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (!PlayerUtils.isAlive()) return;

        updateSelfVelocity();

        ItemStack stack = mc.player.getMainHandItem();
        boolean bow = stack.getItem() == Items.BOW;
        boolean crossbow = stack.getItem() == Items.CROSSBOW && CrossbowItem.isCharged(stack);

        if ((!bow && !crossbow) || (bow && !hasArrows())) {
            reset();
            return;
        }

        updateTracks();

        // Arrow speed in blocks per tick
        double speed;

        if (bow) {
            float power = BowItem.getPowerForTime(mc.player.getTicksUsingItem());

            // Below this the game does not fire. Before drawing, preview a full charge.
            if (mc.player.isUsingItem() && power < 0.1f) {
                target = null;
                predictedBox = null;
                return;
            }

            speed = (mc.player.isUsingItem() ? power : 1) * 3;
        } else {
            ChargedProjectiles projectiles = stack.get(DataComponents.CHARGED_PROJECTILES);

            // Fireworks fly differently and are not supported
            if (projectiles == null || projectiles.contains(Items.FIREWORK_ROCKET)) {
                reset();
                return;
            }

            speed = CrossbowItemAccessor.meteor$getSpeed(projectiles);
        }

        // Only bows add the shooter's velocity to the arrow
        Vec3 inherited = bow && ownVelocity.get() ? selfVelocity : Vec3.ZERO;

        Shot shot = null;
        target = null;

        for (Entity entity : candidates) {
            shot = solve(entity, speed, inherited);

            if (shot != null) {
                target = entity;
                break;
            }
        }

        predictedBox = shot == null ? null : shot.predictedBox();

        if (shot == null || !mc.options.keyUse.isDown()) {
            resumePathing();
            return;
        }

        if (pauseOnCombat.get() && PathManagers.get().isPathing() && !wasPathing) {
            PathManagers.get().pause();
            wasPathing = true;
        }

        if (crossbow) {
            // The crossbow's use packet carries your rotation, so it has to be applied to the player itself
            mc.player.setYRot((float) shot.yaw());
            mc.player.setXRot((float) shot.pitch());
        } else {
            Rotations.rotate(shot.yaw(), shot.pitch(), 50);
        }
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (!render.get() || predictedBox == null) return;

        event.renderer.box(predictedBox.minX, predictedBox.minY, predictedBox.minZ, predictedBox.maxX, predictedBox.maxY, predictedBox.maxZ, sideColor.get(), lineColor.get(), ShapeMode.Both, 0);
    }

    // Tracking

    private void updateSelfVelocity() {
        Vec3 pos = mc.player.position();
        Vec3 delta = lastSelfPos == null ? Vec3.ZERO : pos.subtract(lastSelfPos);
        lastSelfPos = pos;

        // Teleports are not velocity
        if (delta.lengthSqr() > 100) delta = Vec3.ZERO;

        // The game ignores your vertical speed while you are on the ground
        selfVelocity = mc.player.onGround() ? new Vec3(delta.x, 0, delta.z) : delta;
    }

    private void updateTracks() {
        TargetUtils.getList(candidates, this::isValidTarget, priority.get(), 16);

        tracks.keySet().retainAll(new HashSet<>(candidates));

        for (Entity entity : candidates) {
            Vec3 pos = entity.position();
            Track track = tracks.get(entity);

            if (track == null) {
                tracks.put(entity, new Track(pos));
                continue;
            }

            Vec3 delta = pos.subtract(track.lastPos);
            track.lastPos = pos;

            if (delta.lengthSqr() > 100) {
                track.velocity = Vec3.ZERO;
                continue;
            }

            // Smooth horizontal speed only, vertical speed changes every tick because of gravity
            double keep = smoothing.get();
            track.velocity = new Vec3(
                track.velocity.x * keep + delta.x * (1 - keep),
                delta.y,
                track.velocity.z * keep + delta.z * (1 - keep)
            );
        }
    }

    private boolean isValidTarget(Entity entity) {
        if (entity == mc.player || entity == mc.getCameraEntity()) return false;
        if ((entity instanceof LivingEntity livingEntity && livingEntity.isDeadOrDying()) || !entity.isAlive()) return false;
        if (!PlayerUtils.isWithin(entity, range.get())) return false;
        if (!entities.get().contains(entity.getType())) return false;
        if (!nametagged.get() && entity.hasCustomName()) return false;
        if (entity instanceof Player player) {
            if (player.isCreative()) return false;
            if (!Friends.get().shouldAttack(player)) return false;
        }
        return !(entity instanceof Animal animal) || babies.get() || !animal.isBaby();
    }

    // Solving

    private Shot solve(Entity entity, double speed, Vec3 inherited) {
        Vec3 origin = mc.player.getEyePosition().add(0, -0.1, 0);
        double drag = mc.player.isUnderWater() ? WATER_DRAG : AIR_DRAG;

        int lead = 0;
        if (targetVelocity.get()) {
            lead = extraLead.get();
            if (pingCompensation.get()) lead += Math.round(PlayerUtils.getPing() / 50f);
            lead = Math.max(lead, 0);
        }

        double heightOffset = switch (aimAt.get()) {
            case Head -> entity.getEyeHeight();
            case Body -> entity.getBbHeight() / 2;
            case Feet -> 0.1;
        };

        Track track = tracks.get(entity);
        Vec3 velocity = targetVelocity.get() && track != null ? track.velocity : Vec3.ZERO;

        // Predicted position of the target, one tick at a time
        Vec3 feet = entity.position();
        AABB box = entity.getBoundingBox();
        double vy = velocity.y;

        for (int i = 0; i < lead; i++) {
            Vec3 move = step(entity, box, velocity.x, vy, velocity.z);
            feet = feet.add(move);
            box = box.move(move);
            vy = nextVerticalSpeed(entity, vy, move.y);
        }

        double previousError = Double.MAX_VALUE;
        Vec3 previousAim = feet.add(0, heightOffset, 0);

        for (int tick = 1; tick <= 120; tick++) {
            Vec3 move = step(entity, box, velocity.x, vy, velocity.z);
            feet = feet.add(move);
            box = box.move(move);
            vy = nextVerticalSpeed(entity, vy, move.y);

            Vec3 aim = feet.add(0, heightOffset, 0);
            Vec3 launch = requiredVelocity(origin, aim, tick, drag).subtract(inherited);
            double error = launch.length() - speed;

            // The first tick where the needed speed is reachable gives the flattest arc
            if (error <= 0) {
                double time = tick;
                Vec3 exactAim = aim;

                if (tick > 1) {
                    double fraction = previousError / (previousError - error);
                    time = tick - 1 + fraction;
                    exactAim = previousAim.lerp(aim, fraction);
                    launch = requiredVelocity(origin, exactAim, time, drag).subtract(inherited);
                }

                Vec3 direction = launch.normalize();
                if (checkPath.get() && isBlocked(origin, direction.scale(speed).add(inherited), time, drag)) return null;

                double yaw = Math.toDegrees(Math.atan2(-direction.x, direction.z));
                double pitch = -Math.toDegrees(Math.asin(Math.clamp(direction.y, -1.0, 1.0)));

                return new Shot(yaw, pitch, box);
            }

            previousError = error;
            previousAim = aim;
        }

        return null;
    }

    /** The velocity an arrow needs at launch to be at {@code aim} after {@code ticks} ticks. */
    private Vec3 requiredVelocity(Vec3 origin, Vec3 aim, double ticks, double drag) {
        double travel = (1 - Math.pow(drag, ticks)) / (1 - drag);
        double drop = GRAVITY / (1 - drag) * (ticks - travel);

        return aim.subtract(origin).add(0, drop, 0).scale(1 / travel);
    }

    /** One tick of target movement, stopped by the floor, walls and ceilings. */
    private Vec3 step(Entity entity, AABB box, double x, double y, double z) {
        Vec3 movement = new Vec3(x, y, z);
        if (movement.lengthSqr() < 1.0E-8) return Vec3.ZERO;

        return Entity.collideBoundingBox(entity, movement, box, mc.level, mc.level.getEntityCollisions(entity, box.expandTowards(movement)));
    }

    private double nextVerticalSpeed(Entity entity, double current, double moved) {
        if (!targetVelocity.get()) return 0;

        // Gliding, swimming and floating targets keep their vertical speed
        if (entity.isInWater() || entity.isNoGravity() || (entity instanceof LivingEntity living && living.isFallFlying())) return current;

        // Standing on something, or just landed
        if (entity.onGround() && current >= -0.1 && current <= 0.1) return 0;
        if (current < 0 && moved > current + 1.0E-6) return 0;

        return (current - ENTITY_GRAVITY) * ENTITY_DRAG;
    }

    private boolean isBlocked(Vec3 origin, Vec3 velocity, double time, double drag) {
        Vec3 pos = origin;

        for (int tick = 0; tick < time; tick++) {
            double fraction = Math.min(1, time - tick);
            Vec3 next = pos.add(velocity.scale(fraction));

            HitResult hit = mc.level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player));
            if (hit.getType() != HitResult.Type.MISS) return true;

            pos = next;
            velocity = velocity.scale(drag).subtract(0, GRAVITY, 0);
        }

        return false;
    }

    // Util

    private boolean hasArrows() {
        return mc.player.getAbilities().instabuild || InvUtils.find(itemStack -> itemStack.getItem() instanceof ArrowItem).found();
    }

    private void reset() {
        target = null;
        predictedBox = null;
        tracks.clear();
        candidates.clear();
        resumePathing();
    }

    private void resumePathing() {
        if (wasPathing) {
            PathManagers.get().resume();
            wasPathing = false;
        }
    }

    @Override
    public String getInfoString() {
        return EntityUtils.getName(target);
    }
}
