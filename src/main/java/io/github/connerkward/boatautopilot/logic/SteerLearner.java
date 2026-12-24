package io.github.connerkward.boatautopilot.logic;

/**
 * Learns whether the wheel is wired the right way round. Which way a steering wheel turns a build depends on how the builder
 * geared it, so the autopilot cannot know. If the hull keeps swinging away from a large heading error while under way, the
 * sign is flipped; after {@link #MAX_FLIPS} flips it gives up (the wheel is not steering the ship).
 */
public final class SteerLearner {
    public static final int WINDOW_TICKS = 80;
    public static final double MIN_ERR_DEG = 20.0;
    public static final double MIN_RATE = 0.05;
    public static final double MIN_SPEED = 1.0;
    public static final int MAX_FLIPS = 2;

    private int sign;
    private int wrongTicks;
    private int flips;

    public SteerLearner(int sign) { this.sign = sign >= 0 ? 1 : -1; }

    public int sign() { return sign; }
    public int flips() { return flips; }
    public void setSign(int s) { sign = s >= 0 ? 1 : -1; wrongTicks = 0; }

    public enum Result { OK, FLIPPED, GAVE_UP }

    /** Call once per tick with the heading error (wanted - current, degrees), yaw rate (deg/tick) and speed (blocks/s). */
    public Result update(double errDeg, double rateDegPerTick, double speed) {
        boolean turningAway = speed >= MIN_SPEED && Math.abs(errDeg) >= MIN_ERR_DEG
                && Math.abs(rateDegPerTick) >= MIN_RATE && errDeg * rateDegPerTick < 0;
        if (!turningAway) { wrongTicks = Math.max(0, wrongTicks - 2); return Result.OK; }
        if (++wrongTicks < WINDOW_TICKS) return Result.OK;
        wrongTicks = 0;
        if (flips >= MAX_FLIPS) return Result.GAVE_UP;
        flips++;
        sign = -sign;
        return Result.FLIPPED;
    }
}
