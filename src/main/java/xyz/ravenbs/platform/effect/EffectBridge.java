package xyz.ravenbs.platform.effect;

import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.registry.Registries;

/** Compatibility access to status-effect registry identifiers. */
public final class EffectBridge {
    private EffectBridge() {
    }

    public static String getIdPath(StatusEffectInstance effect) {
        //? if >=1.21.11 {
        /*return effect.getEffectType().getKey()
                .map(key -> key.getValue().getPath())
                .orElse("unknown");
        *///?} else {
        return Registries.STATUS_EFFECT.getId(effect.getEffectType()).getPath();
        //?}
    }
}
