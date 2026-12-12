package xyz.ravenbs.platform;

import net.minecraft.util.Identifier;

/** Compatibility factory for Identifier's constructor/factory transition. */
public final class IdentifierBridge {
    private IdentifierBridge() {
    }

    public static Identifier of(String namespace, String path) {
        //? if >=1.21.0 {
        /*return Identifier.of(namespace, path);
        *///?} else {
        return new Identifier(namespace, path);
        //?}
    }

    public static Identifier of(String id) {
        //? if >=1.21.0 {
        /*return Identifier.of(id);
        *///?} else {
        return new Identifier(id);
        //?}
    }
}
