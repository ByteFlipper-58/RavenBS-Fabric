package xyz.ravenbs.mixin.client;

import xyz.ravenbs.module.ModuleManager;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(/*? >=1.21.11 {*//*RenderTickCounter.Dynamic.class*//*?} else {*/RenderTickCounter.class/*?}*/)
public class MixinRenderTickCounter {
    @Shadow @Final private float tickTime;

    // 1.20.1 declares tickTime on RenderTickCounter itself; 1.21.11 moved it to the
    // Dynamic implementation, so both the field owner and the redirect receiver differ.
    @Redirect(
            method = "beginRenderTick(J)I",
            at = @At(
                    value = "FIELD",
                    target = /*? >=1.21.11 {*//*"Lnet/minecraft/client/render/RenderTickCounter$Dynamic;tickTime:F"*//*?} else {*/"Lnet/minecraft/client/render/RenderTickCounter;tickTime:F"/*?}*/
            )
    )
    private float ravenbs$scaleTickTime(/*? >=1.21.11 {*//*RenderTickCounter.Dynamic instance*//*?} else {*/RenderTickCounter instance/*?}*/) {
        float effectiveTickTime = this.tickTime;
        if (ModuleManager.timer != null && ModuleManager.timer.isEnabled()) {
            float speed = (float) xyz.ravenbs.module.impl.movement.Timer.speed.getInput();
            if (speed > 0.0f) {
                effectiveTickTime /= speed;
            }
        }
        return Math.max(0.001f, effectiveTickTime);
    }
}
