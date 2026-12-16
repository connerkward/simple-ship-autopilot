package io.github.connerkward.boatautopilot;

import java.util.HashMap;
import java.util.Map;
import org.jetbrains.annotations.Nullable;

/**
 * Client-side copy of the autopilot course for the ship the local player drives (MM-D467). Plain data, no client classes,
 * so it loads on a server too. An entry not refreshed within {@link #FRESH_TICKS} is ignored (the server resends every
 * 20 ticks while engaged), so a stale course never steers a ship the server has disengaged.
 */
public final class AutopilotClient {
    public static final long FRESH_TICKS = 60;
    private record Course(float yaw, long at) {}
    private static final Map<Integer, Course> COURSES = new HashMap<>();

    private AutopilotClient() {}

    public static void set(int entityId, boolean engaged, float yaw, long now) {
        if (engaged) COURSES.put(entityId, new Course(yaw, now)); else COURSES.remove(entityId);
    }

    public static void clear(int entityId) { COURSES.remove(entityId); }

    /** The yaw to hold, or null when this ship is not under autopilot as far as the client knows. */
    public static @Nullable Float yaw(int entityId, long now) {
        Course c = COURSES.get(entityId);
        if (c == null) return null;
        if (now - c.at > FRESH_TICKS) { COURSES.remove(entityId); return null; }
        return c.yaw;
    }
}
