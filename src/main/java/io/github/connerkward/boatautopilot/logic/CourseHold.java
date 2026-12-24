package io.github.connerkward.boatautopilot.logic;

/**
 * Pure course maths. Yaw is Minecraft's convention (0 = south, 90 = west, so it grows clockwise seen from above);
 * "compass" is 0 = north, 90 = east.
 */
public final class CourseHold {
    /** Heading error (degrees) that asks for full wheel lock. */
    public static final double FULL_LOCK_DEG = 30.0;
    /** No wheel inside this predicted heading error, degrees. */
    public static final double DEADBAND = 2.0;
    /** Ticks of current turn rate to anticipate, so the hull is not still swinging when the wheel centres. */
    public static final double LOOKAHEAD = 10.0;

    private CourseHold() {}

    /** Wrap to [-180, 180). */
    public static double wrap(double deg) {
        double d = deg % 360.0;
        if (d >= 180.0) d -= 360.0;
        if (d < -180.0) d += 360.0;
        return d;
    }

    /**
     * Wheel demand in [-1, 1]; positive = wants the yaw to increase (turn clockwise seen from above).
     * @param rateDegPerTick current yaw change per tick (same sign convention)
     */
    public static double demand(double currentYaw, double rateDegPerTick, double wantedYaw) {
        double err = wrap(wantedYaw - (currentYaw + rateDegPerTick * LOOKAHEAD));
        if (Math.abs(err) < DEADBAND) return 0.0;
        return Math.max(-1.0, Math.min(1.0, err / FULL_LOCK_DEG));
    }

    /** Yaw that faces from (x,z) to (tx,tz). */
    public static double yawTo(double x, double z, double tx, double tz) {
        return Math.toDegrees(Math.atan2(-(tx - x), tz - z));
    }

    /** Yaw of a horizontal direction vector. */
    public static double yawOf(double dx, double dz) {
        return Math.toDegrees(Math.atan2(-dx, dz));
    }

    public static double compassToYaw(double bearing) {
        return wrap(bearing + 180.0);
    }

    public static double yawToCompass(double yaw) {
        double b = (yaw + 180.0) % 360.0;
        return b < 0 ? b + 360.0 : b;
    }

    public static boolean arrived(double x, double z, double tx, double tz, double radius) {
        double dx = tx - x, dz = tz - z;
        return dx * dx + dz * dz <= radius * radius;
    }

    /**
     * Snap a horizontal ship-local direction to the nearest of the four local axes, returned as {x, z} in {-1,0,1}.
     * A hull's bow lies on a local axis; the player's facing is only approximately along it.
     */
    public static int[] snapAxis(double lx, double lz) {
        if (Math.abs(lx) >= Math.abs(lz)) return new int[] {lx >= 0 ? 1 : -1, 0};
        return new int[] {0, lz >= 0 ? 1 : -1};
    }
}
