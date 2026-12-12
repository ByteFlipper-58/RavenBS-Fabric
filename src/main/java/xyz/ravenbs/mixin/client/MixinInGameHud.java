package xyz.ravenbs.mixin.client;

import xyz.ravenbs.utility.NotificationManager;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public class MixinInGameHud {

    @Inject(method = "render", at = @At("RETURN"))
    private void onRender(
        DrawContext context,
        /*? >=1.21.11 {*//*net.minecraft.client.render.RenderTickCounter tickCounter*//*?} else {*/float tickDelta/*?}*/,
        CallbackInfo ci
    ) {
        NotificationManager.render(context);
    }
}
