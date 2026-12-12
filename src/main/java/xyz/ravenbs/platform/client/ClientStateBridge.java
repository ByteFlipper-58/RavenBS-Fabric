package xyz.ravenbs.platform.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;

/** Compatibility access to client and player state renamed between versions. */
public final class ClientStateBridge {
    private ClientStateBridge() {
    }

    public static boolean isDebugHudVisible(MinecraftClient client) {
        //? if >=1.21.11 {
        /*return client.getDebugHud().shouldShowDebugHud();
        *///?} else {
        return client.options.debugEnabled;
        //?}
    }

    public static void resetAttackCooldown(PlayerEntity player) {
        //? if >=1.21.11 {
        /*player.resetTicksSinceLastAttack();
        *///?} else {
        player.resetLastAttackedTicks();
        //?}
    }
}
