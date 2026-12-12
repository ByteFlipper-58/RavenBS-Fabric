package xyz.ravenbs.utility;

import java.util.function.Predicate;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.CraftingTableBlock;
import net.minecraft.block.FallingBlock;
import net.minecraft.block.IceBlock;
import net.minecraft.block.MagmaBlock;
import net.minecraft.block.NoteBlock;
import net.minecraft.block.TntBlock;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.EmptyBlockView;

/** Geometry and placement rules shared by AutoBridge techniques. */
public final class BridgeHelper {
    public static final int TELLY_SPAN = 4;
    public static final float MOONWALK_ANGLE = 20.0f;
    public static final float GODBRIDGE_ANGLE = 45.0f;
    public static final int GODBRIDGE_RUN = 8;
    public static final int ROOF_HEIGHT = 3;
    public enum DirectionMode {
        AUTO, STRAIGHT, DIAGONAL, DIAG_LEFT, DIAG_RIGHT
    }

    public enum VerticalMode {
        ON_JUMP, FLAT, STAIRCASE, GENTLE;

        public boolean shouldClimb(boolean jumpHeld, int completedSteps) {
            return switch (this) {
                case ON_JUMP -> jumpHeld && completedSteps >= 1;
                case FLAT -> false;
                case STAIRCASE -> completedSteps >= 1;
                case GENTLE -> completedSteps >= 2;
            };
        }
    }

    public record BridgeAxis(float faceYaw, float travelYaw, double travelX, double travelZ, boolean diagonal) {
        public int stepX() {
            return (int) Math.round(travelX);
        }

        public int stepZ() {
            return (int) Math.round(travelZ);
        }
    }

    public record PlacementPlan(BlockPos supportPos, Direction face, BlockPos targetPos) {
        public boolean upward() {
            return face == Direction.UP;
        }

        public boolean matches(BlockPos support, Direction side) {
            return supportPos.equals(support) && face == side && targetPos.equals(support.offset(side));
        }
    }

    private BridgeHelper() {
    }

    /** Looking across the gap selects travel; looking down in a Ninja stance selects facing. */
    public static BridgeAxis resolveAxis(float yaw, float pitch, DirectionMode mode) {
        float travel = pitch < 45.0f ? yaw : yaw + 180.0f;
        if (mode == DirectionMode.DIAG_LEFT || mode == DirectionMode.DIAG_RIGHT) {
            travel = snapFaceYaw(travel, DirectionMode.STRAIGHT)
                    + (mode == DirectionMode.DIAG_LEFT ? -45.0f : 45.0f);
        }
        float faceYaw = snapFaceYaw(travel + 180.0f, mode);
        float travelYaw = MathHelper.wrapDegrees(faceYaw + 180.0f);
        double rad = Math.toRadians(travelYaw);
        return new BridgeAxis(faceYaw, travelYaw, -Math.sin(rad), Math.cos(rad), isDiagonalYaw(faceYaw));
    }

    public static float snapFaceYaw(float yaw, DirectionMode mode) {
        float wrapped = MathHelper.wrapDegrees(yaw);
        return switch (mode) {
            case STRAIGHT -> MathHelper.wrapDegrees(Math.round(wrapped / 90.0f) * 90.0f);
            case DIAGONAL, DIAG_LEFT, DIAG_RIGHT ->
                    MathHelper.wrapDegrees((float) (Math.floor(wrapped / 90.0f) * 90.0 + 45.0));
            case AUTO -> MathHelper.wrapDegrees(Math.round(wrapped / 45.0f) * 45.0f);
        };
    }

    public static boolean isDiagonalYaw(float yaw) {
        float wrapped = Math.abs(MathHelper.wrapDegrees(yaw)) % 90.0f;
        return Math.abs(wrapped - 45.0f) < 15.0f;
    }

    public static float computeCenteredFaceYaw(
            BridgeAxis axis, double anchorX, double anchorZ, double playerX, double playerZ, float maxCorrectionDegrees
    ) {
        double offset = signedLateralOffset(axis, anchorX, anchorZ, playerX, playerZ);
        float correction = (float) Math.toDegrees(Math.atan2(offset, 2.0));
        return MathHelper.wrapDegrees(axis.faceYaw() + MathHelper.clamp(correction, -maxCorrectionDegrees, maxCorrectionDegrees));
    }

    public static double signedLateralOffset(
            BridgeAxis axis, double anchorX, double anchorZ, double playerX, double playerZ
    ) {
        return (playerX - anchorX) * axis.travelZ() - (playerZ - anchorZ) * axis.travelX();
    }

    /**
     * Positive offset is to the right while walking backwards. Account for residual lateral
     * velocity before reversing. Moonwalk uses a narrower band and releases D instead of using A.
     */
    public static boolean strafeRight(double offset, double lateralVelocity, boolean right, boolean moonwalk) {
        double projected = offset + lateralVelocity;
        double limit = moonwalk ? 0.075 : 0.18;
        if (projected >= limit) return false;
        if (projected <= -limit) return true;
        return right;
    }

    public static double[] movementVector(float yaw, float forward, float sideways) {
        double len = Math.hypot(forward, sideways);
        if (len < 1.0e-6) {
            return new double[] { 0.0, 0.0 };
        }
        double rad = Math.toRadians(yaw);
        double sin = Math.sin(rad);
        double cos = Math.cos(rad);
        return new double[] { (-sin * forward + cos * sideways) / len, (cos * forward + sin * sideways) / len };
    }

    public static float computeMouseGcd(double mouseSensitivity) {
        double clamped = MathHelper.clamp(mouseSensitivity, 0.0, 1.0);
        double f = clamped * 0.6 + 0.2;
        return (float) (f * f * f * 1.2);
    }

    public static float[] stepLegitRotation(
            float currentYaw, float currentPitch, float targetYaw, float targetPitch,
            float maxStepDegrees, double mouseSensitivity
    ) {
        float yawDiff = MathHelper.wrapDegrees(targetYaw - currentYaw);
        float pitchDiff = MathHelper.clamp(targetPitch, -90.0f, 90.0f) - currentPitch;
        float maxStep = Math.max(1.0f, maxStepDegrees);
        float gcd = computeMouseGcd(mouseSensitivity);
        float yawDelta = Math.round(MathHelper.clamp(yawDiff, -maxStep, maxStep) / gcd) * gcd;
        float pitchDelta = Math.round(MathHelper.clamp(pitchDiff, -maxStep, maxStep) / gcd) * gcd;
        return new float[] { currentYaw + yawDelta, MathHelper.clamp(currentPitch + pitchDelta, -90.0f, 90.0f) };
    }

    public static float[] rotationsTo(Vec3d eyePos, Vec3d targetPos) {
        double dx = targetPos.x - eyePos.x;
        double dy = targetPos.y - eyePos.y;
        double dz = targetPos.z - eyePos.z;
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float pitch = (float) (-Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
        return new float[] { MathHelper.wrapDegrees(yaw), MathHelper.clamp(pitch, -90.0f, 90.0f) };
    }

    public static boolean isNearEdgeAtY(
            double playerX, int supportY, double playerZ, BridgeAxis axis,
            double edgeMargin, Predicate<BlockPos> isReplaceable
    ) {
        return isReplaceable.test(BlockPos.ofFloored(playerX, supportY, playerZ))
                || isReplaceable.test(BlockPos.ofFloored(
                        playerX + axis.travelX() * edgeMargin, supportY, playerZ + axis.travelZ() * edgeMargin
                ));
    }

    /**
     * Keep part of the footprint on a solid bridge tile until the next tile actually exists.
     * Unlike vanilla ledge clipping this also applies during a jump. Never change vertical motion.
     */
    public static Vec3d limitToSupport(double x, int floorY, double z, double halfWidth, Vec3d motion,
                                       Predicate<BlockPos> supportsFeet) {
        double distance = Math.max(Math.abs(motion.x), Math.abs(motion.z));
        if (distance < 1.0e-7) return motion;
        double reach = Math.min(0.20, halfWidth * 0.7);
        if (!supported(x, floorY, z, reach, supportsFeet)) {
            // Already hanging over the lip when enabled: leave room to walk back onto it.
            reach = Math.max(reach, halfWidth - 0.01);
        }
        int steps = Math.max(1, (int) Math.ceil(distance / 0.25));
        double safe = 0;
        for (int step = 1; step <= steps; step++) {
            double next = (double) step / steps;
            if (!supported(x + motion.x * next, floorY, z + motion.z * next, reach, supportsFeet)) {
                for (int i = 0; i < 8; i++) {
                    double mid = (safe + next) * 0.5;
                    if (supported(x + motion.x * mid, floorY, z + motion.z * mid, reach, supportsFeet)) {
                        safe = mid;
                    } else {
                        next = mid;
                    }
                }
                return new Vec3d(motion.x * safe, motion.y, motion.z * safe);
            }
            safe = next;
        }
        return motion;
    }

    private static boolean supported(double x, int y, double z, double reach, Predicate<BlockPos> supportsFeet) {
        int minX = MathHelper.floor(x - reach);
        int maxX = MathHelper.floor(x + reach);
        int minZ = MathHelper.floor(z - reach);
        int maxZ = MathHelper.floor(z + reach);
        for (int bx = minX; bx <= maxX; bx++) {
            for (int bz = minZ; bz <= maxZ; bz++) {
                if (supportsFeet.test(new BlockPos(bx, y, bz))) return true;
            }
        }
        return false;
    }

    /**
     * Only plan a side click once the eye is past the edge. If both grid lines were crossed in
     * the same tick, the diagonal cell has no adjacent support yet: first build its connector.
     */
    public static PlacementPlan planHorizontal(
            double x, int bridgeY, double z, BridgeAxis axis, Predicate<BlockPos> isReplaceable
    ) {
        BlockPos target = BlockPos.ofFloored(x, bridgeY, z);
        if (!isReplaceable.test(target)) {
            return null;
        }
        Direction xFace = axis.stepX() > 0 ? Direction.EAST : Direction.WEST;
        Direction zFace = axis.stepZ() > 0 ? Direction.SOUTH : Direction.NORTH;
        BlockPos behindX = target.offset(xFace.getOpposite());
        BlockPos behindZ = target.offset(zFace.getOpposite());
        if (axis.stepX() != 0 && !isReplaceable.test(behindX)) {
            return new PlacementPlan(behindX, xFace, target);
        }
        if (axis.stepZ() != 0 && !isReplaceable.test(behindZ)) {
            return new PlacementPlan(behindZ, zFace, target);
        }
        if (axis.diagonal()) {
            BlockPos corner = target.add(-axis.stepX(), 0, -axis.stepZ());
            if (!isReplaceable.test(corner)) {
                double dx = axis.stepX() > 0 ? x - target.getX() : target.getX() + 1 - x;
                double dz = axis.stepZ() > 0 ? z - target.getZ() : target.getZ() + 1 - z;
                return dx >= dz ? new PlacementPlan(corner, xFace, behindZ)
                        : new PlacementPlan(corner, zFace, behindX);
            }
        }
        return null;
    }

    /** Build out from takeoff in order, even after the player has flown past the first gap. */
    public static PlacementPlan planTelly(BlockPos origin, BridgeAxis axis, Vec3d eye, Predicate<BlockPos> isReplaceable) {
        if (axis.diagonal() || isReplaceable.test(origin)) {
            return null;
        }
        Direction face = axis.stepX() != 0
                ? (axis.stepX() > 0 ? Direction.EAST : Direction.WEST)
                : (axis.stepZ() > 0 ? Direction.SOUTH : Direction.NORTH);
        BlockPos support = origin;
        for (int i = 0; i < TELLY_SPAN; i++) {
            BlockPos target = support.offset(face);
            if (isReplaceable.test(target)) {
                PlacementPlan plan = new PlacementPlan(support, face, target);
                return hasExposedFace(plan, eye) ? plan : null;
            }
            support = target;
        }
        return null;
    }

    public static boolean clearTellyArc(BlockPos origin, BridgeAxis axis, Predicate<BlockPos> isReplaceable) {
        for (int i = 0; i <= TELLY_SPAN; i++) {
            BlockPos base = origin.add(i * axis.stepX(), 0, i * axis.stepZ());
            for (int dy = 1; dy <= 4; dy++) {
                if (!isReplaceable.test(base.up(dy))) return false;
            }
        }
        return true;
    }

    /** A two-block passage needs a starter ceiling; each new roof tile follows its floor. */
    public static PlacementPlan planAndromeda(
            double x, int bridgeY, double z, BridgeAxis axis, Predicate<BlockPos> isReplaceable
    ) {
        BlockPos floor = BlockPos.ofFloored(x, bridgeY, z);
        if (isReplaceable.test(floor)) {
            PlacementPlan plan = planHorizontal(x, bridgeY, z, axis, isReplaceable);
            return plan != null && !isReplaceable.test(plan.supportPos().up(ROOF_HEIGHT)) ? plan : null;
        }
        return planHorizontal(x, bridgeY + ROOF_HEIGHT, z, axis, isReplaceable);
    }

    public static boolean clearRise(BlockPos floor, Predicate<BlockPos> isReplaceable) {
        return isReplaceable.test(floor.up()) && isReplaceable.test(floor.up(2))
                && isReplaceable.test(floor.up(3)) && isReplaceable.test(floor.up(4));
    }

    /** A diagonal step is complete only after both grid lines, even on separate ticks. */
    public static boolean completesStep(BlockPos start, BlockPos target, BridgeAxis axis) {
        return (axis.stepX() == 0 || (target.getX() - start.getX()) * axis.stepX() >= 1)
                && (axis.stepZ() == 0 || (target.getZ() - start.getZ()) * axis.stepZ() >= 1);
    }

    public static PlacementPlan planRise(BlockPos support, double feetY, Predicate<BlockPos> isReplaceable) {
        if (feetY < support.getY() + 2.0 || isReplaceable.test(support) || !isReplaceable.test(support.up())) {
            return null;
        }
        return new PlacementPlan(support, Direction.UP, support.up());
    }

    /** Signed distance beyond the exposed side of a horizontal support. */
    public static double overhang(PlacementPlan plan, Vec3d eye) {
        Direction face = plan.face();
        double dx = eye.x - (plan.supportPos().getX() + 0.5);
        double dz = eye.z - (plan.supportPos().getZ() + 0.5);
        return dx * face.getOffsetX() + dz * face.getOffsetZ() - 0.5;
    }

    public static boolean hasExposedFace(PlacementPlan plan, Vec3d eye) {
        return overhang(plan, eye) >= 0.06;
    }

    /** Keep the strafe yaw fixed while pitching down to hit the side of the previous block. */
    public static float strafePitch(PlacementPlan plan, Vec3d eye, float yawOffset) {
        double reach = MathHelper.clamp(overhang(plan, eye), 0.06, 0.28) / Math.cos(Math.toRadians(yawOffset));
        return (float) Math.toDegrees(Math.atan2(eye.y - plan.supportPos().getY() - 0.5, reach));
    }

    /** Project onto the visible face, keeping a small inset from the neighbouring faces. */
    public static Vec3d aimPoint(PlacementPlan plan, Vec3d eye) {
        BlockPos pos = plan.supportPos();
        Direction face = plan.face();
        double x = MathHelper.clamp(eye.x, pos.getX() + 0.08, pos.getX() + 0.92);
        double z = MathHelper.clamp(eye.z, pos.getZ() + 0.08, pos.getZ() + 0.92);
        if (plan.upward()) {
            return new Vec3d(x, pos.getY() + 1.0, z);
        }
        if (face.getOffsetX() != 0) {
            x = pos.getX() + 0.5 + face.getOffsetX() * 0.5;
        } else {
            z = pos.getZ() + 0.5 + face.getOffsetZ() * 0.5;
        }
        return new Vec3d(x, pos.getY() + 0.55, z);
    }

    public static boolean isPathBlocked(
            double playerX, double playerY, double playerZ, BridgeAxis axis, Predicate<BlockPos> isReplaceable
    ) {
        BlockPos ahead = BlockPos.ofFloored(
                playerX + axis.travelX() * 0.72, playerY + 1.0e-4, playerZ + axis.travelZ() * 0.72
        );
        return !isReplaceable.test(ahead) || !isReplaceable.test(ahead.up());
    }

    public static boolean isValidBridgeBlock(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof BlockItem blockItem)) {
            return false;
        }
        Block block = blockItem.getBlock();
        if (block instanceof FallingBlock
                || block instanceof BlockWithEntity
                || block instanceof CraftingTableBlock
                || block instanceof TntBlock
                || block instanceof NoteBlock
                || block instanceof MagmaBlock
                || block instanceof IceBlock) {
            return false;
        }
        BlockState defaultState = block.getDefaultState();
        return Block.isShapeFullCube(defaultState.getCollisionShape(EmptyBlockView.INSTANCE, BlockPos.ORIGIN));
    }

    public static int findBestHotbarBlockSlot(PlayerInventory inventory, int currentSlot) {
        if (inventory == null) {
            return -1;
        }
        if (currentSlot >= 0 && currentSlot < 9 && isValidBridgeBlock(inventory.getStack(currentSlot))) {
            return currentSlot;
        }
        int bestSlot = -1;
        int bestCount = -1;
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (isValidBridgeBlock(stack) && stack.getCount() > bestCount) {
                bestCount = stack.getCount();
                bestSlot = slot;
            }
        }
        return bestSlot;
    }

    public static int countHotbarBlocks(PlayerInventory inventory) {
        if (inventory == null) {
            return 0;
        }
        int total = 0;
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (isValidBridgeBlock(stack)) {
                total += stack.getCount();
            }
        }
        return total;
    }
}
