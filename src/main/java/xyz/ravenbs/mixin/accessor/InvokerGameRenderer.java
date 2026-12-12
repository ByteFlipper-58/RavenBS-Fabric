package xyz.ravenbs.mixin.accessor;

import net.minecraft.client.render.GameRenderer;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(GameRenderer.class)
public interface InvokerGameRenderer {
    //? if >=1.21.11 {
    /*@Invoker("setPostProcessor")
    void invokeSetPostProcessor(Identifier id);
    *///?} else {
    @Invoker("loadPostProcessor")
    void invokeLoadPostProcessor(Identifier id);
    //?}
}
