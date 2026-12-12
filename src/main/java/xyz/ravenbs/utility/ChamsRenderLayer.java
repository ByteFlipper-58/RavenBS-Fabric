package xyz.ravenbs.utility;

import net.minecraft.client.render.RenderLayer;
import net.minecraft.util.Identifier;
import xyz.ravenbs.platform.IdentifierBridge;

//? if >=1.21.11 {
/*import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.render.RenderSetup;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class ChamsRenderLayer {
    private static final RenderPipeline ENTITY_THROUGH_WALLS = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.ENTITY_SNIPPET)
                    .withLocation(IdentifierBridge.of("ravenbs", "entity_through_walls"))
                    .withShaderDefine("ALPHA_CUTOUT", 0.1f)
                    .withShaderDefine("PER_FACE_LIGHTING")
                    .withSampler("Sampler1")
                    .withCull(true)
                    .withoutBlend()
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withDepthWrite(false)
                    .build()
    );
    private static final Map<Identifier, RenderLayer> ENTITY_LAYERS = new ConcurrentHashMap<>();

    private ChamsRenderLayer() {
    }

    public static RenderLayer getChamsLayerSolid(Identifier texture) {
        return getChamsLayerEntity(texture);
    }

    public static RenderLayer getChamsLayerEntity(Identifier texture) {
        return ENTITY_LAYERS.computeIfAbsent(texture, id -> RenderLayer.of(
                "ravenbs_chams_" + id,
                RenderSetup.builder(ENTITY_THROUGH_WALLS)
                        .texture("Sampler0", id)
                        .useLightmap()
                        .useOverlay()
                        .expectedBufferSize(1536)
                        .build()
        ));
    }
}
*///?} else {
import net.minecraft.client.render.RenderPhase;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;

/** Custom RenderLayer for Chams effect (render through walls). */
public class ChamsRenderLayer extends RenderLayer {
    public ChamsRenderLayer(String name, VertexFormat vertexFormat, VertexFormat.DrawMode drawMode,
                            int expectedBufferSize, boolean hasCrumbling, boolean translucent,
                            Runnable startAction, Runnable endAction) {
        super(name, vertexFormat, drawMode, expectedBufferSize, hasCrumbling, translucent, startAction, endAction);
    }

    public static RenderLayer getChamsLayerSolid(Identifier texture) {
        return RenderLayer.of(
                "chams_solid",
                VertexFormats.POSITION_COLOR_TEXTURE_OVERLAY_LIGHT_NORMAL,
                VertexFormat.DrawMode.QUADS,
                1536,
                true,
                false,
                RenderLayer.MultiPhaseParameters.builder()
                        .program(RenderPhase.ENTITY_SOLID_PROGRAM)
                        .texture(new RenderPhase.Texture(texture, false, false))
                        .transparency(RenderPhase.NO_TRANSPARENCY)
                        .cull(RenderPhase.DISABLE_CULLING)
                        .lightmap(RenderPhase.ENABLE_LIGHTMAP)
                        .overlay(RenderPhase.ENABLE_OVERLAY_COLOR)
                        .depthTest(RenderPhase.LEQUAL_DEPTH_TEST)
                        .layering(POLYGON_OFFSET_LAYERING)
                        .writeMaskState(RenderPhase.ALL_MASK)
                        .build(false)
        );
    }

    public static RenderLayer getChamsLayerEntity(Identifier texture) {
        return RenderLayer.of(
                "chams_entity",
                VertexFormats.POSITION_COLOR_TEXTURE_OVERLAY_LIGHT_NORMAL,
                VertexFormat.DrawMode.QUADS,
                1536,
                true,
                false,
                RenderLayer.MultiPhaseParameters.builder()
                        .program(RenderPhase.ENTITY_TRANSLUCENT_PROGRAM)
                        .texture(new RenderPhase.Texture(texture, false, false))
                        .transparency(RenderPhase.TRANSLUCENT_TRANSPARENCY)
                        .cull(RenderPhase.ENABLE_CULLING)
                        .lightmap(RenderPhase.ENABLE_LIGHTMAP)
                        .overlay(RenderPhase.ENABLE_OVERLAY_COLOR)
                        .depthTest(RenderPhase.ALWAYS_DEPTH_TEST)
                        .writeMaskState(RenderPhase.COLOR_MASK)
                        .build(false)
        );
    }

    private static final RenderLayer.Layering POLYGON_OFFSET_LAYERING = new RenderLayer.Layering(
            "polygon_offset_layering",
            () -> org.lwjgl.opengl.GL11.glDepthRange(0.0, 0.01),
            () -> org.lwjgl.opengl.GL11.glDepthRange(0.0, 1.0)
    );
}
//?}
