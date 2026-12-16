package io.github.connerkward.boatautopilot;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Server config: {@code serverconfig/tradewind_boat_autopilot-server.toml}. */
public final class BoatAutopilotConfig {
    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.BooleanValue ENABLED;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        ENABLED = b.comment("/autopilot on|heading <compass>|to <x> <z>|off|status while aboard a Small Ship.",
                        "Holds a straight course with the helm left empty; any helm input from a driver, grounding, or arrival",
                        "disengages it. No pathfinding or obstacle avoidance. Off = the command refuses and engaged ships stop steering.",
                        "(Was features.autopilot in tradewind_small_ships_wind-server.toml before the split.)")
                .define("enabled", true);
        SPEC = b.build();
    }

    private BoatAutopilotConfig() {}

    public static boolean enabled() {
        try { return ENABLED.get(); } catch (IllegalStateException notLoaded) { return true; }
    }
}
