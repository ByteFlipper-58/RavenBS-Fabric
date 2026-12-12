package xyz.ravenbs.utility;

import java.util.Random;

/** Brief offsets applied to live values only, never accumulated or written to the profile. */
public final class BridgeVariation {
    private int quietTicks;
    private int remaining;
    private int amplitude;
    private int offset;

    public void reset() {
        quietTicks = 0;
        remaining = 0;
        amplitude = 0;
        offset = 0;
    }

    public void tick(Random random) {
        if (remaining == 0) {
            offset = 0;
            if (quietTicks == 0) quietTicks = 24 + random.nextInt(37);
            if (--quietTicks > 0) return;
            amplitude = (random.nextBoolean() ? 1 : -1) * (1 + random.nextInt(3));
            remaining = 6 + random.nextInt(4);
        }
        // Ease in and out by one unit per tick.
        int magnitude = Math.min(Math.abs(amplitude), Math.min(Math.abs(offset) + 1, remaining));
        offset = Integer.signum(amplitude) * magnitude;
        remaining--;
    }

    public float walkingPitch(float base, boolean critical) {
        return base + (critical ? Integer.signum(offset) : offset);
    }

    public float turnSpeed(double base) {
        return (float) Math.max(8, Math.min(90, base + offset));
    }

    public double edgeMargin(double base) {
        return Math.max(0.05, Math.min(0.35, base + 0.01 * Integer.signum(offset)));
    }

    public long delay(long base, boolean critical) {
        if (base == 0) return 0;
        long value = base + (critical ? Integer.signum(offset) : offset);
        // A 1 ms change from 50 to 51 ms would cost a whole extra game tick.
        long ceiling = critical ? ((base + 49) / 50) * 50 : 250;
        return Math.max(1, Math.min(ceiling, value));
    }
}
