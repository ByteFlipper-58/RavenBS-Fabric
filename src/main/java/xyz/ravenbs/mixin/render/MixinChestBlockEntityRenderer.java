package xyz.ravenbs.mixin.render;

import xyz.ravenbs.module.ModuleManager;
import xyz.ravenbs.module.impl.render.ChestESP;
import xyz.ravenbs.utility.ChamsVertexConsumerProvider;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.ChestBlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ChestBlockEntityRenderer.class)
public class MixinChestBlockEntityRenderer<T extends BlockEntity> {

    //? if <1.21.11 {
    @ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true)
    private VertexConsumerProvider modifyVertexConsumerProvider(VertexConsumerProvider vertexConsumerProvider, T entity) {
        if (ModuleManager.chestESP != null && ModuleManager.chestESP.isEnabled()) {
            int style = (int) ChestESP.style.getInput();
            if (style == 1 || style == 2) {
                 if (entity.getWorld() != null) {
                    // Use Chest Atlas
                    Identifier atlasId = xyz.ravenbs.platform.IdentifierBridge.of("minecraft", "textures/atlas/chest.png");
                    return new ChamsVertexConsumerProvider(vertexConsumerProvider, atlasId, true, true);
                }
            }
        }
        return vertexConsumerProvider;
    }
    //?} else {
    /*@org.spongepowered.asm.mixin.injection.Redirect(
            method = "render(Lnet/minecraft/client/render/block/entity/state/ChestBlockEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/render/state/CameraRenderState;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/RenderLayer;IIILnet/minecraft/client/texture/Sprite;ILnet/minecraft/client/render/command/ModelCommandRenderer$CrumblingOverlayCommand;)V"))
    private void ravenbs$submitChestChams(
            net.minecraft.client.render.command.OrderedRenderCommandQueue queue,
            net.minecraft.client.model.Model model,
            Object state,
            net.minecraft.client.util.math.MatrixStack matrices,
            net.minecraft.client.render.RenderLayer layer,
            int light, int overlay, int color,
            net.minecraft.client.texture.Sprite sprite,
            int tint,
            net.minecraft.client.render.command.ModelCommandRenderer.CrumblingOverlayCommand crumbling) {
        boolean enabled = ModuleManager.chestESP != null && ModuleManager.chestESP.isEnabled()
                && ((int) ChestESP.style.getInput() == 1 || (int) ChestESP.style.getInput() == 2);
        xyz.ravenbs.platform.render.ModernChamsCommandBridge.submitModel(
                queue, model, state, matrices, layer, light, overlay, color, sprite, tint, crumbling, enabled);
    }
    *///?}
}
