package xyz.ravenbs.platform.render;

//? if >=1.21.11 {
/*import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import xyz.ravenbs.platform.IdentifierBridge;

public final class ModernLineRenderer {
    private static final RenderPipeline XRAY_LINES_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.RENDERTYPE_LINES_SNIPPET)
                    .withLocation(IdentifierBridge.of("ravenbs", "lines_through_walls"))
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withDepthWrite(false)
                    .build()
    );
    private static final RenderLayer XRAY_LINES = RenderLayer.of(
            "ravenbs_lines_through_walls",
            RenderSetup.builder(XRAY_LINES_PIPELINE)
                    .translucent()
                    .expectedBufferSize(1536)
                    .build()
    );

    private ModernLineRenderer() {
    }

    public static void drawBox(WorldRenderFrame frame, Box box, float r, float g, float b, float a) {
        VertexConsumer buffer = frame.consumers().getBuffer(XRAY_LINES);
        MatrixStack.Entry matrix = frame.matrixStack().peek();

        segment(buffer, matrix, box.minX, box.minY, box.minZ, box.maxX, box.minY, box.minZ, r, g, b, a);
        segment(buffer, matrix, box.maxX, box.minY, box.minZ, box.maxX, box.minY, box.maxZ, r, g, b, a);
        segment(buffer, matrix, box.maxX, box.minY, box.maxZ, box.minX, box.minY, box.maxZ, r, g, b, a);
        segment(buffer, matrix, box.minX, box.minY, box.maxZ, box.minX, box.minY, box.minZ, r, g, b, a);

        segment(buffer, matrix, box.minX, box.maxY, box.minZ, box.maxX, box.maxY, box.minZ, r, g, b, a);
        segment(buffer, matrix, box.maxX, box.maxY, box.minZ, box.maxX, box.maxY, box.maxZ, r, g, b, a);
        segment(buffer, matrix, box.maxX, box.maxY, box.maxZ, box.minX, box.maxY, box.maxZ, r, g, b, a);
        segment(buffer, matrix, box.minX, box.maxY, box.maxZ, box.minX, box.maxY, box.minZ, r, g, b, a);

        segment(buffer, matrix, box.minX, box.minY, box.minZ, box.minX, box.maxY, box.minZ, r, g, b, a);
        segment(buffer, matrix, box.maxX, box.minY, box.minZ, box.maxX, box.maxY, box.minZ, r, g, b, a);
        segment(buffer, matrix, box.maxX, box.minY, box.maxZ, box.maxX, box.maxY, box.maxZ, r, g, b, a);
        segment(buffer, matrix, box.minX, box.minY, box.maxZ, box.minX, box.maxY, box.maxZ, r, g, b, a);
    }

    public static void drawSegment(WorldRenderFrame frame, Vec3d start, Vec3d end,
                                   float r, float g, float b, float a) {
        segment(frame.consumers().getBuffer(XRAY_LINES), frame.matrixStack().peek(),
                start.x, start.y, start.z, end.x, end.y, end.z, r, g, b, a);
    }

    private static void segment(VertexConsumer buffer, MatrixStack.Entry matrix,
                                double x1, double y1, double z1, double x2, double y2, double z2,
                                float r, float g, float b, float a) {
        float nx = (float) (x2 - x1);
        float ny = (float) (y2 - y1);
        float nz = (float) (z2 - z1);
        float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (length > 0.0f) {
            nx /= length;
            ny /= length;
            nz /= length;
        }
        buffer.vertex(matrix, (float) x1, (float) y1, (float) z1)
                .color(r, g, b, a).normal(matrix, nx, ny, nz).lineWidth(2.0f);
        buffer.vertex(matrix, (float) x2, (float) y2, (float) z2)
                .color(r, g, b, a).normal(matrix, nx, ny, nz).lineWidth(2.0f);
    }
}
*///?}
