package io.github.connerkward.boatautopilot;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.talhanation.smallships.world.entity.ship.Ship;
import io.github.connerkward.boatautopilot.logic.CourseHold;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * {@code /autopilot} (any player aboard a Small Ship):
 * {@code on} holds the current heading, {@code heading <compass>} holds a compass bearing (0 = north, 90 = east),
 * {@code to <x> <z>} sails the straight line to a point and furls on arrival, {@code off}, {@code status}.
 */
public final class AutopilotCommands {
    private AutopilotCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("autopilot")
                .then(Commands.literal("on").executes(c -> run(c, ship -> Autopilot.engageHeading(ship, ship.getYRot()))))
                .then(Commands.literal("heading").then(Commands.argument("compass", DoubleArgumentType.doubleArg(0, 360))
                        .executes(c -> run(c, ship -> Autopilot.engageHeading(ship,
                                CourseHold.compassToYaw(DoubleArgumentType.getDouble(c, "compass")))))))
                .then(Commands.literal("to").then(Commands.argument("x", DoubleArgumentType.doubleArg())
                        .then(Commands.argument("z", DoubleArgumentType.doubleArg())
                                .executes(c -> run(c, ship -> Autopilot.engageTo(ship,
                                        DoubleArgumentType.getDouble(c, "x"), DoubleArgumentType.getDouble(c, "z")))))))
                .then(Commands.literal("off").executes(c -> run(c, ship -> {
                    if (Autopilot.status(ship) == null) reply(c, "Autopilot is not engaged.");
                    else Autopilot.disengage(ship, "switched off.");
                })))
                .then(Commands.literal("status").executes(c -> run(c, ship -> {
                    String st = Autopilot.status(ship);
                    reply(c, st == null ? "Autopilot is off." : "Autopilot on: " + st);
                }))));
    }

    private interface Action { void apply(Ship ship); }

    private static int run(CommandContext<CommandSourceStack> c, Action a) {
        if (!Autopilot.enabled()) { reply(c, "Autopilot is disabled in the server config."); return 0; }
        if (!(c.getSource().getEntity() instanceof ServerPlayer p) || !(p.getVehicle() instanceof Ship ship)) {
            reply(c, "You must be aboard a Small Ship.");
            return 0;
        }
        a.apply(ship);
        return 1;
    }

    private static void reply(CommandContext<CommandSourceStack> c, String msg) {
        c.getSource().sendSuccess(() -> Component.literal(msg), false);
    }
}
