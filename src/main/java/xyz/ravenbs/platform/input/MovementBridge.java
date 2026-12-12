package xyz.ravenbs.platform.input;

import net.minecraft.client.input.Input;

/** Compatibility access to the player's analog movement vector. */
public final class MovementBridge {
    private MovementBridge() {
    }

    public static float forward(Input input) {
        //? if >=1.21.11 {
        /*return input.getMovementInput().y;
        *///?} else {
        return input.movementForward;
        //?}
    }

    public static float sideways(Input input) {
        //? if >=1.21.11 {
        /*return input.getMovementInput().x;
        *///?} else {
        return input.movementSideways;
        //?}
    }
}
