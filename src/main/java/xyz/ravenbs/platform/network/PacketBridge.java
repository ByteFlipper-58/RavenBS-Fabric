package xyz.ravenbs.platform.network;

import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.ExplosionS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;
import net.minecraft.network.packet.s2c.play.PositionFlag;
import net.minecraft.util.math.Vec3d;
import xyz.ravenbs.mixin.accessor.AccessorEntityVelocityUpdateS2CPacket;
import xyz.ravenbs.mixin.accessor.AccessorExplosionS2CPacket;
import xyz.ravenbs.mixin.accessor.AccessorPlayerPositionLookS2CPacket;

/** Compatibility mutation of inbound movement packets used by Velocity and NoRotate. */
public final class PacketBridge {
    private PacketBridge() {
    }

    public static int getEntityId(EntityVelocityUpdateS2CPacket packet) {
        //? if >=1.21.11 {
        /*return packet.getEntityId();
        *///?} else {
        return packet.getId();
        //?}
    }

    public static void scaleVelocity(EntityVelocityUpdateS2CPacket packet, double horizontal, double vertical) {
        AccessorEntityVelocityUpdateS2CPacket accessor =
                (AccessorEntityVelocityUpdateS2CPacket) (Object) packet;
        //? if >=1.21.11 {
        /*Vec3d velocity = accessor.getVelocity();
        accessor.setVelocity(new Vec3d(velocity.x * horizontal, velocity.y * vertical, velocity.z * horizontal));
        *///?} else {
        accessor.setVelocityX((int) (accessor.getVelocityX() * horizontal));
        accessor.setVelocityY((int) (accessor.getVelocityY() * vertical));
        accessor.setVelocityZ((int) (accessor.getVelocityZ() * horizontal));
        //?}
    }

    public static void scaleExplosionKnockback(ExplosionS2CPacket packet, double horizontal, double vertical) {
        AccessorExplosionS2CPacket accessor = (AccessorExplosionS2CPacket) (Object) packet;
        //? if >=1.21.11 {
        /*java.util.Optional<Vec3d> knockback = accessor.getPlayerKnockback();
        accessor.setPlayerKnockback(knockback.map(value ->
                new Vec3d(value.x * horizontal, value.y * vertical, value.z * horizontal)));
        *///?} else {
        accessor.setPlayerVelocityX((float) (accessor.getPlayerVelocityX() * horizontal));
        accessor.setPlayerVelocityY((float) (accessor.getPlayerVelocityY() * vertical));
        accessor.setPlayerVelocityZ((float) (accessor.getPlayerVelocityZ() * horizontal));
        //?}
    }

    public static void preserveRotation(PlayerPositionLookS2CPacket packet, float playerYaw, float playerPitch) {
        AccessorPlayerPositionLookS2CPacket accessor =
                (AccessorPlayerPositionLookS2CPacket) (Object) packet;
        //? if >=1.21.11 {
        /*net.minecraft.entity.EntityPosition change = packet.change();
        float yaw = packet.relatives().contains(PositionFlag.X_ROT) ? 0.0f : playerYaw;
        float pitch = packet.relatives().contains(PositionFlag.Y_ROT) ? 0.0f : playerPitch;
        accessor.setChange(change.withRotation(yaw, pitch));
        *///?} else {
        float yaw = packet.getFlags().contains(PositionFlag.X_ROT) ? 0.0f : playerYaw;
        float pitch = packet.getFlags().contains(PositionFlag.Y_ROT) ? 0.0f : playerPitch;
        accessor.setYaw(yaw);
        accessor.setPitch(pitch);
        //?}
    }
}
