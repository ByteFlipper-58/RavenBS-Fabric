package xyz.ravenbs.mixin.render;

import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import xyz.ravenbs.module.ModuleManager;
import xyz.ravenbs.module.impl.render.Chams;

//? if >=1.21.11 {
/*import net.minecraft.client.render.command.ModelCommandRenderer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class MixinLivingEntityRenderer<
        T extends LivingEntity,
        S extends LivingEntityRenderState,
        M extends EntityModel<? super S>> {
    @Shadow public abstract M getModel();
    @Shadow public abstract Identifier getTexture(S state);
    @Shadow protected abstract int getMixColor(S state);

    @Inject(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/util/math/MatrixStack;pop()V",
                    shift = At.Shift.BEFORE
            )
    )
    private void renderChamsPass(S state, MatrixStack matrices, OrderedRenderCommandQueue queue,
                                 CameraRenderState cameraState, CallbackInfo ci) {
        if (!(state instanceof PlayerEntityRenderState playerState)) {
            return;
        }
        if (ModuleManager.chams == null || !ModuleManager.chams.isEnabled()
                || Chams.ignoreDepth == null || !Chams.ignoreDepth.isToggled()) {
            return;
        }
        net.minecraft.client.MinecraftClient client = net.minecraft.client.MinecraftClient.getInstance();
        if (client.player != null && playerState.id == client.player.getId()) {
            return;
        }

        queue.submitModel(
                getModel(), state, matrices,
                xyz.ravenbs.utility.ChamsRenderLayer.getChamsLayerEntity(getTexture(state)),
                state.light,
                LivingEntityRenderer.getOverlay(state, 0.0f),
                getMixColor(state),
                (ModelCommandRenderer.CrumblingOverlayCommand) null
        );
    }
}
*///?} else {
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LivingEntityRenderer.class)
public abstract class MixinLivingEntityRenderer<T extends LivingEntity, M extends EntityModel<T>> {
    @SuppressWarnings("unchecked")
    @ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true)
    private VertexConsumerProvider modifyVertexConsumerProvider(VertexConsumerProvider vertexConsumerProvider,
                                                                 T livingEntity) {
        if (ModuleManager.chams != null && ModuleManager.chams.isEnabled()
                && livingEntity instanceof PlayerEntity
                && livingEntity != net.minecraft.client.MinecraftClient.getInstance().player
                && Chams.ignoreDepth != null && Chams.ignoreDepth.isToggled()) {
            return new xyz.ravenbs.utility.ChamsVertexConsumerProvider(
                    vertexConsumerProvider,
                    ((net.minecraft.client.render.entity.EntityRenderer<T>) (Object) this).getTexture(livingEntity),
                    true,
                    false
            );
        }
        return vertexConsumerProvider;
    }
}
//?}
