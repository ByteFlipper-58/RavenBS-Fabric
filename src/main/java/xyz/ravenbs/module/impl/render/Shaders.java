package xyz.ravenbs.module.impl.render;

import xyz.ravenbs.module.Module;
import xyz.ravenbs.module.ModuleCategory;
import xyz.ravenbs.module.setting.impl.DescriptionSetting;
import xyz.ravenbs.module.setting.impl.SliderSetting;

import java.util.Locale;

public class Shaders extends Module {
    private SliderSetting shader;
    private String[] shaderNames = availableShaders();
    private int appliedShaderIndex = -1;

    /**
     * Post effects that actually ship with the target version. 1.21.11 dropped most of the
     * legacy "super secret settings" chains, and selecting a missing one there is fatal rather
     * than recoverable, so the option list has to match the assets on disk.
     */
    private static String[] availableShaders() {
        //? if >=1.21.11 {
        /*return new String[]{"Blur", "Creeper", "Invert", "Spider"};
        *///?} else {
        return new String[]{"Blur", "Bits", "Antialias", "Creeper", "Desaturate", "Flip", "Invert",
                "Notch", "NTSC", "Outline", "Phosphor", "Sobel", "Spider", "Wobble"};
        //?}
    }

    public Shaders() {
        super("Shaders", ModuleCategory.render);
        this.registerSetting(new DescriptionSetting("Applies post-processing shaders."));
        this.registerSetting(shader = new SliderSetting("Shader", 0, shaderNames));
    }

    @Override
    public void onEnable() {
        if (mc.gameRenderer == null) {
            this.disable();
            return;
        }

        applyShader();
    }

    @Override
    public void onUpdate() {
        int selected = getShaderIndex();
        if (selected != appliedShaderIndex) {
            applyShader();
        }
    }

    @Override
    public void onDisable() {
        if (mc.gameRenderer != null) {
            xyz.ravenbs.platform.render.ShaderBridge.clear(mc.gameRenderer);
        }
        appliedShaderIndex = -1;
    }

    private void applyShader() {
        if (mc.gameRenderer == null) {
            return;
        }

        xyz.ravenbs.platform.render.ShaderBridge.clear(mc.gameRenderer);

        int index = getShaderIndex();
        try {
            String shaderPath = shaderNames[index].toLowerCase(Locale.ROOT);
            xyz.ravenbs.platform.render.ShaderBridge.load(mc.gameRenderer, shaderPath);
            appliedShaderIndex = index;
        } catch (Exception e) {
            xyz.ravenbs.RavenBSFabric.LOGGER.error("Failed to load shader {}", shaderNames[index], e);
            appliedShaderIndex = -1;
            disable();
        }
    }

    public int getShaderIndex() {
        int index = (int) shader.getInput();
        if (index < 0) {
            return 0;
        }
        return Math.min(index, shaderNames.length - 1);
    }
}
