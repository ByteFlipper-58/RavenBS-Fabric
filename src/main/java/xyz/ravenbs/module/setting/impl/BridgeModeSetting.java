package xyz.ravenbs.module.setting.impl;

import java.util.Arrays;
import xyz.ravenbs.utility.BridgeHelper.DirectionMode;
import xyz.ravenbs.utility.BridgeHelper.VerticalMode;

/** Keep the Ninja profile indices and preferences when switching to straight-only techniques. */
public final class BridgeModeSetting extends ModeSetting {
    public enum Technique {
        NINJA("Ninja"), NINJA_FORWARD("Ninja Forward"), BREEZILY("Breezily"), MOONWALK("Moonwalk"),
        TELLY("Telly"), GODBRIDGE("GodBridge"), ANDROMEDA("Andromeda"), JITTER("Jitter Bridge");

        private final String label;

        Technique(String label) {
            this.label = label;
        }

        public boolean forward() {
            return this == NINJA_FORWARD || this == TELLY || this == ANDROMEDA;
        }

        public boolean ninja() {
            return this == NINJA || this == NINJA_FORWARD;
        }
    }

    private static final Technique[] TECHNIQUES = Technique.values();
    public final ModeSetting direction = ninjaOption("Direction", "direction",
            "Auto", "Straight", "Diagonal", "Diag Left", "Diag Right");
    public final ModeSetting slope = ninjaOption("Vertical Mode", "vertical",
            "On Jump", "Flat", "Staircase", "Gentle");

    public BridgeModeSetting() {
        super("Technique", Arrays.stream(TECHNIQUES).map(t -> t.label).toArray(String[]::new), 0, "raven.autobridge.mode");
        assignStorageId("ninja_mode");
    }

    private ModeSetting ninjaOption(String name, String id, String... options) {
        ModeSetting setting = new ModeSetting(name, options, 0, "raven.autobridge." + id);
        setting.assignStorageId("ninja_" + id);
        setting.visibleWhen(() -> technique().ninja());
        return setting;
    }

    public Technique technique() {
        return TECHNIQUES[getInput()];
    }

    public DirectionMode activeDirection() {
        return technique().ninja() ? DirectionMode.values()[direction.getInput()] : DirectionMode.STRAIGHT;
    }

    public VerticalMode activeSlope() {
        if (technique() == Technique.JITTER) return VerticalMode.STAIRCASE;
        return technique().ninja() ? VerticalMode.values()[slope.getInput()] : VerticalMode.FLAT;
    }
}
