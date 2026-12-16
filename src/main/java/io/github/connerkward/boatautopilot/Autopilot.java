package io.github.connerkward.boatautopilot;

import com.talhanation.smallships.world.entity.ship.Ship;
import com.talhanation.smallships.world.entity.ship.abilities.Sailable;
import io.github.connerkward.boatautopilot.logic.CourseHold;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

/**
 * Ship autopilot (MM-184): holds a straight course (a fixed heading, or the straight line to a point) so the
 * crew can leave the helm. Server-authoritative; the course is saved on the ship as a NeoForge data attachment ({@link BoatAutopilot#AUTOPILOT_DATA}) so unload/restart keeps it.
 *
 * <p>Steers by setting Small Ships' left/right helm inputs each tick, exactly as the searaids NPC helmsmen do.
 * Sail state and forward/backward are left alone: Small Ships keeps sailing at whatever sail state the helmsman
 * set. With no player at the helm the server sets left/right itself. With a player at the helm (MM-D467) their client is
 * authoritative for the hull, so the server sends the course to that client ({@code AutopilotCoursePayload}) and the client
 * mixin ({@code ShipControlsMixin}) applies the rudder; the player only trims sails (W/S). A or D disengages
 * ({@code AutopilotCancelPayload}).
 */
public final class Autopilot {
    /** Ticks of near-zero travel under sail before we call it grounded. */
    static final int STUCK_TICKS = 60;
    static final double STUCK_BLOCKS_PER_TICK = 0.02;
    static final double ARRIVE_RADIUS = 6.0;

    private static final class State {
        double yaw;
        double tx, tz;
        boolean hasTarget;
        double lastX, lastZ;
        int stuck;
        UUID sentTo;
        double sentYaw;
        long sentAt = Long.MIN_VALUE;
    }

    private static final Map<Ship, State> STATES = new WeakHashMap<>();

    private Autopilot() {}

    public static boolean enabled() {
        return BoatAutopilotConfig.enabled();
    }

    public static boolean engaged(Ship ship) {
        return enabled() && (STATES.containsKey(ship) || ship.hasData(BoatAutopilot.AUTOPILOT_DATA.get()));
    }

    public static void engageHeading(Ship ship, double yaw) {
        State s = fresh(ship);
        s.yaw = CourseHold.wrap(yaw);
        STATES.put(ship, s);
        save(ship, s);
        say(ship, String.format("Autopilot engaged: holding heading %.0f (compass). A or D takes the wheel back; W/S still trim the sails.",
                CourseHold.yawToCompass(s.yaw)));
    }

    public static void engageTo(Ship ship, double tx, double tz) {
        State s = fresh(ship);
        s.hasTarget = true;
        s.tx = tx;
        s.tz = tz;
        s.yaw = CourseHold.yawTo(ship.getX(), ship.getZ(), tx, tz);
        STATES.put(ship, s);
        save(ship, s);
        say(ship, String.format("Autopilot engaged: straight line to %.0f, %.0f (heading %.0f). A or D takes the wheel back; W/S still trim the sails.",
                tx, tz, CourseHold.yawToCompass(s.yaw)));
    }

    private static State fresh(Ship ship) {
        State s = new State();
        s.lastX = ship.getX();
        s.lastZ = ship.getZ();
        return s;
    }

    private static void save(Ship ship, State s) {
        ship.setData(BoatAutopilot.AUTOPILOT_DATA.get(), toTag(s.yaw, s.hasTarget, s.tx, s.tz));
    }

    /** Course as saved on the ship. Pure; unit-tested. */
    public static CompoundTag toTag(double yaw, boolean hasTarget, double tx, double tz) {
        CompoundTag t = new CompoundTag();
        t.putDouble("yaw", yaw);
        t.putBoolean("hasTarget", hasTarget);
        t.putDouble("tx", tx);
        t.putDouble("tz", tz);
        return t;
    }

    private static @Nullable State fromTag(Ship ship, CompoundTag t) {
        if (!t.contains("yaw")) return null;
        State s = fresh(ship);
        s.yaw = CourseHold.wrap(t.getDouble("yaw"));
        s.hasTarget = t.getBoolean("hasTarget");
        s.tx = t.getDouble("tx");
        s.tz = t.getDouble("tz");
        return s;
    }

    private static void forget(Ship ship) {
        if (STATES.remove(ship) != null && ship.getDriver() instanceof ServerPlayer sp)
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(sp, new io.github.connerkward.boatautopilot.net.AutopilotCoursePayload(ship.getId(), false, 0f));
        ship.removeData(BoatAutopilot.AUTOPILOT_DATA.get());
    }

    public static void disengage(Ship ship, String reason) {
        boolean had = STATES.containsKey(ship) || ship.hasData(BoatAutopilot.AUTOPILOT_DATA.get());
        forget(ship);
        if (!had) return;
        ship.setLeft(false);
        ship.setRight(false);
        say(ship, "Autopilot disengaged: " + reason);
    }

    public static @Nullable String status(Ship ship) {
        State s = STATES.get(ship);
        if (s == null && ship.hasData(BoatAutopilot.AUTOPILOT_DATA.get())) return "saved course, resumes on the next tick";
        if (s == null) return null;
        return String.format("heading %.0f%s%s", CourseHold.yawToCompass(s.yaw),
                s.hasTarget ? String.format(" to %.0f,%.0f", s.tx, s.tz) : "", ship.getDriver() != null ? " (player at helm: trims sails, client applies the rudder)" : "");
    }

    /** A driver pressed a helm key. */
    public static void manualInput(Ship ship) {
        if (engaged(ship)) disengage(ship, "A or D pressed at the helm.");
    }

    /** Server tick, before Small Ships moves the hull. */
    public static void tick(Ship ship) {
        State s = STATES.get(ship);
        if (s == null && ship.hasData(BoatAutopilot.AUTOPILOT_DATA.get())) { // reloaded after unload/restart: resume the saved course
            s = fromTag(ship, ship.getData(BoatAutopilot.AUTOPILOT_DATA.get()));
            if (s == null) { ship.removeData(BoatAutopilot.AUTOPILOT_DATA.get()); return; }
            STATES.put(ship, s);
        }
        if (s == null) return;
        if (!enabled()) { forget(ship); return; }
        if (ship.isRemoved() || ship.isSinking() || ship.isSunken()) { forget(ship); return; }
        // tickCount < 5: right after a load the fluid state is not computed yet, so a resumed course would drop at once.
        if (!ship.isInWater() && ship.tickCount >= 5) { disengage(ship, "ship is out of the water."); return; }

        if (s.hasTarget) {
            if (CourseHold.arrived(ship.getX(), ship.getZ(), s.tx, s.tz, ARRIVE_RADIUS)) {
                if (ship instanceof Sailable sl) sl.setSailState((byte) 0);
                disengage(ship, "arrived.");
                return;
            }
            s.yaw = CourseHold.yawTo(ship.getX(), ship.getZ(), s.tx, s.tz);
        }

        // Grounding: sails set but the hull is not going anywhere. Stop, furl, hand back.
        double moved = Math.hypot(ship.getX() - s.lastX, ship.getZ() - s.lastZ);
        s.lastX = ship.getX();
        s.lastZ = ship.getZ();
        boolean underSail = ship instanceof Sailable sl && sl.getSailState() > 0;
        if (underSail && moved < STUCK_BLOCKS_PER_TICK) s.stuck++; else s.stuck = 0;
        if (s.stuck >= STUCK_TICKS) {
            ship.setSpeed(0.0F);
            if (ship instanceof Sailable sl) sl.setSailState((byte) 0);
            disengage(ship, "aground or blocked; sails furled.");
            return;
        }

        if (ship.getDriver() instanceof ServerPlayer driver) {
            // A player at the helm: their client is authoritative for the hull and applies the rudder from this course
            // (MM-D467, AutopilotCoursePayload). The server only keeps the course current and sends it.
            long now = ship.level().getGameTime();
            if (!driver.getUUID().equals(s.sentTo) || Math.abs(CourseHold.wrap(s.yaw - s.sentYaw)) > 0.5 || now - s.sentAt >= 20) {
                net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(driver,
                        new io.github.connerkward.boatautopilot.net.AutopilotCoursePayload(ship.getId(), true, (float) s.yaw));
                s.sentTo = driver.getUUID();
                s.sentYaw = s.yaw;
                s.sentAt = now;
            }
            return;
        }
        s.sentTo = null;

        CourseHold.Rudder r = CourseHold.steer(ship.getYRot(), ship.getRotSpeed(), s.yaw);
        ship.setLeft(r.left());
        ship.setRight(r.right());
    }

    private static void say(Ship ship, String msg) {
        BoatAutopilot.LOG.info("[tradewind_boat_autopilot] autopilot {}: {}", ship.getUUID().toString().substring(0, 8), msg);
        for (Entity p : ship.getPassengers()) if (p instanceof ServerPlayer sp) sp.sendSystemMessage(Component.literal(msg));
    }
}
