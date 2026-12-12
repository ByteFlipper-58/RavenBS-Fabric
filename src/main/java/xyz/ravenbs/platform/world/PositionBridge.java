package xyz.ravenbs.platform.world;

import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;

/** Compatibility access to entity and camera positions. */
public final class PositionBridge {
    private PositionBridge() {
    }

    public static Vec3d entity(Entity entity) {
        //? if >=1.21.11 {
        /*return entity.getEntityPos();
        *///?} else {
        return entity.getPos();
        //?}
    }

    public static Vec3d camera(Camera camera) {
        //? if >=1.21.11 {
        /*return camera.getCameraPos();
        *///?} else {
        return camera.getPos();
        //?}
    }

    public static Vec3d lastRenderPosition(Entity entity) {
        //? if >=1.21.11 {
        /*return entity.getLastRenderPos();
        *///?} else {
        return new Vec3d(entity.prevX, entity.prevY, entity.prevZ);
        //?}
    }
}
