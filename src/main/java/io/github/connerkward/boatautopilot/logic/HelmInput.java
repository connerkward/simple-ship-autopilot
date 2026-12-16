package io.github.connerkward.boatautopilot.logic;

/**
 * What the driving client sends as rudder while the autopilot is engaged (MM-184, MM-D467): the player's own A/D when
 * pressed (and that also takes the wheel back), otherwise the autopilot's course-hold rudder. W/S never come through
 * here: sail trim is untouched. Pure.
 */
public final class HelmInput {
    private HelmInput() {}

    /** @param manual A or D is held: the player takes the wheel, autopilot disengages */
    public record Result(boolean left, boolean right, boolean manual) {}

    public static Result decide(boolean rawLeft, boolean rawRight, double currentYaw, double rotSpeed, double wantedYaw) {
        if (rawLeft || rawRight) return new Result(rawLeft, rawRight, true);
        CourseHold.Rudder r = CourseHold.steer(currentYaw, rotSpeed, wantedYaw);
        return new Result(r.left(), r.right(), false);
    }
}
