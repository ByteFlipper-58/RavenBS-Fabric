package xyz.ravenbs.platform.render;

//? if >=1.21.11 {
/*import net.minecraft.client.model.Model;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.command.ModelCommandRenderer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.math.MatrixStack;

public final class ModernChamsCommandBridge {
    private ModernChamsCommandBridge() {
    }

    public static <S> void submitModel(
            OrderedRenderCommandQueue queue,
            Model<? super S> model,
            S state,
            MatrixStack matrices,
            RenderLayer originalLayer,
            int light,
            int overlay,
            int color,
            Sprite sprite,
            int tint,
            ModelCommandRenderer.CrumblingOverlayCommand crumbling,
            boolean chamsEnabled) {
        queue.submitModel(model, state, matrices, originalLayer, light, overlay, color, sprite, tint, crumbling);
        if (chamsEnabled && sprite != null) {
            queue.submitModel(model, state, matrices,
                    xyz.ravenbs.utility.ChamsRenderLayer.getChamsLayerSolid(sprite.getAtlasId()),
                    light, overlay, color, sprite, tint, crumbling);
        }
    }
}
*///?}
