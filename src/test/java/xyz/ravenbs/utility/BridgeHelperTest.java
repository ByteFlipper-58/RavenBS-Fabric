package xyz.ravenbs.utility;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;
import xyz.ravenbs.module.ModuleId;
import xyz.ravenbs.module.setting.impl.BridgeModeSetting;
import xyz.ravenbs.module.setting.impl.BridgeModeSetting.Technique;
import xyz.ravenbs.utility.BridgeHelper.BridgeAxis;
import xyz.ravenbs.utility.BridgeHelper.DirectionMode;
import xyz.ravenbs.utility.BridgeHelper.PlacementPlan;
import xyz.ravenbs.utility.BridgeHelper.VerticalMode;

class BridgeHelperTest {
    @Test
    void variationIsOccasionalBoundedAndReturnsToTheConfiguredValues() {
        BridgeVariation variation = new BridgeVariation();
        Random random = new Random(11);
        int positive = 0, negative = 0, resting = 0, consecutive = 0;
        float previous = 22;
        for (int tick = 0; tick < 1200; tick++) {
            variation.tick(random);
            float pitch = variation.walkingPitch(22, false);
            assertTrue(Math.abs(pitch - previous) <= 1);
            assertTrue(Math.abs(pitch - 22) <= 3);
            assertTrue(Math.abs(variation.walkingPitch(82, true) - 82) <= 1);
            assertTrue(Math.abs(variation.turnSpeed(38) - 38) <= 3);
            assertTrue(Math.abs(variation.delay(35, true) - 35) <= 1);
            assertTrue(Math.abs(variation.delay(50, false) - 50) <= 3);
            assertTrue(variation.delay(50, true) <= 50);
            assertEquals(0, variation.delay(0, false));
            assertTrue(variation.edgeMargin(0.05) >= 0.05 && variation.edgeMargin(0.35) <= 0.35);
            if (pitch == 22) {
                resting++;
                consecutive = 0;
                assertEquals(38, variation.turnSpeed(38));
                assertEquals(35, variation.delay(35, true));
            } else {
                if (pitch > 22) positive++;
                else negative++;
                assertTrue(++consecutive < 10);
            }
            previous = pitch;
        }
        assertTrue(resting > 900 && positive > 0 && negative > 0);
        variation.reset();
        assertEquals(22, variation.walkingPitch(22, false));
    }

    @Test
    void jumpingAtTheLipWaitsForSupportAndResumesAfterPlacement() {
        BlockPos start = new BlockPos(-1, 63, 2);
        Set<BlockPos> solid = new HashSet<>(Set.of(start));
        Vec3d launch = new Vec3d(0.48, 0.42, 0);
        Vec3d clipped = BridgeHelper.limitToSupport(-0.1, 63, 2.5, 0.3, launch, solid::contains);
        assertEquals(launch.y, clipped.y);
        Vec3d eye = new Vec3d(-0.1, 65.62, 2.5).add(clipped);
        assertTrue(eye.x >= 0.06 && eye.x <= 0.20);
        BridgeAxis east = BridgeHelper.resolveAxis(-90, 0, DirectionMode.STRAIGHT);
        PlacementPlan support = BridgeHelper.planTelly(start, east, eye, p -> !solid.contains(p));
        assertNotNull(support);
        Vec3d falling = new Vec3d(0.26, -0.3, 0);
        Vec3d wait = BridgeHelper.limitToSupport(eye.x, 63, eye.z, 0.3, falling, solid::contains);
        assertTrue(eye.x + wait.x <= 0.20);
        assertEquals(falling.y, wait.y);
        solid.add(support.targetPos());
        assertEquals(falling, BridgeHelper.limitToSupport(eye.x, 63, eye.z, 0.3, falling, solid::contains));
    }

    @Test
    void diagonalBrakeAllowsBothClicksButCannotSkipTheGap() {
        Set<BlockPos> solid = new HashSet<>(Set.of(new BlockPos(0, 63, 0), new BlockPos(2, 63, 2)));
        BridgeAxis se = BridgeHelper.resolveAxis(-45, 0, DirectionMode.DIAGONAL);
        Vec3d moved = BridgeHelper.limitToSupport(0.9, 63, 0.9, 0.3, new Vec3d(1.5, 0, 1.5), solid::contains);
        double x = 0.9 + moved.x, z = 0.9 + moved.z;
        assertTrue(x <= 1.20 && z <= 1.20);
        for (int i = 0; i < 2; i++) {
            PlacementPlan plan = BridgeHelper.planHorizontal(x, 63, z, se, p -> !solid.contains(p));
            assertNotNull(plan);
            assertTrue(BridgeHelper.hasExposedFace(plan, new Vec3d(x, 65.27, z)));
            solid.add(plan.targetPos());
        }
        Vec3d walk = new Vec3d(0.17, 0, 0.17);
        assertEquals(walk, BridgeHelper.limitToSupport(x, 63, z, 0.3, walk, solid::contains));
    }

    @Test
    void switchingTechniquesPreservesNinjaProfileAndHidesIncompatibleControls() {
        com.google.gson.JsonObject profile = new com.google.gson.JsonObject();
        profile.addProperty("ninja_mode", 1);
        profile.addProperty("ninja_direction", 3);
        profile.addProperty("ninja_vertical", 2);
        BridgeModeSetting mode = new BridgeModeSetting();
        mode.loadProfile(profile);
        mode.direction.loadProfile(profile);
        mode.slope.loadProfile(profile);
        assertEquals(Technique.NINJA_FORWARD, mode.technique());
        for (Technique technique : new Technique[] { Technique.BREEZILY, Technique.MOONWALK, Technique.TELLY,
                Technique.GODBRIDGE, Technique.ANDROMEDA, Technique.JITTER }) {
            mode.cycle();
            assertEquals(technique, mode.technique());
            assertFalse(mode.direction.isVisible());
            assertFalse(mode.slope.isVisible());
            assertEquals(DirectionMode.STRAIGHT, mode.activeDirection());
            assertEquals(technique == Technique.JITTER ? VerticalMode.STAIRCASE : VerticalMode.FLAT, mode.activeSlope());
        }
        mode.cycle();
        assertEquals(Technique.NINJA, mode.technique());
        assertTrue(mode.direction.isVisible() && mode.slope.isVisible());
        assertEquals(DirectionMode.DIAG_LEFT, mode.activeDirection());
        assertEquals(VerticalMode.STAIRCASE, mode.activeSlope());
    }

    @Test
    void godBridgeKeepsTheLaneAndHitsTheSideWhileMovingAt45Degrees() {
        for (int yaw : new int[] { -90, 0, 90, 180 }) {
            BridgeAxis axis = BridgeHelper.resolveAxis(yaw, 78, DirectionMode.STRAIGHT);
            float angle = BridgeHelper.GODBRIDGE_ANGLE;
            double[] travel = BridgeHelper.movementVector(yaw + angle, -1, -1);
            assertEquals(axis.travelX(), travel[0], 1e-6);
            assertEquals(axis.travelZ(), travel[1], 1e-6);
            Vec3d eye = new Vec3d(0.5 + travel[0] * 0.74, 2.62, 0.5 + travel[1] * 0.74);
            PlacementPlan plan = BridgeHelper.planHorizontal(eye.x, 0, eye.z, axis, p -> !p.equals(BlockPos.ORIGIN));
            assertNotNull(plan);
            float pitch = BridgeHelper.strafePitch(plan, eye, angle);
            double y = eye.y - 0.24 * Math.sqrt(2) * Math.tan(Math.toRadians(pitch));
            assertTrue(y > 0 && y < 1);
        }
    }

    @Test
    void andromedaNeedsAStarterAndAlternatesFloorAndRoofWithTwoFreeBlocks() {
        BlockPos start = new BlockPos(-1, 63, 2);
        BridgeAxis east = BridgeHelper.resolveAxis(-90, 0, DirectionMode.STRAIGHT);
        Set<BlockPos> solid = new HashSet<>(Set.of(start));
        assertNull(BridgeHelper.planAndromeda(0.15, 63, 2.5, east, p -> !solid.contains(p)));
        solid.add(start.up(3));
        for (int i = 0; i < 4; i++) {
            BlockPos floor = start.east(i + 1);
            for (BlockPos target : new BlockPos[] { floor, floor.up(3) }) {
                PlacementPlan plan = BridgeHelper.planAndromeda(i + 0.15, 63, 2.5, east, p -> !solid.contains(p));
                assertNotNull(plan);
                assertEquals(target, plan.targetPos());
                assertTrue(solid.contains(plan.supportPos()));
                assertTrue(plan.matches(target.west(), Direction.EAST));
                solid.add(target);
            }
            assertNull(BridgeHelper.planAndromeda(i + 0.15, 63, 2.5, east, p -> !solid.contains(p)));
            assertFalse(solid.contains(floor.up()) || solid.contains(floor.up(2)));
        }
    }

    @Test
    void jitterRequiresHeadroomAndAnActualLandingBeforeStacking() {
        BlockPos floor = new BlockPos(0, 63, -1);
        Set<BlockPos> solid = new HashSet<>(Set.of(floor.up(4)));
        assertFalse(BridgeHelper.clearRise(floor, p -> !solid.contains(p)));
        solid.clear();
        assertTrue(BridgeHelper.clearRise(floor, p -> !solid.contains(p)));
        assertNull(BridgeHelper.planRise(floor, 65.14, p -> !solid.contains(p)));
        solid.add(floor);
        assertNull(BridgeHelper.planRise(floor, 64.75, p -> !solid.contains(p)));
        assertEquals(floor.up(), BridgeHelper.planRise(floor, 65.14, p -> !solid.contains(p)).targetPos());
    }

    @Test
    void strafesStayInsideOneBlockWithGroundMomentumOnEveryHeading() {
        for (int yaw : new int[] { 0, 90, 180, -90 }) {
            BridgeAxis axis = BridgeHelper.resolveAxis(yaw, 78, DirectionMode.STRAIGHT);
            for (boolean moonwalk : new boolean[] { false, true }) {
                double x = 0, z = 0, vx = 0, vz = 0;
                boolean right = false;
                int switches = 0;
                float facing = yaw + (moonwalk ? BridgeHelper.MOONWALK_ANGLE : 0);
                for (int tick = 0; tick < 160; tick++) {
                    double drift = BridgeHelper.signedLateralOffset(axis, 0, 0, x, z);
                    assertTrue(Math.abs(drift) < 0.4, "Drifted off the lane: " + drift);
                    boolean next = BridgeHelper.strafeRight(drift, vx * axis.travelZ() - vz * axis.travelX(), right, moonwalk);
                    if (next != right) switches++;
                    right = next;
                    double[] input = BridgeHelper.movementVector(facing, -1, right ? -1 : moonwalk ? 0 : 1);
                    vx += input[0] * 0.098;
                    vz += input[1] * 0.098;
                    x += vx;
                    z += vz;
                    vx *= 0.546;
                    vz *= 0.546;
                }
                assertTrue(switches > 10);
                assertTrue(x * axis.travelX() + z * axis.travelZ() > 20);
            }
        }
    }

    @Test
    void moonwalkPitchKeepsQuantizedRayOnTheSideBelowTheLip() {
        PlacementPlan plan = new PlacementPlan(BlockPos.ORIGIN, Direction.NORTH, BlockPos.ORIGIN.north());
        for (double distance : new double[] { 0.07, 0.16, 0.27 }) {
            Vec3d eye = new Vec3d(0.5, 2.62, -distance);
            float angle = BridgeHelper.MOONWALK_ANGLE;
            float pitch = BridgeHelper.strafePitch(plan, eye, angle);
            float[] turn = BridgeHelper.stepLegitRotation(angle, 82, angle, pitch, 38, 1);
            double y = eye.y - distance * Math.tan(Math.toRadians(turn[1])) / Math.cos(Math.toRadians(turn[0]));
            assertTrue(y > 0 && y < 1, "Missed the exposed face at y=" + y);
        }
    }

    @Test
    void tellyExtendsTheTakeoffEdgeInOrderInsteadOfSkippingAirborneGaps() {
        BlockPos start = new BlockPos(-1, 63, 2);
        BridgeAxis west = BridgeHelper.resolveAxis(90, 0, DirectionMode.STRAIGHT);
        Set<BlockPos> solid = new HashSet<>(Set.of(start));
        Vec3d eye = new Vec3d(-3.2, 66.5, 2.5);
        assertNull(BridgeHelper.planHorizontal(eye.x, 63, eye.z, west, p -> !solid.contains(p)));
        for (int i = 1; i <= 3; i++) {
            PlacementPlan plan = BridgeHelper.planTelly(start, west, eye, p -> !solid.contains(p));
            assertNotNull(plan);
            assertTrue(plan.matches(start.west(i - 1), Direction.WEST));
            assertEquals(start.west(i), plan.targetPos());
            solid.add(plan.targetPos());
        }
        assertNull(BridgeHelper.planTelly(start, west, eye, p -> !solid.contains(p)));
        assertTrue(BridgeHelper.clearTellyArc(start, west, p -> !solid.contains(p)));
        solid.add(start.west(2).up(4));
        assertFalse(BridgeHelper.clearTellyArc(start, west, p -> !solid.contains(p)));
        solid.remove(start);
        assertNull(BridgeHelper.planTelly(start, west, eye, p -> !solid.contains(p)));
    }

    @Test
    void forwardAndBackwardStancesReachTheSameDestination() {
        for (int yaw = -180; yaw < 180; yaw += 45) {
            BridgeAxis forward = BridgeHelper.resolveAxis(yaw, 0, DirectionMode.AUTO);
            BridgeAxis backward = BridgeHelper.resolveAxis(yaw + 180, 78, DirectionMode.AUTO);
            assertEquals(forward, backward);
            assertEquals(0, MathHelper.wrapDegrees(forward.travelYaw() - yaw), 1.0e-4);
            assertEquals(yaw % 90 != 0, forward.diagonal());
        }
    }

    @Test
    void snapFaceYawHandlesAutoStraightAndDiagonal() {
        assertEquals(45.0f, BridgeHelper.snapFaceYaw(42.0f, DirectionMode.AUTO));
        assertEquals(0.0f, BridgeHelper.snapFaceYaw(42.0f, DirectionMode.STRAIGHT));
        assertEquals(45.0f, BridgeHelper.snapFaceYaw(10.0f, DirectionMode.DIAGONAL));
        assertEquals(-45.0f, BridgeHelper.snapFaceYaw(-10.0f, DirectionMode.DIAGONAL));
        assertEquals(-135.0f, BridgeHelper.snapFaceYaw(-170.0f, DirectionMode.DIAGONAL));
        assertEquals(135.0f, BridgeHelper.snapFaceYaw(170.0f, DirectionMode.DIAGONAL));
        BridgeAxis left = BridgeHelper.resolveAxis(180, 0, DirectionMode.DIAG_LEFT);
        BridgeAxis right = BridgeHelper.resolveAxis(180, 0, DirectionMode.DIAG_RIGHT);
        assertTrue(left.travelX() < 0 && left.travelZ() < 0);
        assertTrue(right.travelX() > 0 && right.travelZ() < 0);
    }

    @Test
    void laneCenteringSteersBackTowardBridgeAxis() {
        BridgeAxis north = BridgeHelper.resolveAxis(0, 78, DirectionMode.STRAIGHT);
        assertEquals(-0.25, BridgeHelper.signedLateralOffset(north, 0.5, 0.5, 0.75, 0.5), 1.0e-4);
        float correctedYaw = BridgeHelper.computeCenteredFaceYaw(north, 0.5, 0.5, 0.75, 0.5, 10.0f);
        assertTrue(correctedYaw < 0.0f && correctedYaw >= -10.0f);
        BridgeAxis se = BridgeHelper.resolveAxis(135, 76, DirectionMode.DIAGONAL);
        assertEquals(135.0f, BridgeHelper.computeCenteredFaceYaw(se, 0.5, 0.5, 3.5, 3.5, 10.0f), 1.0e-3f);
    }

    @Test
    void movementVectorSupportsAngledNinjaBridging() {
        double[] angledNorth = BridgeHelper.movementVector(45.0f, -1.0f, -1.0f);
        assertEquals(0.0, angledNorth[0], 1.0e-4);
        assertEquals(-1.0, angledNorth[1], 1.0e-4);
        double[] straightNorth = BridgeHelper.movementVector(0.0f, -1.0f, 0.0f);
        assertEquals(0.0, straightNorth[0], 1.0e-4);
        assertEquals(-1.0, straightNorth[1], 1.0e-4);
    }

    @Test
    void stepLegitRotationRespectsSpeedCapWrapAndMouseGcd() {
        double sensitivity = 0.5;
        float gcd = BridgeHelper.computeMouseGcd(sensitivity);
        float[] stepped = BridgeHelper.stepLegitRotation(170.0f, 70.0f, -170.0f, 82.0f, 10.0f, sensitivity);
        float yawDelta = stepped[0] - 170.0f;
        float pitchDelta = stepped[1] - 70.0f;
        assertTrue(yawDelta > 0.0f && yawDelta <= 10.0f + gcd);
        assertTrue(pitchDelta > 0.0f && pitchDelta <= 10.0f + gcd);
        assertEquals(0.0f, Math.abs(yawDelta / gcd - Math.round(yawDelta / gcd)), 1.0e-3f);
        assertEquals(0.0f, Math.abs(pitchDelta / gcd - Math.round(pitchDelta / gcd)), 1.0e-3f);
        assertTrue(BridgeHelper.stepLegitRotation(0, 88, 0, 120, 30, sensitivity)[1] <= 90);
    }

    @Test
    void forwardApproachSneaksBeforeTurningAtNegativeCoordinates() {
        BlockPos start = new BlockPos(-11, 63, -6);
        BridgeAxis west = BridgeHelper.resolveAxis(90, 0, DirectionMode.STRAIGHT);
        assertFalse(BridgeHelper.isNearEdgeAtY(-10.5, 63, -5.5, west, 0.2, p -> !p.equals(start)));
        assertTrue(BridgeHelper.isNearEdgeAtY(-10.85, 63, -5.5, west, 0.2, p -> !p.equals(start)));
        assertNull(BridgeHelper.planHorizontal(-10.85, 63, -5.5, west, p -> !p.equals(start)));
        PlacementPlan plan = BridgeHelper.planHorizontal(-11.12, 63, -5.5, west, p -> !p.equals(start));
        assertNotNull(plan);
        assertTrue(plan.matches(start, Direction.WEST));
        assertFalse(plan.matches(start, Direction.UP));
        assertFalse(plan.matches(start.north(), Direction.WEST));
        assertEquals(new BlockPos(-12, 63, -6), plan.targetPos());
        Vec3d eye = new Vec3d(-11.12, 65.27, -5.5);
        assertFalse(BridgeHelper.hasExposedFace(plan, new Vec3d(-11.001, 65.27, -5.5)));
        assertTrue(BridgeHelper.hasExposedFace(plan, eye));
        float[] turn = BridgeHelper.rotationsTo(eye, BridgeHelper.aimPoint(plan, eye));
        assertEquals(west.faceYaw(), turn[0], 1.0e-4);
        assertTrue(turn[1] > 80 && turn[1] < 90);
    }

    @Test
    void simultaneousCrossingBuildsConnectorThenCornerInAllQuadrants() {
        for (int yaw : new int[] { -135, -45, 45, 135 }) {
            BridgeAxis axis = BridgeHelper.resolveAxis(yaw, 0, DirectionMode.DIAGONAL);
            BlockPos start = new BlockPos(-2, 63, 3);
            Set<BlockPos> solid = new HashSet<>(Set.of(start));
            double x = -1.5 + axis.stepX() * 0.65;
            double z = 3.5 + axis.stepZ() * 0.61;
            PlacementPlan connector = BridgeHelper.planHorizontal(x, 63, z, axis, p -> !solid.contains(p));
            assertNotNull(connector);
            assertEquals(start, connector.supportPos());
            assertEquals(start.add(axis.stepX(), 0, 0), connector.targetPos());
            assertFalse(BridgeHelper.completesStep(start, connector.targetPos(), axis));
            solid.add(connector.targetPos());
            PlacementPlan corner = BridgeHelper.planHorizontal(x, 63, z, axis, p -> !solid.contains(p));
            assertNotNull(corner);
            assertEquals(connector.targetPos(), corner.supportPos());
            assertEquals(start.add(axis.stepX(), 0, axis.stepZ()), corner.targetPos());
            assertTrue(BridgeHelper.completesStep(start, corner.targetPos(), axis));
            solid.add(corner.targetPos());
            assertNull(BridgeHelper.planHorizontal(x, 63, z, axis, p -> !solid.contains(p)));
        }
    }

    @Test
    void staggeredDiagonalCountsOneStepBeforeRising() {
        BridgeAxis se = BridgeHelper.resolveAxis(-45, 0, DirectionMode.DIAGONAL);
        BlockPos start = new BlockPos(0, 63, 0);
        Set<BlockPos> solid = new HashSet<>(Set.of(start));
        PlacementPlan first = BridgeHelper.planHorizontal(0.94, 63, 1.1, se, p -> !solid.contains(p));
        assertEquals(Direction.SOUTH, first.face());
        solid.add(first.targetPos());
        assertFalse(BridgeHelper.completesStep(start, first.targetPos(), se));
        PlacementPlan next = BridgeHelper.planHorizontal(1.1, 63, 1.25, se, p -> !solid.contains(p));
        assertEquals(Direction.EAST, next.face());
        assertTrue(BridgeHelper.completesStep(start, next.targetPos(), se));
        BlockPos landing = next.targetPos();
        assertNull(BridgeHelper.planRise(landing, 65.1, p -> !solid.contains(p)));
        solid.add(landing);
        assertNull(BridgeHelper.planRise(landing, 64.99, p -> !solid.contains(p)));
        PlacementPlan rise = BridgeHelper.planRise(landing, 65.1, p -> !solid.contains(p));
        assertTrue(rise.matches(landing, Direction.UP));
        assertEquals(new BlockPos(1, 64, 1), rise.targetPos());
        solid.add(rise.targetPos());
        assertNull(BridgeHelper.planRise(landing, 65.1, p -> !solid.contains(p)));
    }

    @Test
    void climbCadenceNeverRisesTwiceWithoutAdvancing() {
        for (VerticalMode mode : VerticalMode.values()) {
            assertFalse(mode.shouldClimb(true, 0));
        }
        assertFalse(VerticalMode.FLAT.shouldClimb(true, 10));
        assertFalse(VerticalMode.ON_JUMP.shouldClimb(false, 1));
        assertTrue(VerticalMode.ON_JUMP.shouldClimb(true, 1));
        assertTrue(VerticalMode.STAIRCASE.shouldClimb(false, 1));
        assertFalse(VerticalMode.GENTLE.shouldClimb(false, 1));
        assertTrue(VerticalMode.GENTLE.shouldClimb(false, 2));
    }

    @Test
    void obstacleDetectionChecksFeetAndHead() {
        BridgeAxis east = BridgeHelper.resolveAxis(-90, 0, DirectionMode.STRAIGHT);
        for (int y : new int[] { 64, 65 }) {
            BlockPos wall = new BlockPos(1, y, 0);
            assertTrue(BridgeHelper.isPathBlocked(0.5, 64, 0.5, east, p -> !p.equals(wall)));
        }
        assertFalse(BridgeHelper.isPathBlocked(0.5, 64, 0.5, east, p -> p.getY() > 63));
    }

    @Test
    void autoBridgeModuleIdIsStable() {
        assertEquals("ravenbs:autobridge", ModuleId.fromName("AutoBridge"));
    }

    @Test
    void modeSettingCyclesForwardAndBackward() {
        xyz.ravenbs.module.setting.impl.ModeSetting setting =
                new xyz.ravenbs.module.setting.impl.ModeSetting("Mode", new String[] { "A", "B", "C" }, 0);
        setting.cycleBack();
        assertEquals(2, setting.getInput());
        setting.cycle();
        assertEquals(0, setting.getInput());
        setting.cycle();
        assertEquals(1, setting.getInput());
    }
}
