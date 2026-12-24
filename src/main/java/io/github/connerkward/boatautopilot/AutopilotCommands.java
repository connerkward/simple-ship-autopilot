package io.github.connerkward.boatautopilot;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.context.CommandContext;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * {@code /autopilot} (any player standing on or riding a Sable ship; face the bow when you engage):
 * {@code nav} steers to the Navigation Table's target, {@code on} holds the current heading, {@code heading <compass>} a compass
 * bearing (0 north, 90 east), {@code to <x> <z>} the straight line to a point, {@code off}, {@code status},
 * {@code bow} (re-take the bow direction from where you face), {@code invert} (flip the wheel direction).
 */
public final class AutopilotCommands {
    private AutopilotCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("autopilot")
                .then(Commands.literal("nav").executes(c -> engage(c, ShipAutopilot.Mode.NAV, 0, 0)))
                .then(Commands.literal("on").executes(c -> engage(c, ShipAutopilot.Mode.HEADING, Double.NaN, 0)))
                .then(Commands.literal("heading").then(Commands.argument("compass", DoubleArgumentType.doubleArg(0, 360))
                        .executes(c -> engage(c, ShipAutopilot.Mode.HEADING, DoubleArgumentType.getDouble(c, "compass"), 0))))
                .then(Commands.literal("to").then(Commands.argument("x", DoubleArgumentType.doubleArg())
                        .then(Commands.argument("z", DoubleArgumentType.doubleArg())
                                .executes(c -> engage(c, ShipAutopilot.Mode.TO, DoubleArgumentType.getDouble(c, "x"),
                                        DoubleArgumentType.getDouble(c, "z"))))))
                .then(Commands.literal("off").executes(c -> withShip(c, (ship, p) -> {
                    if (!ShipAutopilot.engaged(ship)) reply(c, "Autopilot is not engaged.");
                    else ShipAutopilot.disengage(ship, "switched off.", false);
                })))
                .then(Commands.literal("status").executes(c -> withShip(c, (ship, p) -> {
                    String st = ShipAutopilot.status(ship);
                    reply(c, st == null ? "Autopilot is off." : "Autopilot on: " + st);
                })))
                .then(Commands.literal("bow").executes(c -> withShip(c, (ship, p) -> {
                    if (!ShipAutopilot.engaged(ship)) reply(c, "Autopilot is not engaged.");
                    else { ShipAutopilot.setBowFromPlayer(ship, p); reply(c, "Bow set to the way you are facing."); }
                })))
                .then(Commands.literal("invert").executes(c -> withShip(c, (ship, p) -> {
                    if (!ShipAutopilot.engaged(ship)) reply(c, "Autopilot is not engaged.");
                    else { ShipAutopilot.invert(ship); reply(c, "Wheel direction flipped."); }
                }))));
    }

    private interface Action { void apply(ServerSubLevel ship, ServerPlayer p); }

    private static int engage(CommandContext<CommandSourceStack> c, ShipAutopilot.Mode mode, double a, double z) {
        return withShip(c, (ship, p) -> {
            String why = ShipAutopilot.engage(ship, p, mode, a, z);
            if (why != null) reply(c, why);
            else reply(c, "Autopilot on: " + ShipAutopilot.status(ship));
        });
    }

    private static int withShip(CommandContext<CommandSourceStack> c, Action a) {
        if (!BoatAutopilotConfig.enabled()) { reply(c, "Autopilot is disabled in the server config."); return 0; }
        if (!(c.getSource().getEntity() instanceof ServerPlayer p)) { reply(c, "Run this as a player."); return 0; }
        ServerSubLevel ship = ShipAutopilot.shipOf(p);
        if (ship == null) { reply(c, "You must be standing on a Create Aeronautics / Sable ship."); return 0; }
        a.apply(ship, p);
        return 1;
    }

    private static void reply(CommandContext<CommandSourceStack> c, String msg) {
        c.getSource().sendSuccess(() -> Component.literal(msg), false);
    }
}
