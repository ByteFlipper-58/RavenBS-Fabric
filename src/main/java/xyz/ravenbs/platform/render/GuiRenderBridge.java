package xyz.ravenbs.platform.render;

import net.minecraft.client.gui.DrawContext;

/** Compatibility operations for GUI drawing and matrix stacks. */
public final class GuiRenderBridge {
    private GuiRenderBridge() {
    }

    public static void drawBorder(DrawContext context, int x, int y, int width, int height, int color) {
        //? if >=1.21.11 {
        /*context.drawStrokedRectangle(x, y, width, height, color);
        *///?} else {
        context.drawBorder(x, y, width, height, color);
        //?}
    }

    public static void enableScissor(DrawContext context, int x, int y, int width, int height) {
        //? if >=1.21.11 {
        /*context.enableScissor(x, y, x + width, y + height);
        *///?} else {
        int scaleFactor = (int) net.minecraft.client.MinecraftClient.getInstance().getWindow().getScaleFactor();
        int windowHeight = net.minecraft.client.MinecraftClient.getInstance().getWindow().getFramebufferHeight();
        com.mojang.blaze3d.systems.RenderSystem.enableScissor(
                x * scaleFactor,
                windowHeight - (y + height) * scaleFactor,
                width * scaleFactor,
                height * scaleFactor
        );
        //?}
    }

    public static void disableScissor(DrawContext context) {
        //? if >=1.21.11 {
        /*context.disableScissor();
        *///?} else {
        com.mojang.blaze3d.systems.RenderSystem.disableScissor();
        //?}
    }

    public static void push(DrawContext context) {
        //? if >=1.21.11 {
        /*context.getMatrices().pushMatrix();
        *///?} else {
        context.getMatrices().push();
        //?}
    }

    public static void pop(DrawContext context) {
        //? if >=1.21.11 {
        /*context.getMatrices().popMatrix();
        *///?} else {
        context.getMatrices().pop();
        //?}
    }

    public static void translate(DrawContext context, float x, float y) {
        //? if >=1.21.11 {
        /*context.getMatrices().translate(x, y);
        *///?} else {
        context.getMatrices().translate(x, y, 0.0f);
        //?}
    }

    public static void scale(DrawContext context, float x, float y) {
        //? if >=1.21.11 {
        /*context.getMatrices().scale(x, y);
        *///?} else {
        context.getMatrices().scale(x, y, 1.0f);
        //?}
    }

    public static void rotate(DrawContext context, float degrees) {
        //? if >=1.21.11 {
        /*context.getMatrices().rotate((float) Math.toRadians(degrees));
        *///?} else {
        context.getMatrices().multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Z.rotationDegrees(degrees));
        //?}
    }
}
