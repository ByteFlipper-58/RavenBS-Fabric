package xyz.ravenbs.module.impl.combat;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.FishingRodItem;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import xyz.ravenbs.event.PostMotionEvent;
import xyz.ravenbs.event.PreMotionEvent;
import xyz.ravenbs.module.Module;
import xyz.ravenbs.module.ModuleCategory;
import xyz.ravenbs.module.setting.impl.ButtonSetting;
import xyz.ravenbs.module.setting.impl.SliderSetting;
import xyz.ravenbs.utility.FriendManager;
import xyz.ravenbs.utility.RotationUtils;
import xyz.ravenbs.utility.Utils;

public class RodAimbot extends Module {
    private static final double BOBBER_SPEED_PER_TICK = 1.5;
    private static final double BOBBER_GRAVITY_PER_TICK = 0.03;

    private final SliderSetting fov;
    private final SliderSetting distance;
    private final ButtonSetting aimInvis;
    private final ButtonSetting ignoreTeammates;
    private final ButtonSetting aimMobs;

    private LivingEntity target;
    private boolean castRequested;
    private boolean pendingCast;
    private float castYaw;
    private float castPitch;

    public RodAimbot() {
        super("RodAimbot", ModuleCategory.combat);
        this.registerSetting(fov = new SliderSetting("FOV", 180, 30, 360, 4));
        this.registerSetting(distance = new SliderSetting("Distance", 6, 3, 30, 0.5));
        this.registerSetting(aimInvis = new ButtonSetting("Aim invis", false));
        this.registerSetting(ignoreTeammates = new ButtonSetting("Ignore teammates", false));
        this.registerSetting(aimMobs = new ButtonSetting("Aim mobs", false));
    }

    /**
     * Called before vanilla uses the held item. Returning true defers this cast until the
     * matching motion packet has carried the calculated rotation to the server.
     */
    public boolean requestAimedCast() {
        if (!isEnabled() || mc.player == null || mc.world == null || mc.currentScreen != null) {
            return false;
        }
        if (!(mc.player.getMainHandStack().getItem() instanceof FishingRodItem)
                || mc.player.fishHook != null) {
            return false;
        }

        if (castRequested || pendingCast) {
            return true;
        }

        target = getTarget();
        if (target == null) {
            return false;
        }

        castRequested = true;
        return true;
    }

    @Override
    public void onPreMotion(PreMotionEvent event) {
        if (!castRequested) {
            return;
        }
        castRequested = false;

        if (!canCast() || !isValidTarget(target)) {
            clearCast();
            return;
        }

        float[] rotations = getPredictedRotations(target);
        if (rotations == null) {
            clearCast();
            return;
        }

        castYaw = rotations[0];
        castPitch = rotations[1];
        event.setYaw(castYaw);
        event.setPitch(castPitch);
        pendingCast = true;
    }

    @Override
    public void onPostMotion(PostMotionEvent event) {
        if (!pendingCast) {
            return;
        }
        pendingCast = false;

        if (!canCast() || !isValidTarget(target)) {
            clearCast();
            return;
        }

        float visualYaw = mc.player.getYaw();
        float visualPitch = mc.player.getPitch();
        mc.player.setYaw(castYaw);
        mc.player.setPitch(castPitch);
        mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
        mc.player.setYaw(visualYaw);
        mc.player.setPitch(visualPitch);
        clearCast();
    }

    @Override
    public void onDisable() {
        clearCast();
    }

    private boolean canCast() {
        return mc.player != null && mc.world != null && mc.interactionManager != null
                && mc.player.fishHook == null
                && mc.player.getMainHandStack().getItem() instanceof FishingRodItem;
    }

    private LivingEntity getTarget() {
        LivingEntity closest = null;
        double closestDistanceSquared = distance.getInput() * distance.getInput();

        for (Entity entity : mc.world.getEntities()) {
            if (!(entity instanceof LivingEntity living) || !isValidTarget(living)) {
                continue;
            }

            double squaredDistance = mc.player.squaredDistanceTo(living);
            if (squaredDistance < closestDistanceSquared) {
                closestDistanceSquared = squaredDistance;
                closest = living;
            }
        }

        return closest;
    }

    private boolean isValidTarget(LivingEntity candidate) {
        if (candidate == null || candidate == mc.player || !candidate.isAlive() || candidate.isDead()) {
            return false;
        }
        if (mc.player.squaredDistanceTo(candidate) > distance.getInput() * distance.getInput()) {
            return false;
        }
        if (!aimInvis.isToggled() && candidate.isInvisible()) {
            return false;
        }
        if (!Utils.inFov((float) fov.getInput(), candidate)) {
            return false;
        }

        if (candidate instanceof PlayerEntity player) {
            if (FriendManager.isFriend(player)) {
                return false;
            }
            if (ignoreTeammates.isToggled() && Utils.isTeamMate(player)) {
                return false;
            }
            return !xyz.ravenbs.module.impl.world.AntiBot.isBot(player);
        }

        return aimMobs.isToggled() && candidate instanceof MobEntity;
    }

    private float[] getPredictedRotations(LivingEntity candidate) {
        Vec3d targetCenter = candidate.getBoundingBox().getCenter();
        double range = mc.player.getEyePos().distanceTo(targetCenter);
        double flightTicks = MathHelper.clamp(range / BOBBER_SPEED_PER_TICK, 0.0, 20.0);
        Vec3d velocity = candidate.getVelocity();

        double verticalLead = candidate.isOnGround() ? 0.0 : velocity.y * flightTicks;
        double gravityCompensation = Math.min(3.0,
                0.5 * BOBBER_GRAVITY_PER_TICK * flightTicks * flightTicks);
        Vec3d predicted = targetCenter.add(
                velocity.x * flightTicks,
                verticalLead + gravityCompensation,
                velocity.z * flightTicks
        );
        return RotationUtils.getRotations(predicted);
    }

    private void clearCast() {
        target = null;
        castRequested = false;
        pendingCast = false;
    }
}
