package xyz.ravenbs.platform.input;

import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

/** Compatibility helpers for keyboard and mouse APIs that changed in 1.21.9+. */
public final class InputBridge {
    private InputBridge() {
    }

    public static boolean isKeyPressed(MinecraftClient client, int keyCode) {
        if (client == null || client.getWindow() == null) {
            return false;
        }
        //? if >=1.21.11 {
        /*return InputUtil.isKeyPressed(client.getWindow(), keyCode);
        *///?} else {
        return InputUtil.isKeyPressed(client.getWindow().getHandle(), keyCode);
        //?}
    }

    public static boolean isMouseButtonPressed(MinecraftClient client, int button) {
        return client != null
                && client.getWindow() != null
                && GLFW.glfwGetMouseButton(client.getWindow().getHandle(), button) == GLFW.GLFW_PRESS;
    }

    public static String keyName(int keyCode, int scanCode) {
        //? if >=1.21.11 {
        /*String name = InputUtil.fromKeyCode(
                new net.minecraft.client.input.KeyInput(keyCode, scanCode, 0)
        ).getLocalizedText().getString();
        *///?} else {
        String name = InputUtil.fromKeyCode(keyCode, scanCode).getLocalizedText().getString();
        //?}
        return name.toUpperCase(Locale.ROOT);
    }

    public static String mouseButtonName(int button) {
        return InputUtil.Type.MOUSE.createFromCode(button)
                .getLocalizedText()
                .getString()
                .toUpperCase(Locale.ROOT);
    }
}
