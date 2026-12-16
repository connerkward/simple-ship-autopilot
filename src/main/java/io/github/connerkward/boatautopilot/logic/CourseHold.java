package io.github.connerkward.boatautopilot.logic;

/**
 * Pure course-keeping maths for the ship autopilot: heading error to rudder input, and the straight-line
 * bearing to a destination. Minecraft yaw convention (0 = south, 90 = west); Small Ships' right input
 * increases yaw.
 */
public final class CourseHold {
    /** No rudder inside this predicted heading error, degrees. */
    public static final double DEADBAND = 4.0;
    /** Ticks of current turn rate to anticipate, so the hull is not still swinging when the rudder centres. */
    public static final double LOOKAHEAD = 8.0;

    public record Rudder(boolean left, boolean right) {}

    private CourseHold() {}

    /** Wrap to [-180, 180). */
    public static double wrap(double deg) {
        double d = deg % 360.0;
        if (d >= 180.0) d -= 360.0;
        if (d < -180.0) d += 360.0;
        return d;
    }

    public static Rudder steer(double currentYaw, double rotSpeed, double wantedYaw) {
        double err = wrap(wantedYaw - (currentYaw + rotSpeed * LOOKAHEAD));
        return new Rudder(err < -DEADBAND, err > DEADBAND);
    }

    /** Yaw (Minecraft convention) that faces from (x,z) to (tx,tz). */
    public static double yawTo(double x, double z, double tx, double tz) {
        return Math.toDegrees(Math.atan2(-(tx - x), tz - z));
    }

    /** Compass bearing (0 = north, 90 = east) to Minecraft yaw. */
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
}
