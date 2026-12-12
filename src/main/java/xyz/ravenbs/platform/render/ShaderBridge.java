package xyz.ravenbs.platform.render;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;
import xyz.ravenbs.mixin.accessor.InvokerGameRenderer;

/** Compatibility lifecycle for Minecraft post-processing effects. */
public final class ShaderBridge {
    private ShaderBridge() {
    }

    public static void clear(GameRenderer renderer) {
        //? if >=1.21.11 {
        /*renderer.clearPostProcessor();
        *///?} else {
        renderer.disablePostProcessor();
        //?}
    }

    /**
     * Identifier the version-specific entry point expects. 1.20.1 loads the effect straight from
     * its resource path, while 1.21.11 keys cached pipelines by the trimmed id
     * ({@code minecraft:blur}) because the resource finder adds the directory and extension.
     */
    private static Identifier effectId(String shaderName) {
        //? if >=1.21.11 {
        /*return xyz.ravenbs.platform.IdentifierBridge.of("minecraft", shaderName);
        *///?} else {
        return xyz.ravenbs.platform.IdentifierBridge.of("minecraft", "shaders/post/" + shaderName + ".json");
        //?}
    }

    /** Resource backing the effect, used to fail fast before the renderer sees an unknown id. */
    private static Identifier resourcePath(String shaderName) {
        //? if >=1.21.11 {
        /*return xyz.ravenbs.platform.IdentifierBridge.of("minecraft", "post_effect/" + shaderName + ".json");
        *///?} else {
        return xyz.ravenbs.platform.IdentifierBridge.of("minecraft", "shaders/post/" + shaderName + ".json");
        //?}
    }

    public static boolean isAvailable(String shaderName) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) {
            return false;
        }
        ResourceManager resources = client.getResourceManager();
        return resources != null && resources.getResource(resourcePath(shaderName)).isPresent();
    }

    public static void load(GameRenderer renderer, String shaderName) {
        // On 1.21.11 an unknown post effect is not a recoverable error: the lookup happens inside the
        // render loop and routes through MinecraftClient's shader reload failure handler, which calls
        // printCrashReport on a default resource pack profile. Validate before the renderer sees it.
        if (!isAvailable(shaderName)) {
            throw new IllegalStateException("Post effect is not present in the loaded resources: " + shaderName);
        }

        //? if >=1.21.11 {
        /*((InvokerGameRenderer) renderer).invokeSetPostProcessor(effectId(shaderName));
        *///?} else {
        ((InvokerGameRenderer) renderer).invokeLoadPostProcessor(effectId(shaderName));
        //?}
    }
}
