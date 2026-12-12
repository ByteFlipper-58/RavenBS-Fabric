package xyz.ravenbs.platform.render;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.util.Identifier;

/** Compatibility rendering for player skin faces. */
public final class PlayerSkinBridge {
    private PlayerSkinBridge() {
    }

    public static void drawHead(DrawContext context, PlayerListEntry entry, int x, int y, int size) {
        if (entry == null) {
            return;
        }
        //? if >=1.21.11 {
        /*Identifier texture = entry.getSkinTextures().body().texturePath();
        context.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED, texture,
                x, y, 8.0f, 8.0f, size, size, 8, 8, 64, 64);
        *///?} else {
        Identifier texture = entry.getSkinTexture();
        context.drawTexture(texture, x, y, size, size, 8, 8, 8, 8, 64, 64);
        //?}
    }
}
