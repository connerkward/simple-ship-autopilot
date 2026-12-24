package io.github.connerkward.boatautopilot;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Server config: {@code serverconfig/tradewind_boat_autopilot-server.toml}. */
public final class BoatAutopilotConfig {
    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.BooleanValue ENABLED;
    private static final ModConfigSpec.DoubleValue ARRIVE_RADIUS;
    private static final ModConfigSpec.IntValue OBSTACLE_LOOKAHEAD;
    private static final ModConfigSpec.BooleanValue CUT_THROTTLE;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        ENABLED = b.comment("/autopilot on|nav|heading|to|off|status for Create Aeronautics / Sable ships.",
                "Off = the command refuses and engaged ships stop steering.").define("enabled", true);
        ARRIVE_RADIUS = b.comment("Blocks from the destination at which the autopilot counts the ship as arrived, cuts the",
                "throttle and lets go.").defineInRange("arriveRadius", 16.0, 2.0, 512.0);
        OBSTACLE_LOOKAHEAD = b.comment("Blocks ahead (scaled up with speed) that are checked for solid terrain in the ship's path.",
                "A hit disengages the autopilot and cuts the throttle. 0 = no obstacle check (grounding stop still works).")
                .defineInRange("obstacleLookahead", 24, 0, 128);
        CUT_THROTTLE = b.comment("Set the ship's Throttle Levers to 0 when the autopilot stops it (arrival, grounding, obstacle).")
                .define("cutThrottleOnStop", true);
        SPEC = b.build();
    }

    private BoatAutopilotConfig() {}

    public static boolean enabled() { try { return ENABLED.get(); } catch (IllegalStateException e) { return true; } }
    public static double arriveRadius() { try { return ARRIVE_RADIUS.get(); } catch (IllegalStateException e) { return 16.0; } }
    public static int obstacleLookahead() { try { return OBSTACLE_LOOKAHEAD.get(); } catch (IllegalStateException e) { return 24; } }
    public static boolean cutThrottle() { try { return CUT_THROTTLE.get(); } catch (IllegalStateException e) { return true; } }
}
