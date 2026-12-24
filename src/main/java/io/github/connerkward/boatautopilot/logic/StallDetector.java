package io.github.connerkward.boatautopilot.logic;

/**
 * Grounding / blocked detection. A ship that was making way and then stays nearly stopped for {@link #STALL_TICKS} is
 * aground or blocked. A ship that never got moving (no power, throttle at 0) is reported once, not disengaged.
 */
public final class StallDetector {
    public static final double MOVING = 1.0;       // blocks/s that count as "making way"
    public static final double STOPPED = 0.25;     // blocks/s below which it is stopped
    public static final int STALL_TICKS = 100;
    public static final int NEVER_MOVED_TICKS = 600;
    public static final int MOVING_MEMORY = 400;

    private int sinceMoving = Integer.MAX_VALUE / 2;
    private int stoppedFor;
    private int sinceEngage;
    private boolean everMoved;

    public enum Result { OK, STALLED, NEVER_MOVED }

    public Result update(double speed) {
        sinceEngage++;
        if (speed >= MOVING) { sinceMoving = 0; everMoved = true; stoppedFor = 0; return Result.OK; }
        sinceMoving++;
        if (speed < STOPPED) stoppedFor++; else stoppedFor = 0;
        if (everMoved && sinceMoving <= MOVING_MEMORY && stoppedFor >= STALL_TICKS) return Result.STALLED;
        if (!everMoved && sinceEngage == NEVER_MOVED_TICKS) return Result.NEVER_MOVED;
        return Result.OK;
    }
}
