package xyz.ravenbs.platform.render;

//? if >=1.21.11 {
/*import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
*///?} else {
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
//?}
import xyz.ravenbs.module.ModuleManager;
import xyz.ravenbs.utility.ChamsRenderer;

/** Registers the world-render callback for the active Minecraft/Fabric target. */
public final class WorldRenderBridge {
    private static boolean registered;

    private WorldRenderBridge() {
    }

    public static synchronized void register() {
        if (registered) {
            return;
        }
        registered = true;

        //? if >=1.21.11 {
        /*WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            MinecraftClient client = MinecraftClient.getInstance();
            dispatch(new WorldRenderFrame(
                    context.matrices(),
                    client.gameRenderer.getCamera(),
                    context.consumers(),
                    client.getRenderTickCounter().getTickProgress(false)
            ));
        });
        *///?} else {
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            WorldRenderFrame frame = new WorldRenderFrame(
                    context.matrixStack(),
                    context.camera(),
                    context.consumers(),
                    context.tickDelta()
            );
            dispatch(frame);
        });
        //?}
    }

    private static void dispatch(WorldRenderFrame frame) {
        ModuleManager.onRenderWorld(frame);
        ChamsRenderer.renderChams(frame);
    }
}
