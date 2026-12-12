package xyz.ravenbs.mixin.render;

import xyz.ravenbs.module.ModuleManager;
import xyz.ravenbs.module.impl.render.ChestESP;
import xyz.ravenbs.utility.ChamsVertexConsumerProvider;
import net.minecraft.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.ShulkerBoxBlockEntityRenderer;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ShulkerBoxBlockEntityRenderer.class)
public class MixinShulkerBoxBlockEntityRenderer {

    //? if <1.21.11 {
    @ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true)
    private VertexConsumerProvider modifyVertexConsumerProvider(VertexConsumerProvider vertexConsumerProvider, ShulkerBoxBlockEntity entity) {
        if (ModuleManager.chestESP != null && ModuleManager.chestESP.isEnabled()) {
            int style = (int) ChestESP.style.getInput(); // 0=Box, 1=Chams, 2=Both
            if (style == 1 || style == 2) {
                if (entity.getWorld() != null) {
                    // Shulkers have specific textures too, often colored.
                    // We rely on dynamic extraction or pass null.
                    Identifier atlasId = xyz.ravenbs.platform.IdentifierBridge.of("minecraft", "textures/atlas/shulker_boxes.png");
                    return new ChamsVertexConsumerProvider(vertexConsumerProvider, atlasId, true, true);
                }
            }
        }
        return vertexConsumerProvider;
    }
    //?} else {
    /*private static final ThreadLocal<Boolean> RAVENBS_WORLD_RENDER = ThreadLocal.withInitial(() -> false);

    @org.spongepowered.asm.mixin.injection.Inject(
            method = "render(Lnet/minecraft/client/render/block/entity/state/ShulkerBoxBlockEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/render/state/CameraRenderState;)V",
            at = @At("HEAD"))
    private void ravenbs$beginShulkerWorldRender(
            net.minecraft.client.render.block.entity.state.ShulkerBoxBlockEntityRenderState state,
            net.minecraft.client.util.math.MatrixStack matrices,
            net.minecraft.client.render.command.OrderedRenderCommandQueue queue,
            net.minecraft.client.render.state.CameraRenderState camera,
            org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        RAVENBS_WORLD_RENDER.set(true);
    }

    @org.spongepowered.asm.mixin.injection.Inject(
            method = "render(Lnet/minecraft/client/render/block/entity/state/ShulkerBoxBlockEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/render/state/CameraRenderState;)V",
            at = @At("RETURN"))
    private void ravenbs$endShulkerWorldRender(
            net.minecraft.client.render.block.entity.state.ShulkerBoxBlockEntityRenderState state,
            net.minecraft.client.util.math.MatrixStack matrices,
            net.minecraft.client.render.command.OrderedRenderCommandQueue queue,
            net.minecraft.client.render.state.CameraRenderState camera,
            org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        RAVENBS_WORLD_RENDER.set(false);
    }

    @org.spongepowered.asm.mixin.injection.Redirect(
            method = "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;IILnet/minecraft/util/math/Direction;FLnet/minecraft/client/render/command/ModelCommandRenderer$CrumblingOverlayCommand;Lnet/minecraft/client/util/SpriteIdentifier;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/RenderLayer;IIILnet/minecraft/client/texture/Sprite;ILnet/minecraft/client/render/command/ModelCommandRenderer$CrumblingOverlayCommand;)V"))
    private void ravenbs$submitShulkerChams(
            net.minecraft.client.render.command.OrderedRenderCommandQueue queue,
            net.minecraft.client.model.Model model,
            Object state,
            net.minecraft.client.util.math.MatrixStack matrices,
            net.minecraft.client.render.RenderLayer layer,
            int light, int overlay, int color,
            net.minecraft.client.texture.Sprite sprite,
            int tint,
            net.minecraft.client.render.command.ModelCommandRenderer.CrumblingOverlayCommand crumbling) {
        int style = (int) ChestESP.style.getInput();
        boolean enabled = RAVENBS_WORLD_RENDER.get()
                && ModuleManager.chestESP != null && ModuleManager.chestESP.isEnabled()
                && (style == 1 || style == 2);
        xyz.ravenbs.platform.render.ModernChamsCommandBridge.submitModel(
                queue, model, state, matrices, layer, light, overlay, color, sprite, tint, crumbling, enabled);
    }
    *///?}
}
