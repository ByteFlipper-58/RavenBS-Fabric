package xyz.ravenbs.mixin.render;

import xyz.ravenbs.module.ModuleManager;
import xyz.ravenbs.module.impl.render.BedESP;
import xyz.ravenbs.utility.ChamsVertexConsumerProvider;
import net.minecraft.block.entity.BedBlockEntity;
import net.minecraft.client.render.TexturedRenderLayers;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BedBlockEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(BedBlockEntityRenderer.class)
public class MixinBedBlockEntityRenderer {

    //? if <1.21.11 {
    @ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true)
    private VertexConsumerProvider modifyVertexConsumerProvider(VertexConsumerProvider vertexConsumerProvider, BedBlockEntity entity) {
        if (ModuleManager.bedESP != null && ModuleManager.bedESP.isEnabled()) {
            int style = (int) BedESP.style.getInput(); // 0=Box, 1=Chams, 2=Both
            if (style == 1 || style == 2) {
                // Fix: Don't render Chams for items in hand/inventory (world is null)
                if (entity.getWorld() != null) {
                    // Fix: Use the Bed Atlas texture, as bed models use atlas UVs.
                    Identifier atlasId = xyz.ravenbs.platform.IdentifierBridge.of("minecraft", "textures/atlas/beds.png");
                    return new ChamsVertexConsumerProvider(vertexConsumerProvider, atlasId, true, true);
                }
            }
        }
        return vertexConsumerProvider;
    }
    //?} else {
    /*private static final ThreadLocal<Boolean> RAVENBS_WORLD_RENDER = ThreadLocal.withInitial(() -> false);

    @org.spongepowered.asm.mixin.injection.Inject(
            method = "render(Lnet/minecraft/client/render/block/entity/state/BedBlockEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/render/state/CameraRenderState;)V",
            at = @At("HEAD"))
    private void ravenbs$beginBedWorldRender(
            net.minecraft.client.render.block.entity.state.BedBlockEntityRenderState state,
            net.minecraft.client.util.math.MatrixStack matrices,
            net.minecraft.client.render.command.OrderedRenderCommandQueue queue,
            net.minecraft.client.render.state.CameraRenderState camera,
            org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        RAVENBS_WORLD_RENDER.set(true);
    }

    @org.spongepowered.asm.mixin.injection.Inject(
            method = "render(Lnet/minecraft/client/render/block/entity/state/BedBlockEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/render/state/CameraRenderState;)V",
            at = @At("RETURN"))
    private void ravenbs$endBedWorldRender(
            net.minecraft.client.render.block.entity.state.BedBlockEntityRenderState state,
            net.minecraft.client.util.math.MatrixStack matrices,
            net.minecraft.client.render.command.OrderedRenderCommandQueue queue,
            net.minecraft.client.render.state.CameraRenderState camera,
            org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        RAVENBS_WORLD_RENDER.set(false);
    }

    @org.spongepowered.asm.mixin.injection.Redirect(
            method = "renderPart",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/RenderLayer;IIILnet/minecraft/client/texture/Sprite;ILnet/minecraft/client/render/command/ModelCommandRenderer$CrumblingOverlayCommand;)V"))
    private void ravenbs$submitBedChams(
            net.minecraft.client.render.command.OrderedRenderCommandQueue queue,
            net.minecraft.client.model.Model model,
            Object state,
            net.minecraft.client.util.math.MatrixStack matrices,
            net.minecraft.client.render.RenderLayer layer,
            int light, int overlay, int color,
            net.minecraft.client.texture.Sprite sprite,
            int tint,
            net.minecraft.client.render.command.ModelCommandRenderer.CrumblingOverlayCommand crumbling) {
        int style = (int) BedESP.style.getInput();
        boolean enabled = RAVENBS_WORLD_RENDER.get()
                && ModuleManager.bedESP != null && ModuleManager.bedESP.isEnabled()
                && (style == 1 || style == 2);
        xyz.ravenbs.platform.render.ModernChamsCommandBridge.submitModel(
                queue, model, state, matrices, layer, light, overlay, color, sprite, tint, crumbling, enabled);
    }
    *///?}
}
