package xyz.ravenbs.platform.render;

import java.util.Objects;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;

/**
 * Version-neutral render data exposed to modules.
 *
 * <p>Fabric render callback types must not cross this boundary. Version adapters are responsible
 * for creating a frame from the callback API available in their Minecraft version.</p>
 */
public final class WorldRenderFrame {
    private final MatrixStack matrixStack;
    private final Camera camera;
    private final VertexConsumerProvider consumers;
    private final float tickDelta;

    public WorldRenderFrame(
            MatrixStack matrixStack,
            Camera camera,
            VertexConsumerProvider consumers,
            float tickDelta
    ) {
        this.matrixStack = Objects.requireNonNull(matrixStack, "matrixStack");
        this.camera = Objects.requireNonNull(camera, "camera");
        this.consumers = Objects.requireNonNull(consumers, "consumers");
        this.tickDelta = tickDelta;
    }

    public MatrixStack matrixStack() {
        return matrixStack;
    }

    public Camera camera() {
        return camera;
    }

    public VertexConsumerProvider consumers() {
        return consumers;
    }

    public float tickDelta() {
        return tickDelta;
    }
}
