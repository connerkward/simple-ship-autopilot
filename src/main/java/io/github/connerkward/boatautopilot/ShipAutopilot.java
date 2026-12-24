package io.github.connerkward.boatautopilot;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;
import dev.simulated_team.simulated.content.blocks.nav_table.NavTableBlockEntity;
import dev.simulated_team.simulated.content.blocks.steering_wheel.SteeringWheelBlockEntity;
import dev.simulated_team.simulated.content.blocks.throttle_lever.ThrottleLeverBlockEntity;
import io.github.connerkward.boatautopilot.logic.CourseHold;
import io.github.connerkward.boatautopilot.logic.StallDetector;
import io.github.connerkward.boatautopilot.logic.SteerLearner;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

/**
 * The autopilot engine for Sable sub-level ships. Per engaged ship, every tick: read the hull's heading from its Sable pose,
 * work out the wanted heading (Navigation Table target, fixed compass heading, or coordinates), turn that into a Steering Wheel
 * angle and write it into the ship's {@link SteeringWheelBlockEntity}s (the same field a player's wheel-drag packet writes).
 * The wheel's kinetic output then does what the builder geared it to do. Manual override = anyone touching the wheel.
 */
public final class ShipAutopilot {
    private static final String KEY = BoatAutopilot.MOD_ID;
    public enum Mode { NAV, HEADING, TO }

    /** Engaged ships, by sub-level id. In memory; the course is also written to the sub-level's saved user data. */
    private static final Map<UUID, State> ACTIVE = new HashMap<>();
    private static final Map<UUID, Boolean> CHECKED_FOR_SAVED = new HashMap<>();

    private ShipAutopilot() {}

    static final class State {
        Mode mode;
        double wantedYaw;
        double tx, tz;
        int bowX = 1, bowZ = 0;           // ship-local horizontal bow axis
        final SteerLearner learner;
        final StallDetector stall = new StallDetector();
        double lastYaw = Double.NaN, rate;
        long age;
        double speed;
        final Map<BlockPos, Float> lastCmd = new HashMap<>();
        List<SteeringWheelBlockEntity> wheels = List.of();
        List<NavTableBlockEntity> tables = List.of();
        List<ThrottleLeverBlockEntity> throttles = List.of();
        boolean reportedNoTarget;
        State(int sign) { learner = new SteerLearner(sign); }
    }

    // ---- public API (used by the command) ------------------------------------------------------------------------------

    @Nullable
    public static ServerSubLevel shipOf(ServerPlayer p) {
        var sl = dev.ryanhcode.sable.Sable.HELPER.getTrackingOrVehicleSubLevel(p);
        if (sl instanceof ServerSubLevel s) return s;
        return null;
    }

    public static boolean engaged(ServerSubLevel ship) { return ACTIVE.containsKey(ship.getUniqueId()); }

    /** Returns null on success, else why not. */
    @Nullable
    public static String engage(ServerSubLevel ship, ServerPlayer by, Mode mode, double compassOrX, double z) {
        State st = new State(1);
        refreshParts(ship, st);
        if (st.wheels.isEmpty()) return "This ship has no Steering Wheel (Create Aeronautics). The autopilot turns it for you.";
        // Bow = the way the engaging player faces, snapped to a ship axis.
        Vec3 look = by.getLookAngle();
        Vector3d l = ship.logicalPose().transformNormalInverse(new Vector3d(look.x, 0, look.z));
        int[] bow = CourseHold.snapAxis(l.x, l.z);
        st.bowX = bow[0]; st.bowZ = bow[1];
        st.mode = mode;
        double yaw = yawOf(ship, st);
        Vec3 c = center(ship);
        switch (mode) {
            case HEADING -> st.wantedYaw = Double.isNaN(compassOrX) ? yaw : CourseHold.compassToYaw(compassOrX);
            case TO -> { st.tx = compassOrX; st.tz = z; st.wantedYaw = CourseHold.yawTo(c.x, c.z, st.tx, st.tz); }
            case NAV -> {
                Vec3 t = navTarget(st);
                if (t == null) return "No navigation target. Put a map with a marker (or a compass) in the ship's Navigation Table.";
                st.tx = t.x; st.tz = t.z; st.wantedYaw = CourseHold.yawTo(c.x, c.z, t.x, t.z);
            }
        }
        ACTIVE.put(ship.getUniqueId(), st);
        save(ship, st);
        return null;
    }

    public static void setBowFromPlayer(ServerSubLevel ship, ServerPlayer p) {
        State st = ACTIVE.get(ship.getUniqueId());
        if (st == null) return;
        Vec3 look = p.getLookAngle();
        Vector3d l = ship.logicalPose().transformNormalInverse(new Vector3d(look.x, 0, look.z));
        int[] bow = CourseHold.snapAxis(l.x, l.z);
        st.bowX = bow[0]; st.bowZ = bow[1];
        st.lastYaw = Double.NaN;
        save(ship, st);
    }

    public static void invert(ServerSubLevel ship) {
        State st = ACTIVE.get(ship.getUniqueId());
        if (st != null) { st.learner.setSign(-st.learner.sign()); save(ship, st); }
    }

    public static void disengage(ServerSubLevel ship, String why, boolean stopShip) {
        State st = ACTIVE.remove(ship.getUniqueId());
        clearSaved(ship);
        if (st == null) return;
        if (stopShip) {
            if (BoatAutopilotConfig.cutThrottle()) for (ThrottleLeverBlockEntity t : st.throttles) if (!t.isRemoved()) t.setSignal(0);
            for (SteeringWheelBlockEntity w : st.wheels) if (!w.isRemoved()) { w.targetAngleToUpdate = 0; w.notifyUpdate(); }
        }
        tell(ship, "Autopilot off: " + why);
    }

    @Nullable
    public static String status(ServerSubLevel ship) {
        State st = ACTIVE.get(ship.getUniqueId());
        if (st == null) return null;
        String course = switch (st.mode) {
            case HEADING -> String.format("holding compass %.0f", CourseHold.yawToCompass(st.wantedYaw));
            case TO -> String.format("to x=%.0f z=%.0f, heading %.0f", st.tx, st.tz, CourseHold.yawToCompass(st.wantedYaw));
            case NAV -> String.format("navigation table target x=%.0f z=%.0f, heading %.0f", st.tx, st.tz, CourseHold.yawToCompass(st.wantedYaw));
        };
        String wheel = st.wheels.isEmpty() ? "none" : String.format("%.0f (target %.0f)", st.wheels.get(0).getAngle(), st.wheels.get(0).targetAngle);
        return String.format("%s; ship heading %.0f, speed %.1f b/s, wheel angle %s, wheel sign %s%s", course,
                CourseHold.yawToCompass(Double.isNaN(st.lastYaw) ? st.wantedYaw : st.lastYaw), st.speed, wheel,
                st.learner.sign() > 0 ? "+" : "-", st.learner.flips() > 0 ? " (learned)" : "");
    }

    // ---- per-tick -----------------------------------------------------------------------------------------------------

    static void tickLevel(ServerLevel level) {
        SubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null) return;
        boolean scanSaved = level.getGameTime() % 40 == 0;
        for (SubLevel sl : container.getAllSubLevels()) {
            if (!(sl instanceof ServerSubLevel ship) || ship.isRemoved()) continue;
            State st = ACTIVE.get(ship.getUniqueId());
            if (st == null) {
                if (scanSaved && !CHECKED_FOR_SAVED.containsKey(ship.getUniqueId())) {
                    CHECKED_FOR_SAVED.put(ship.getUniqueId(), true);
                    st = load(ship);
                    if (st != null) ACTIVE.put(ship.getUniqueId(), st);
                }
                if (st == null) continue;
            }
            try {
                tick(level, ship, st);
            } catch (RuntimeException e) {
                BoatAutopilot.LOG.error("autopilot tick failed on ship {}; disengaging", ship.getUniqueId(), e);
                disengage(ship, "internal error (see log).", false);
            }
        }
    }

    private static void tick(ServerLevel level, ServerSubLevel ship, State st) {
        if (!BoatAutopilotConfig.enabled()) { disengage(ship, "disabled in the server config.", false); return; }
        st.age++;
        if (st.age % 20 == 1) refreshParts(ship, st);
        if (st.wheels.isEmpty()) { disengage(ship, "no Steering Wheel on the ship.", false); return; }

        // Manual override: someone is holding the wheel, or wrote an angle that is not ours.
        for (SteeringWheelBlockEntity w : st.wheels) {
            Float mine = st.lastCmd.get(w.getBlockPos());
            if (w.held || (mine != null && Math.abs(w.targetAngleToUpdate - mine) > 0.5f)) {
                disengage(ship, "you took the wheel.", false);
                return;
            }
        }

        double yaw = yawOf(ship, st);
        if (Double.isNaN(st.lastYaw)) st.lastYaw = yaw;
        st.rate = 0.8 * st.rate + 0.2 * CourseHold.wrap(yaw - st.lastYaw);
        st.lastYaw = yaw;
        Vec3 c = center(ship);
        st.speed = Math.hypot(ship.latestLinearVelocity.x, ship.latestLinearVelocity.z);

        // Wanted heading.
        if (st.mode == Mode.NAV) {
            Vec3 t = navTarget(st);
            if (t != null) { st.tx = t.x; st.tz = t.z; st.reportedNoTarget = false; }
            else if (!st.reportedNoTarget) { st.reportedNoTarget = true; tell(ship, "Navigation table has no target; holding the last heading."); }
        }
        if (st.mode != Mode.HEADING && !(st.mode == Mode.NAV && st.reportedNoTarget)) {
            if (CourseHold.arrived(c.x, c.z, st.tx, st.tz, BoatAutopilotConfig.arriveRadius())) {
                disengage(ship, "arrived.", true);
                return;
            }
            st.wantedYaw = CourseHold.yawTo(c.x, c.z, st.tx, st.tz);
        }

        // Wheel wiring.
        double err = CourseHold.wrap(st.wantedYaw - yaw);
        if (st.age > 60) {
            switch (st.learner.update(err, st.rate, st.speed)) {
                case FLIPPED -> tell(ship, "The ship turned away from its course; flipped the wheel direction.");
                case GAVE_UP -> { disengage(ship, "the Steering Wheel does not turn this ship the way it should. Check the gearing.", true); return; }
                default -> {}
            }
        }

        // Grounding / obstacles.
        switch (st.stall.update(st.speed)) {
            case STALLED -> { disengage(ship, "stopped: aground or blocked.", true); return; }
            case NEVER_MOVED -> tell(ship, "The ship is not moving. Is the throttle up and the engine running?");
            default -> {}
        }
        if (st.age % 5 == 0 && obstacleAhead(level, ship, c, yaw, st.speed)) {
            disengage(ship, "obstacle ahead.", true);
            return;
        }

        // Steer.
        if (st.age % 2 == 0) {
            double u = CourseHold.demand(yaw, st.rate, st.wantedYaw) * st.learner.sign();
            for (SteeringWheelBlockEntity w : st.wheels) {
                float target = (float) (u * w.angleInput.getValue());
                Float prev = st.lastCmd.get(w.getBlockPos());
                w.targetAngleToUpdate = target;
                st.lastCmd.put(w.getBlockPos(), target);
                if (prev == null || Math.abs(prev - target) > 1.0f) w.notifyUpdate();
            }
        }
        if (st.age % 100 == 0) save(ship, st);
    }

    // ---- helpers ------------------------------------------------------------------------------------------------------

    private static double yawOf(ServerSubLevel ship, State st) {
        Vector3d f = ship.logicalPose().transformNormal(new Vector3d(st.bowX, 0, st.bowZ));
        return CourseHold.yawOf(f.x, f.z);
    }

    private static Vec3 center(ServerSubLevel ship) {
        var bb = ship.boundingBox();
        return new Vec3((bb.minX() + bb.maxX()) / 2, (bb.minY() + bb.maxY()) / 2, (bb.minZ() + bb.maxZ()) / 2);
    }

    @Nullable
    private static Vec3 navTarget(State st) {
        for (NavTableBlockEntity t : st.tables) {
            if (t.isRemoved() || t.getHeldItem().isEmpty()) continue;
            Vec3 v = t.getTargetPosition(true);
            if (v != null) return v;
        }
        return null;
    }

    private static void refreshParts(ServerSubLevel ship, State st) {
        List<SteeringWheelBlockEntity> wheels = new ArrayList<>();
        List<NavTableBlockEntity> tables = new ArrayList<>();
        List<ThrottleLeverBlockEntity> throttles = new ArrayList<>();
        for (PlotChunkHolder h : ship.getPlot().getLoadedChunks()) {
            for (BlockEntity be : h.getChunk().getBlockEntities().values()) {
                if (be instanceof SteeringWheelBlockEntity w) wheels.add(w);
                else if (be instanceof NavTableBlockEntity n) tables.add(n);
                else if (be instanceof ThrottleLeverBlockEntity t) throttles.add(t);
            }
        }
        st.wheels = wheels; st.tables = tables; st.throttles = throttles;
    }

    private static boolean obstacleAhead(ServerLevel level, ServerSubLevel ship, Vec3 c, double yaw, double speed) {
        int look = BoatAutopilotConfig.obstacleLookahead();
        if (look <= 0) return false;
        double dist = Math.min(128, Math.max(look, speed * 3.0));
        double fx = -Math.sin(Math.toRadians(yaw)), fz = Math.cos(Math.toRadians(yaw));
        var bb = ship.boundingBox();
        double half = 0.5 * (Math.abs(fx) * (bb.maxX() - bb.minX()) + Math.abs(fz) * (bb.maxZ() - bb.minZ()));
        double[] ys = {c.y, bb.minY() + 1.0};
        for (double d = half + 1.5; d <= half + dist; d += 1.0) {
            for (double y : ys) {
                BlockPos p = BlockPos.containing(c.x + fx * d, y, c.z + fz * d);
                if (!level.hasChunkAt(p) || level.isOutsideBuildHeight(p)) continue;
                if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty()) return true;
            }
        }
        return false;
    }

    private static void tell(ServerSubLevel ship, String msg) {
        Vec3 c = center(ship);
        Component m = Component.literal("[Autopilot] " + msg);
        for (ServerPlayer p : ship.getLevel().players())
            if (p.position().distanceToSqr(c) < 64.0 * 64.0 + 0) p.sendSystemMessage(m);
        BoatAutopilot.LOG.info("ship {}: {}", ship.getName() == null ? ship.getUniqueId() : ship.getName(), msg);
    }

    // ---- persistence (Sable keeps a CompoundTag on every sub-level and saves it with the ship) --------------------------

    private static void save(ServerSubLevel ship, State st) {
        CompoundTag root = ship.getUserDataTag() == null ? new CompoundTag() : ship.getUserDataTag();
        CompoundTag t = new CompoundTag();
        t.putString("mode", st.mode.name());
        t.putDouble("yaw", st.wantedYaw);
        t.putDouble("tx", st.tx);
        t.putDouble("tz", st.tz);
        t.putInt("bowX", st.bowX);
        t.putInt("bowZ", st.bowZ);
        t.putInt("sign", st.learner.sign());
        root.put(KEY, t);
        ship.setUserDataTag(root);
    }

    private static void clearSaved(ServerSubLevel ship) {
        CompoundTag root = ship.getUserDataTag();
        if (root != null && root.contains(KEY)) { root.remove(KEY); ship.setUserDataTag(root); }
    }

    @Nullable
    private static State load(ServerSubLevel ship) {
        CompoundTag root = ship.getUserDataTag();
        if (root == null || !root.contains(KEY)) return null;
        CompoundTag t = root.getCompound(KEY);
        try {
            State st = new State(t.getInt("sign"));
            st.mode = Mode.valueOf(t.getString("mode"));
            st.wantedYaw = t.getDouble("yaw");
            st.tx = t.getDouble("tx");
            st.tz = t.getDouble("tz");
            st.bowX = t.getInt("bowX");
            st.bowZ = t.getInt("bowZ");
            refreshParts(ship, st);
            BoatAutopilot.LOG.info("resumed autopilot on ship {}", ship.getUniqueId());
            return st;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
