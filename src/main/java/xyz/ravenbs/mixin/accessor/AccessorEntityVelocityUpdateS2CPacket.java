package xyz.ravenbs.mixin.accessor;

import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.Mutable;

@Mixin(EntityVelocityUpdateS2CPacket.class)
public interface AccessorEntityVelocityUpdateS2CPacket {
    //? if >=1.21.11 {
    /*@Mutable
    @Accessor("velocity")
    void setVelocity(net.minecraft.util.math.Vec3d velocity);

    @Accessor("velocity")
    net.minecraft.util.math.Vec3d getVelocity();
    *///?} else {
    @Accessor("velocityX")
    void setVelocityX(int velocityX);

    @Accessor("velocityY")
    void setVelocityY(int velocityY);

    @Accessor("velocityZ")
    void setVelocityZ(int velocityZ);
    
    @Accessor("velocityX")
    int getVelocityX();

    @Accessor("velocityY")
    int getVelocityY();

    @Accessor("velocityZ")
    int getVelocityZ();
    //?}
}
