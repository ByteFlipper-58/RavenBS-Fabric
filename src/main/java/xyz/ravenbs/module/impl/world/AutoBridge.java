package xyz.ravenbs.module.impl.world;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.block.BlockState;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import xyz.ravenbs.event.PostMotionEvent;
import xyz.ravenbs.mixin.client.MixinKeyBindingAccessor;
import xyz.ravenbs.module.Module;
import xyz.ravenbs.module.ModuleCategory;
import xyz.ravenbs.module.setting.impl.BridgeModeSetting;
import xyz.ravenbs.module.setting.impl.BridgeModeSetting.Technique;
import xyz.ravenbs.module.setting.impl.ButtonSetting;
import xyz.ravenbs.module.setting.impl.DisclosureSetting;
import xyz.ravenbs.module.setting.impl.SliderSetting;
import xyz.ravenbs.platform.client.ClientStateBridge;
import xyz.ravenbs.platform.input.InputBridge;
import xyz.ravenbs.platform.inventory.InventoryBridge;
import xyz.ravenbs.platform.render.GuiRenderBridge;
import xyz.ravenbs.utility.BridgeHelper;
import xyz.ravenbs.utility.BridgeHelper.BridgeAxis;
import xyz.ravenbs.utility.BridgeHelper.DirectionMode;
import xyz.ravenbs.utility.BridgeHelper.PlacementPlan;
import xyz.ravenbs.utility.BridgeHelper.VerticalMode;
import xyz.ravenbs.utility.BridgeVariation;
import xyz.ravenbs.utility.HudLayout;
import xyz.ravenbs.utility.ModuleSafetyManager;
import xyz.ravenbs.utility.Notification;
import xyz.ravenbs.utility.NotificationManager;
import xyz.ravenbs.utility.Utils;

public class AutoBridge extends Module {
    private static final double PLACE_REACH = 4.5;

    private enum Status {
        READY, ALIGNING, BRIDGING, STAIRCASE, NO_BLOCKS, BLOCKED, PAUSED, NEED_BLOCKS, NEED_ROOF, SLOW_TURN, LONG_DELAY
    }

    private final BridgeModeSetting mode = new BridgeModeSetting();
    private final ButtonSetting autoWalk;
    private final ButtonSetting autoAim;
    private final SliderSetting aimSpeed;
    private final SliderSetting edgeMargin;
    private final SliderSetting unsneakDelay;
    private final SliderSetting placeDelay;
    private final ButtonSetting autoSwitch;
    private final ButtonSetting restoreSlot;
    private final ButtonSetting safeWalk;
    private final ButtonSetting stopOnObstacle;
    private final ButtonSetting showHud;
    private final ButtonSetting editPosition;
    private final HudLayout hudLayout;
    private final ButtonSetting variations;
    private final BridgeVariation variation = new BridgeVariation();

    private final Set<KeyBinding> ownedKeys = new HashSet<>();
    private final Set<KeyBinding> suspendedKeys = new HashSet<>();
    private final Set<KeyBinding> brakingKeys = new HashSet<>();
    private ClientPlayerEntity stoppingPlayer;
    private int landingTicks;
    private int brakeTicks;
    private BridgeAxis axis;
    private double anchorX;
    private double anchorZ;
    private int bridgeY;
    private boolean guardUntilLanding;
    private Technique technique;
    private boolean forward;
    private boolean strafeRight;
    private boolean headHop;
    private int godRun;
    private BlockPos tellyOrigin;
    private boolean walking;
    private DirectionMode direction;
    private VerticalMode slope;
    private BlockPos stepStart;
    private BlockPos lastLanding;
    private int completedSteps;
    private boolean climbing;
    private boolean awaitingLanding;
    private PlacementPlan currentPlan;
    private int originalSlot = -1;
    private boolean switchedSlot;
    private boolean outOfBlocks;
    private int hotbarBlocks;
    private int placedCount;
    private Status status = Status.READY;
    private long nextPlaceAtMs;
    private long unsneakReadyAtMs;

    public AutoBridge() {
        super("AutoBridge", ModuleCategory.world);
        registerSetting(mode);
        registerSetting(mode.direction);
        registerSetting(mode.slope);
        registerSetting(autoWalk = new ButtonSetting("Auto Walk", false));
        registerSetting(autoAim = new ButtonSetting("Auto Aim", true));
        DisclosureSetting advanced = new DisclosureSetting("Advanced");
        registerSetting(advanced);
        registerSetting(aimSpeed = new SliderSetting("Aim Speed", 38, 8, 90, 1));
        registerSetting(edgeMargin = new SliderSetting("Edge Margin", 0.20, 0.05, 0.35, 0.01));
        registerSetting(unsneakDelay = new SliderSetting("Unsneak Delay", 50, 0, 250, 5));
        registerSetting(placeDelay = new SliderSetting("Place Delay", 35, 0, 250, 5));
        aimSpeed.visibleWhen(advanced::isToggled);
        edgeMargin.visibleWhen(() -> advanced.isToggled()
                && (mode.technique().ninja() || mode.technique().forward() || mode.technique() == Technique.JITTER));
        unsneakDelay.visibleWhen(() -> advanced.isToggled() && mode.technique().ninja());
        placeDelay.visibleWhen(advanced::isToggled);
        registerSetting(autoSwitch = new ButtonSetting("Auto Switch", true));
        registerSetting(restoreSlot = new ButtonSetting("Restore Slot", true));
        registerSetting(safeWalk = new ButtonSetting("SafeWalk", true));
        registerSetting(stopOnObstacle = new ButtonSetting("Stop on Obstacle", true));
        autoSwitch.visibleWhen(advanced::isToggled);
        restoreSlot.visibleWhen(advanced::isToggled);
        safeWalk.visibleWhen(advanced::isToggled);
        stopOnObstacle.visibleWhen(advanced::isToggled);
        registerSetting(showHud = new ButtonSetting("Show HUD", true));
        registerSetting(editPosition = new ButtonSetting("Edit position", false));
        hudLayout = new HudLayout(this, 16, 130);
        hudLayout.visibleWhen(advanced::isToggled);
        // Append after the HUD sliders so existing positional profile IDs stay valid.
        registerSetting(variations = new ButtonSetting("Small Variations", true));
        variations.visibleWhen(advanced::isToggled);
    }

    @Override
    public void onEnable() {
        if (stoppingPlayer == mc.player && mc.player != null) {
            restoreSlot();
        }
        resetRuntimeState();
        if (mc.player != null) {
            originalSlot = InventoryBridge.getSelectedSlot(mc.player.getInventory());
            hotbarBlocks = BridgeHelper.countHotbarBlocks(mc.player.getInventory());
        }
    }

    @Override
    public void onDisable() {
        releaseAllOwnedKeys();
        variation.reset();
        currentPlan = null;
        if (mc.player == null || mc.world == null || mc.options == null || mc.player.getAbilities().flying
                || mc.player.isTouchingWater() || mc.player.isInLava()
                || (axis == null && !guardUntilLanding && status == Status.READY && Utils.getHorizontalSpeed() < 0.01)) {
            restoreSlot();
            resetRuntimeState();
            return;
        }
        stoppingPlayer = mc.player;
        for (KeyBinding key : new KeyBinding[] { mc.options.forwardKey, mc.options.backKey,
                mc.options.leftKey, mc.options.rightKey, mc.options.jumpKey }) {
            if (isPhysicallyPressed(key)) brakingKeys.add(key);
        }
        mc.player.setSprinting(false);
        if (mc.player.isOnGround()) {
            mc.player.setVelocity(0, mc.player.getVelocity().y, 0);
            restoreSlot();
        }
    }

    private void restoreSlot() {
        if (restoreSlot.isToggled() && switchedSlot && originalSlot >= 0 && originalSlot < 9 && mc.player != null) {
            InventoryBridge.setSelectedSlot(mc.player.getInventory(), originalSlot);
        }
        switchedSlot = false;
    }

    @Override
    public boolean hasPendingStop() {
        return stoppingPlayer != null;
    }

    private void finishMovement() {
        if (mc.player != stoppingPlayer || mc.world == null || mc.options == null || !mc.player.isAlive()
                || mc.player.getAbilities().flying || mc.player.isTouchingWater() || mc.player.isInLava()) {
            if (mc.player == stoppingPlayer && mc.world != null) restoreSlot();
            resetRuntimeState();
            return;
        }
        brakingKeys.removeIf(key -> !isPhysicallyPressed(key));
        if (!mc.player.isOnGround()) {
            // Finish only the missing floor of an existing jump. Never initiate another jump or rise.
            if ((axis == null && !guardUntilLanding) || ++landingTicks > 20 || mc.player.getY() < bridgeY + 0.9) {
                restoreSlot();
                resetRuntimeState();
                return;
            }
            pauseMovement();
            suspendKey(mc.options.jumpKey);
            if (axis != null && mc.currentScreen == null && ensureHoldingValidBlock(true)) {
                Vec3d eye = mc.player.getCameraPosVec(1).add(limitBridgeMovement(mc.player.getVelocity()));
                currentPlan = tellyOrigin != null
                        ? BridgeHelper.planTelly(tellyOrigin, axis, eye, this::isReplaceable)
                        : BridgeHelper.planHorizontal(eye.x, bridgeY, eye.z, axis, this::isReplaceable);
                if (currentPlan != null) aimFrom(eye);
                else if (tellyOrigin != null) stepPlayerCamera(axis.faceYaw(), 82.0f);
            }
            return;
        }

        if (brakeTicks == 0) mc.player.setVelocity(0, mc.player.getVelocity().y, 0);
        restoreSlot();
        axis = null;
        if (++brakeTicks <= 5) {
            pauseMovement();
            suspendKey(mc.options.jumpKey);
            setOwnedKey(mc.options.sneakKey, true);
        } else {
            setOwnedKey(mc.options.sneakKey, false);
            // Don't resume a held W/S into the void. New key presses remain under player control.
            for (KeyBinding key : brakingKeys) suspendKey(key);
            if (brakingKeys.isEmpty()) resetRuntimeState();
        }
    }

    @Override
    public void onWorldLeave() {
        resetRuntimeState();
    }

    public boolean isSafeWalkActive() {
        return mc.player != null && mc.world != null && !mc.player.getAbilities().flying
                && (stoppingPlayer == mc.player || (isEnabled() && (safeWalk.isToggled() || outOfBlocks)));
    }

    /** Used by both movement and aim prediction so a clipped stride doesn't spoil the click. */
    public Vec3d limitBridgeMovement(Vec3d movement) {
        if ((axis == null && !guardUntilLanding) || !isSafeWalkActive()
                || mc.player.isTouchingWater() || mc.player.isInLava() || mc.player.hasVehicle()
                || mc.player.getY() < bridgeY + 0.9) {
            return movement;
        }
        return BridgeHelper.limitToSupport(mc.player.getX(), bridgeY, mc.player.getZ(), mc.player.getWidth() * 0.5,
                movement, pos -> mc.world.getBlockState(pos).isSideSolidFullSquare(mc.world, pos, Direction.UP));
    }

    @Override
    public void onUpdate() {
        if (editPosition.isToggled()) {
            hudLayout.openEditor(translateOrFallback("raven.autobridge.editor.title", "AutoBridge HUD"),
                    152, 28, this::renderPreview);
            editPosition.setEnabled(false);
        }
    }

    @Override
    public void onPreUpdate() {
        currentPlan = null;
        if (mc.player == null || mc.player.isOnGround()) guardUntilLanding = false;
        if (hasPendingStop()) {
            finishMovement();
            return;
        }
        if (mc.player == null || mc.world == null || mc.options == null || mc.currentScreen != null
                || mc.player.getAbilities().flying || mc.player.isTouchingWater() || mc.player.isInLava()) {
            stop(Status.PAUSED);
            return;
        }

        boolean auto = autoWalk.isToggled();
        DirectionMode selectedDirection = mode.activeDirection();
        VerticalMode selectedSlope = mode.activeSlope();
        if (technique != mode.technique() || walking != auto || direction != selectedDirection || slope != selectedSlope) {
            stop(Status.READY);
            technique = mode.technique();
            forward = technique.forward();
            walking = auto;
            direction = selectedDirection;
            slope = selectedSlope;
        }

        hotbarBlocks = BridgeHelper.countHotbarBlocks(mc.player.getInventory());
        if (hotbarBlocks == 0) {
            handleOutOfBlocks();
            return;
        }
        outOfBlocks = false;

        boolean w = isPhysicallyPressed(mc.options.forwardKey);
        boolean s = isPhysicallyPressed(mc.options.backKey);
        int strafe = (isPhysicallyPressed(mc.options.leftKey) ? 1 : 0)
                - (isPhysicallyPressed(mc.options.rightKey) ? 1 : 0);
        if (walking && (forward ? s : w)) {
            stop(Status.PAUSED);
            return;
        }
        boolean manual = forward ? w : (s || (technique.ninja() && strafe != 0)) && mc.player.getPitch() >= 45.0f;
        if (!walking && !manual && !climbing && !awaitingLanding && tellyOrigin == null) {
            stop(Status.READY);
            return;
        }
        if (!ensureHoldingValidBlock(walking)) {
            stop(Status.READY);
            return;
        }

        // In manual Ninja, S+A / S+D can move along the lane with the camera at 45 degrees.
        float inputOffset = 0.0f;
        if (!walking && technique == Technique.NINJA && strafe != 0) {
            double[] move = BridgeHelper.movementVector(0, s ? -1 : 0, strafe);
            inputOffset = (float) Math.toDegrees(Math.atan2(move[0], -move[1]));
        }
        if (axis == null) {
            if (!mc.player.isOnGround()) {
                return;
            }
            axis = BridgeHelper.resolveAxis(mc.player.getYaw() + inputOffset, forward ? 0 : mc.player.getPitch(), direction);
            anchorX = MathHelper.floor(mc.player.getX()) + 0.5;
            anchorZ = MathHelper.floor(mc.player.getZ()) + 0.5;
            bridgeY = MathHelper.floor(mc.player.getY() - 0.05);
            headHop = technique == Technique.ANDROMEDA;
        }

        double x = mc.player.getX();
        double z = mc.player.getZ();
        boolean grounded = mc.player.isOnGround();
        if (variations.isToggled()) variation.tick(Utils.random);
        else variation.reset();
        if (grounded) {
            int floor = MathHelper.floor(mc.player.getY() - 0.05);
            if (floor != bridgeY) {
                tellyOrigin = null;
                bridgeY = floor;
                resetSteps();
            }
            awaitingLanding = false;
        }
        BlockPos under = BlockPos.ofFloored(x, bridgeY, z);
        boolean jumpHeld = isPhysicallyPressed(mc.options.jumpKey);
        if (grounded || technique == Technique.JITTER) {
            climbing = under.equals(lastLanding) && slope.shouldClimb(jumpHeld, completedSteps);
        }
        if (climbing || awaitingLanding) {
            handleClimb();
            return;
        }
        if (walking && grounded && stopOnObstacle.isToggled()
                && BridgeHelper.isPathBlocked(x, mc.player.getY(), z, axis, this::isReplaceable)) {
            releaseAllOwnedKeys();
            status = Status.BLOCKED;
            return;
        }

        if (technique == Technique.TELLY) {
            handleTelly(under, grounded, walking || w);
            return;
        }
        if (technique == Technique.BREEZILY || technique == Technique.MOONWALK || technique == Technique.GODBRIDGE) {
            handleStrafe(under);
            return;
        }

        // In slope modes Space requests a step, rather than jumping into empty space.
        if (slope != VerticalMode.FLAT && jumpHeld) {
            suspendKey(mc.options.jumpKey);
        }
        double margin = variation.edgeMargin(edgeMargin.getInput());
        boolean nearEdge = BridgeHelper.isNearEdgeAtY(x, bridgeY, z, axis, margin, this::isReplaceable);
        boolean tunnel = technique == Technique.ANDROMEDA;
        boolean jitter = technique == Technique.JITTER;
        if (tunnel || jitter) {
            setOwnedKey(mc.options.jumpKey, false);
            setOwnedKey(mc.options.sprintKey, false);
        }
        boolean sneak = nearEdge || stepStart != null || (technique.ninja() && System.currentTimeMillis() < unsneakReadyAtMs);
        setOwnedKey(mc.options.sneakKey, sneak);
        PlacementPlan plan = tunnel ? BridgeHelper.planAndromeda(x, bridgeY, z, axis, this::isReplaceable)
                : BridgeHelper.planHorizontal(x, bridgeY, z, axis, this::isReplaceable);
        if (tunnel && plan == null && (isReplaceable(under) || isReplaceable(under.up(BridgeHelper.ROOF_HEIGHT)))) {
            pauseMovement();
            setOwnedKey(mc.options.sneakKey, true);
            status = Status.NEED_ROOF;
            return;
        }
        if (plan != null && BridgeHelper.hasExposedFace(plan, mc.player.getCameraPosVec(1.0f))) {
            if (jitter) {
                handleJitter(plan, grounded);
                return;
            }
            // Classic Ninja keeps walking on S. Only stop for a turn or a diagonal corner.
            boolean continuous = !forward && !axis.diagonal() && inputOffset == 0.0f;
            if (!continuous) {
                pauseMovement();
                setOwnedKey(mc.options.sneakKey, true);
            } else if (walking) {
                setOwnedKey(mc.options.backKey, true);
            }
            currentPlan = plan;
            aimAtPlan(continuous);
            status = Status.BRIDGING;
            return;
        }

        float faceYaw = BridgeHelper.computeCenteredFaceYaw(axis, anchorX, anchorZ, x, z, 10.0f);
        float walkYaw = forward ? faceYaw + 180.0f : faceYaw - inputOffset;
        if (walking || autoAim.isToggled()) {
            float pitch = forward ? 22.0f : (axis.diagonal() ? 77.5f : 79.5f);
            if (grounded && !nearEdge && plan == null) {
                pitch = variation.walkingPitch(pitch, !forward || axis.diagonal());
            }
            stepPlayerCamera(walkYaw, pitch);
            if (Math.abs(MathHelper.wrapDegrees(walkYaw - mc.player.getYaw())) > 12.0f) {
                pauseMovement();
                setOwnedKey(mc.options.sneakKey, true);
                status = Status.ALIGNING;
                return;
            }
        }
        if (walking) {
            setOwnedKey(forward ? mc.options.forwardKey : mc.options.backKey, true);
        }
        if (tunnel && headHop && grounded && !nearEdge) {
            // A short sprint jump hits the low ceiling, then the next floor/roof pair is built.
            setOwnedKey(mc.options.sprintKey, true);
            setOwnedKey(mc.options.jumpKey, true);
            headHop = false;
        }
        status = Status.BRIDGING;
    }

    private void handleJitter(PlacementPlan floor, boolean grounded) {
        pauseMovement();
        status = Status.STAIRCASE;
        // Launch before placing the floor. The second click stacks on it during this same jump.
        if (grounded) {
            if (!BridgeHelper.clearRise(floor.targetPos(), this::isReplaceable)
                    || !BridgeHelper.clearRise(floor.supportPos(), this::isReplaceable)) {
                status = Status.BLOCKED;
                return;
            }
            if (System.currentTimeMillis() < nextPlaceAtMs) return;
            setOwnedKey(mc.options.jumpKey, true);
        }
        currentPlan = floor;
        aimAtPlan(true);
    }

    private void handleStrafe(BlockPos under) {
        boolean moonwalk = technique == Technique.MOONWALK;
        boolean god = technique == Technique.GODBRIDGE;
        Vec3d eye = mc.player.getCameraPosVec(1.0f);
        Vec3d velocity = mc.player.getVelocity();
        double offset = BridgeHelper.signedLateralOffset(axis, anchorX, anchorZ, eye.x, eye.z);
        double lateralSpeed = velocity.x * axis.travelZ() - velocity.z * axis.travelX();
        strafeRight = god || BridgeHelper.strafeRight(offset, lateralSpeed, strafeRight, moonwalk);
        float yawOffset = god ? BridgeHelper.GODBRIDGE_ANGLE : moonwalk ? BridgeHelper.MOONWALK_ANGLE : 0.0f;
        if (god) {
            setOwnedKey(mc.options.jumpKey, false);
            yawOffset += MathHelper.clamp((float) offset * 22, -6.0f, 6.0f);
        }
        float yaw = axis.faceYaw() + yawOffset;
        boolean aim = walking || autoAim.isToggled();

        // The raycast runs after movement. Add the expected walking impulse to residual velocity.
        int sideways = strafeRight ? -1 : (moonwalk ? 0 : 1);
        double[] move = BridgeHelper.movementVector(yaw, -1, sideways);
        double impulse = mc.player.isOnGround() ? 0.098 : 0.02;
        Vec3d predicted = eye.add(limitBridgeMovement(new Vec3d(velocity.x + move[0] * impulse,
                mc.player.isOnGround() ? 0 : velocity.y, velocity.z + move[1] * impulse)));
        currentPlan = BridgeHelper.planHorizontal(predicted.x, bridgeY, predicted.z, axis, this::isReplaceable);
        if (mc.player.isOnGround() && currentPlan != null && BridgeHelper.overhang(currentPlan, eye) > 0.16) {
            // A missed click or a long placement cooldown must not carry us past the support.
            pauseMovement();
            setOwnedKey(mc.options.sneakKey, true);
            aimAtPlan(false);
            status = Status.BRIDGING;
            return;
        }
        setOwnedKey(mc.options.sneakKey, false);
        if (aim) {
            float pitch = mc.player.isOnGround() ? variation.walkingPitch(82.0f, true) : 82.0f;
            if (currentPlan != null) pitch = BridgeHelper.strafePitch(currentPlan, predicted, yawOffset);
            stepPlayerCamera(yaw, pitch);
            if (Math.abs(MathHelper.wrapDegrees(yaw - mc.player.getYaw())) > 4 || mc.player.getPitch() < 76) {
                pauseMovement();
                currentPlan = null;
                status = Status.ALIGNING;
                return;
            }
        }
        if (walking) {
            setOwnedKey(mc.options.backKey, true);
        }
        setOwnedKey(mc.options.leftKey, sideways > 0);
        setOwnedKey(mc.options.rightKey, sideways < 0);
        if (god && godRun >= BridgeHelper.GODBRIDGE_RUN && mc.player.isOnGround()
                && !isReplaceable(under) && currentPlan == null && availableBlocks() >= 3
                && placeDelay.getInput() <= 100 && BridgeHelper.clearTellyArc(under, axis, this::isReplaceable)) {
            setOwnedKey(mc.options.jumpKey, true);
            godRun = 0;
        }
        status = Status.BRIDGING;
    }

    private void handleTelly(BlockPos under, boolean grounded, boolean moving) {
        Vec3d eye = mc.player.getCameraPosVec(1.0f);
        boolean aim = walking || autoAim.isToggled();
        if (tellyOrigin != null && mc.player.getY() < bridgeY + 0.9) {
            stop(Status.PAUSED);
            return;
        }
        Vec3d predicted = grounded ? eye : eye.add(limitBridgeMovement(mc.player.getVelocity()));
        if (tellyOrigin != null && (!grounded || isReplaceable(under))) {
            currentPlan = BridgeHelper.planTelly(tellyOrigin, axis, predicted, this::isReplaceable);
        }
        // At touchdown a very small overhang may not expose a clickable face yet.
        // In that case return to the approach rather than waiting at the lip indefinitely.
        if (tellyOrigin != null && (!grounded || currentPlan != null)) {
            pauseMovement();
            setOwnedKey(mc.options.sprintKey, false);
            setOwnedKey(mc.options.jumpKey, false);
            setOwnedKey(mc.options.sneakKey, grounded);
            if (aim) {
                if (currentPlan != null) {
                    aimFrom(predicted);
                } else {
                    stepPlayerCamera(axis.faceYaw(), 82.0f);
                }
            }
            status = Status.BRIDGING;
            return;
        }
        if (!grounded) {
            releaseAllOwnedKeys();
            return;
        }

        // Finish the return turn on the landing block, including when W was released in flight.
        float yaw = BridgeHelper.computeCenteredFaceYaw(axis, anchorX, anchorZ, eye.x, eye.z, 10.0f) + 180.0f;
        if (aim) {
            stepPlayerCamera(yaw, variation.walkingPitch(20.0f, true));
        }
        if (Math.abs(MathHelper.wrapDegrees(yaw - mc.player.getYaw())) > 6.0f) {
            holdTelly(Status.ALIGNING);
            return;
        }
        tellyOrigin = null;
        if (!moving) {
            stop(Status.READY);
            return;
        }
        boolean edge = BridgeHelper.isNearEdgeAtY(eye.x, bridgeY, eye.z, axis,
                edgeMargin.getInput() + 0.25, this::isReplaceable);
        if (edge) {
            BlockPos origin = isReplaceable(under) ? under.add(-axis.stepX(), 0, -axis.stepZ()) : under;
            if (availableBlocks() < BridgeHelper.TELLY_SPAN) {
                holdTelly(Status.NEED_BLOCKS);
                return;
            }
            // Reserve enough of the jump for the turn and up to four successive side clicks.
            if (aim && aimSpeed.getInput() < 30) {
                holdTelly(Status.SLOW_TURN);
                return;
            }
            if (placeDelay.getInput() > 50) {
                holdTelly(Status.LONG_DELAY);
                return;
            }
            if (isReplaceable(origin) || !BridgeHelper.clearTellyArc(origin, axis, this::isReplaceable)) {
                holdTelly(Status.BLOCKED);
                return;
            }
            if (System.currentTimeMillis() < nextPlaceAtMs || mc.player.isSneaking()) {
                holdTelly(Status.ALIGNING);
                return;
            }
            tellyOrigin = origin;
        }
        setOwnedKey(mc.options.sneakKey, false);
        if (walking) {
            setOwnedKey(mc.options.forwardKey, true);
        }
        setOwnedKey(mc.options.sprintKey, true);
        if (edge) {
            setOwnedKey(mc.options.jumpKey, true);
        } else {
            suspendKey(mc.options.jumpKey);
        }
        status = Status.BRIDGING;
    }

    private void holdTelly(Status reason) {
        pauseMovement();
        setOwnedKey(mc.options.sprintKey, false);
        suspendKey(mc.options.jumpKey);
        setOwnedKey(mc.options.sneakKey, reason != Status.ALIGNING);
        status = reason;
    }

    private void handleClimb() {
        pauseMovement();
        status = Status.STAIRCASE;
        setOwnedKey(mc.options.sneakKey, false);
        setOwnedKey(mc.options.jumpKey, false);
        if (awaitingLanding) {
            return;
        }
        if (mc.player.isOnGround()) {
            if (isReplaceable(lastLanding) || !BridgeHelper.clearRise(lastLanding, this::isReplaceable)) {
                climbing = false;
                status = Status.BLOCKED;
                return;
            }
            if (walking || autoAim.isToggled()) {
                stepPlayerCamera(mc.player.getYaw(), 90.0f);
            }
            boolean ready = System.currentTimeMillis() >= nextPlaceAtMs && mc.player.getPitch() >= 85.0f;
            if (ready) {
                setOwnedKey(mc.options.jumpKey, true);
            } else {
                suspendKey(mc.options.jumpKey);
            }
            return;
        }
        currentPlan = BridgeHelper.planRise(lastLanding, mc.player.getY(), this::isReplaceable);
        if (currentPlan != null) {
            aimAtPlan(false);
        }
    }

    private void aimAtPlan(boolean continuous) {
        if (!walking && !autoAim.isToggled()) {
            return;
        }
        Vec3d eye = mc.player.getCameraPosVec(1.0f);
        if (continuous) {
            // The final raycast runs after movement. Account for the next crouched stride.
            Vec3d velocity = mc.player.getVelocity();
            eye = eye.add(limitBridgeMovement(new Vec3d(velocity.x, 0.0, velocity.z)));
        }
        aimFrom(eye);
    }

    private void aimFrom(Vec3d eye) {
        Vec3d point = BridgeHelper.aimPoint(currentPlan, eye);
        float[] rotations = BridgeHelper.rotationsTo(eye, point);
        stepPlayerCamera(rotations[1] > 89.5f ? mc.player.getYaw() : rotations[0], rotations[1]);
    }

    private void stepPlayerCamera(float targetYaw, float targetPitch) {
        boolean precise = currentPlan != null || !mc.player.isOnGround() || climbing || hasPendingStop()
                || technique == Technique.TELLY;
        float speed = precise ? (float) aimSpeed.getInput() : variation.turnSpeed(aimSpeed.getInput());
        float[] stepped = BridgeHelper.stepLegitRotation(mc.player.getYaw(), mc.player.getPitch(),
                targetYaw, targetPitch, speed, mc.options.getMouseSensitivity().getValue());
        mc.player.setYaw(stepped[0]);
        mc.player.setPitch(stepped[1]);
    }

    @Override
    public void onPostMotion(PostMotionEvent e) {
        long now = System.currentTimeMillis();
        if (currentPlan == null || now < nextPlaceAtMs || mc.player == null || mc.world == null
                || mc.interactionManager == null || mc.currentScreen != null
                || !BridgeHelper.isValidBridgeBlock(mc.player.getMainHandStack())) {
            return;
        }
        HitResult hit = mc.player.raycast(PLACE_REACH, 1.0f, false);
        if (!(hit instanceof BlockHitResult blockHit) || hit.getType() != HitResult.Type.BLOCK
                || !currentPlan.matches(blockHit.getBlockPos(), blockHit.getSide())) {
            return;
        }
        BlockPos target = currentPlan.targetPos();
        if (!isReplaceable(target) || mc.player.getBoundingBox().intersects(new Box(target))) {
            return;
        }
        ActionResult result = mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, blockHit);
        if (!result.isAccepted() || isReplaceable(target)) {
            return;
        }
        mc.player.swingHand(Hand.MAIN_HAND);
        placedCount++;
        nextPlaceAtMs = now + variation.delay(Math.round(placeDelay.getInput()), true);
        unsneakReadyAtMs = now + variation.delay(Math.round(unsneakDelay.getInput()), false);
        if (currentPlan.upward()) {
            bridgeY = target.getY();
            resetSteps();
            awaitingLanding = true;
        } else if (technique == Technique.GODBRIDGE) {
            godRun++;
        } else if (technique == Technique.ANDROMEDA) {
            headHop = target.getY() == bridgeY + BridgeHelper.ROOF_HEIGHT;
        } else if (technique.ninja() || technique == Technique.JITTER) {
            if (stepStart == null) {
                stepStart = currentPlan.supportPos();
            }
            if (BridgeHelper.completesStep(stepStart, target, axis)) {
                completedSteps++;
                lastLanding = target;
                stepStart = null;
            }
        }
        currentPlan = null;
        hotbarBlocks = BridgeHelper.countHotbarBlocks(mc.player.getInventory());
    }

    @Override
    public void onRender(DrawContext context, float tickDelta) {
        if (!isEnabled() || !showHud.isToggled() || mc.player == null || ClientStateBridge.isDebugHudVisible(mc)) {
            return;
        }
        renderHudCard(context, hudLayout.getX(), hudLayout.getY(), hudLayout.getScale(), hotbarBlocks, placedCount, status);
    }

    private void renderPreview(DrawContext context, int x, int y, float scale) {
        renderHudCard(context, x, y, scale, 64, 12, Status.BRIDGING);
    }

    private void renderHudCard(DrawContext context, int x, int y, float scale, int blocks, int placed, Status displayStatus) {
        String countText = translateOrFallback("raven.autobridge.hud.blocks", "Blocks") + ": " + blocks;
        String placedText = placed > 0 ? " (+" + placed + ")" : "";
        String dirTag = axis != null && axis.diagonal() ? " [45°]" : "";
        String detailText = mode.getLocalizedOption() + dirTag + " | " + localizedStatus(displayStatus)
                + (autoWalk.isToggled() ? " [AUTO]" : "");
        int countColor = blocks <= 0 ? 0xFFFF5555 : (blocks < 10 ? 0xFFFF6B6B : (blocks < 32 ? 0xFFFFD166 : 0xFF55FF88));
        int statusColor = switch (displayStatus) {
            case NO_BLOCKS -> 0xFFFF5555;
            case BLOCKED, PAUSED, NEED_BLOCKS, NEED_ROOF, SLOW_TURN, LONG_DELAY -> 0xFFFFB74D;
            case ALIGNING -> 0xFF64B5F6;
            case STAIRCASE -> 0xFF81C784;
            case BRIDGING -> 0xFF80DEEA;
            case READY -> 0xFFB0BEC5;
        };
        int line1Width = mc.textRenderer.getWidth(countText + placedText);
        int line2Width = mc.textRenderer.getWidth(detailText);
        int boxWidth = Math.max(126, Math.max(line1Width, line2Width) + 12);
        GuiRenderBridge.push(context);
        GuiRenderBridge.translate(context, x, y);
        GuiRenderBridge.scale(context, scale, scale);
        context.fill(0, 0, boxWidth, 26, 0xA810141C);
        GuiRenderBridge.drawBorder(context, 0, 0, boxWidth, 26, (statusColor & 0x00FFFFFF) | 0xCC000000);
        context.drawText(mc.textRenderer, countText, 6, 4, countColor, true);
        if (!placedText.isEmpty()) {
            context.drawText(mc.textRenderer, placedText, 6 + mc.textRenderer.getWidth(countText), 4, 0xFF90A4AE, true);
        }
        context.drawText(mc.textRenderer, detailText, 6, 15, statusColor, true);
        GuiRenderBridge.pop(context);
    }

    private String localizedStatus(Status s) {
        return switch (s) {
            case READY -> translateOrFallback("raven.autobridge.status.ready", "READY");
            case ALIGNING -> translateOrFallback("raven.autobridge.status.aligning", "ALIGN");
            case BRIDGING -> translateOrFallback("raven.autobridge.status.bridging", "BRIDGE");
            case STAIRCASE -> translateOrFallback("raven.autobridge.status.staircase", "STAIR");
            case NO_BLOCKS -> translateOrFallback("raven.autobridge.status.no_blocks", "NO BLOCKS");
            case BLOCKED -> translateOrFallback("raven.autobridge.status.blocked", "BLOCKED");
            case PAUSED -> translateOrFallback("raven.autobridge.status.paused", "PAUSED");
            case NEED_BLOCKS -> translateOrFallback("raven.autobridge.status.need_blocks", "NEED 4 BLOCKS");
            case NEED_ROOF -> translateOrFallback("raven.autobridge.status.need_roof", "NEED ROOF");
            case SLOW_TURN -> translateOrFallback("raven.autobridge.status.slow_turn", "AIM SPEED >= 30");
            case LONG_DELAY -> translateOrFallback("raven.autobridge.status.long_delay", "PLACE DELAY <= 50");
        };
    }

    private void handleOutOfBlocks() {
        stop(Status.NO_BLOCKS);
        if (mc.player.isOnGround() && (Utils.getHorizontalSpeed() > 0.03
                || isReplaceable(BlockPos.ofFloored(mc.player.getX(), mc.player.getY() - 0.05, mc.player.getZ())))) {
            setOwnedKey(mc.options.sneakKey, true);
        }
        if (!outOfBlocks) {
            outOfBlocks = true;
            NotificationManager.show(getLocalizedName(),
                    translateOrFallback("raven.autobridge.notify.no_blocks", "Out of building blocks!"),
                    Notification.Type.WARNING);
        }
    }

    private int availableBlocks() {
        return autoSwitch.isToggled() ? hotbarBlocks : mc.player.getMainHandStack().getCount();
    }

    private boolean ensureHoldingValidBlock(boolean allowReplaceWeapon) {
        PlayerInventory inventory = mc.player.getInventory();
        if (BridgeHelper.isValidBridgeBlock(mc.player.getMainHandStack())) {
            return true;
        }
        if (!autoSwitch.isToggled() || (!allowReplaceWeapon && Utils.isHoldingWeapon())) {
            return false;
        }
        int currentSlot = InventoryBridge.getSelectedSlot(inventory);
        int bestSlot = BridgeHelper.findBestHotbarBlockSlot(inventory, currentSlot);
        if (bestSlot == -1) {
            return false;
        }
        if (bestSlot != currentSlot) {
            if (originalSlot == -1) {
                originalSlot = currentSlot;
            }
            InventoryBridge.setSelectedSlot(inventory, bestSlot);
            switchedSlot = true;
        }
        return BridgeHelper.isValidBridgeBlock(mc.player.getMainHandStack());
    }

    private boolean isReplaceable(BlockPos pos) {
        BlockState state = mc.world.getBlockState(pos);
        return state.isAir() || state.isReplaceable();
    }

    private void setOwnedKey(KeyBinding key, boolean pressed) {
        if (pressed) {
            ownedKeys.add(key);
            ModuleSafetyManager.setKeyPressed(this, key, true);
        } else if (ownedKeys.remove(key)) {
            ModuleSafetyManager.setKeyPressed(this, key, false);
            if (mc.currentScreen == null && isPhysicallyPressed(key)) {
                key.setPressed(true);
            }
        }
    }

    private void pauseMovement() {
        suspendKey(mc.options.forwardKey);
        suspendKey(mc.options.backKey);
        suspendKey(mc.options.leftKey);
        suspendKey(mc.options.rightKey);
    }

    // A held W would otherwise propel the player backwards during the placement turn.
    private void suspendKey(KeyBinding key) {
        setOwnedKey(key, false);
        if (key.isPressed() && isPhysicallyPressed(key)) {
            suspendedKeys.add(key);
            key.setPressed(false);
        }
    }

    @Override
    public void onPostUpdate() {
        restoreSuspendedKeys();
    }

    private void restoreSuspendedKeys() {
        for (KeyBinding key : suspendedKeys) {
            if (mc.currentScreen == null && isPhysicallyPressed(key)) {
                key.setPressed(true);
            }
        }
        suspendedKeys.clear();
    }

    private void releaseAllOwnedKeys() {
        for (KeyBinding key : Set.copyOf(ownedKeys)) {
            setOwnedKey(key, false);
        }
        restoreSuspendedKeys();
    }

    private boolean isPhysicallyPressed(KeyBinding key) {
        if (key == null || mc.getWindow() == null) {
            return false;
        }
        InputUtil.Key bound = ((MixinKeyBindingAccessor) key).getBoundKey();
        if (bound == null || bound.getCode() == InputUtil.UNKNOWN_KEY.getCode()) {
            return false;
        }
        if (bound.getCategory() == InputUtil.Type.MOUSE) {
            return InputBridge.isMouseButtonPressed(mc, bound.getCode());
        }
        if (bound.getCategory() == InputUtil.Type.KEYSYM) {
            return InputBridge.isKeyPressed(mc, bound.getCode());
        }
        return false;
    }

    private void resetSteps() {
        stepStart = null;
        lastLanding = null;
        completedSteps = 0;
        climbing = false;
        awaitingLanding = false;
    }

    private void stop(Status reason) {
        releaseAllOwnedKeys();
        variation.reset();
        if (axis != null && mc.player != null && !mc.player.isOnGround()) guardUntilLanding = true;
        resetSteps();
        currentPlan = null;
        tellyOrigin = null;
        headHop = false;
        godRun = 0;
        strafeRight = false;
        axis = null;
        status = reason;
    }

    private void resetRuntimeState() {
        stop(Status.READY);
        guardUntilLanding = false;
        stoppingPlayer = null;
        brakingKeys.clear();
        brakeTicks = 0;
        landingTicks = 0;
        originalSlot = -1;
        switchedSlot = false;
        outOfBlocks = false;
        placedCount = 0;
        nextPlaceAtMs = 0L;
        unsneakReadyAtMs = 0L;
    }

    private static String translateOrFallback(String key, String fallback) {
        return I18n.hasTranslation(key) ? I18n.translate(key) : fallback;
    }
}
