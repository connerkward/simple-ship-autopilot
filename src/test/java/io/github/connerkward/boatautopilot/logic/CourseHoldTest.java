package io.github.connerkward.boatautopilot.logic;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class CourseHoldTest {
    @Test void onCourseNoRudder() {
        var r = CourseHold.steer(90, 0, 91);
        assertFalse(r.left()); assertFalse(r.right());
    }
    @Test void rightWhenWantedYawIsHigher() {
        var r = CourseHold.steer(0, 0, 40);
        assertTrue(r.right()); assertFalse(r.left());
    }
    @Test void leftWhenWantedYawIsLower() {
        var r = CourseHold.steer(0, 0, -40);
        assertTrue(r.left()); assertFalse(r.right());
    }
    @Test void takesShortWayAcrossWrap() {
        var r = CourseHold.steer(170, 0, -170); // 20 degrees to the right through 180
        assertTrue(r.right());
        r = CourseHold.steer(-170, 0, 170);
        assertTrue(r.left());
    }
    @Test void lookaheadCentresRudderWhileStillSwinging() {
        // 20 deg off but already turning right at 3 deg/tick: predicted overshoot, so ease off / counter
        var r = CourseHold.steer(0, 4, 20);
        assertFalse(r.right());
        assertTrue(r.left());
    }
    @Test void yawToMatchesMinecraftConvention() {
        assertEquals(0, CourseHold.yawTo(0, 0, 0, 10), 1e-9);    // +z is south, yaw 0
        assertEquals(-90, CourseHold.yawTo(0, 0, 10, 0), 1e-9);  // +x is east, yaw -90
        assertEquals(180, Math.abs(CourseHold.yawTo(0, 0, 0, -10)), 1e-9);
    }
    @Test void compassRoundTrip() {
        assertEquals(0, CourseHold.yawToCompass(180), 1e-9);   // yaw 180 faces north
        assertEquals(90, CourseHold.yawToCompass(-90), 1e-9);  // yaw -90 faces east
        assertEquals(-90, CourseHold.compassToYaw(90), 1e-9);
        assertEquals(0, CourseHold.wrap(CourseHold.compassToYaw(0) - 180), 1e-9);
    }
    @Test void arrival() {
        assertTrue(CourseHold.arrived(0, 0, 3, 4, 6));
        assertFalse(CourseHold.arrived(0, 0, 30, 40, 6));
    }
}
