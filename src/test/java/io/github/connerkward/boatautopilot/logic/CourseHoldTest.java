package io.github.connerkward.boatautopilot.logic;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class CourseHoldTest {
    @Test void onCourseNoWheel() { assertEquals(0.0, CourseHold.demand(90, 0, 91)); }
    @Test void positiveWhenWantedYawIsHigher() { assertTrue(CourseHold.demand(0, 0, 20) > 0); }
    @Test void negativeWhenWantedYawIsLower() { assertTrue(CourseHold.demand(0, 0, -20) < 0); }
    @Test void fullLockAtLargeError() { assertEquals(1.0, CourseHold.demand(0, 0, 120)); assertEquals(-1.0, CourseHold.demand(0, 0, -120)); }
    @Test void proportionalBelowFullLock() { assertEquals(0.5, CourseHold.demand(0, 0, 15), 1e-9); }
    @Test void takesShortWayAcrossWrap() {
        assertTrue(CourseHold.demand(170, 0, -170) > 0);   // 20 degrees through 180
        assertTrue(CourseHold.demand(-170, 0, 170) < 0);
    }
    @Test void lookaheadEasesOffWhileStillSwinging() {
        // 20 deg off, already turning +3 deg/tick: predicted overshoot -> counter-steer
        assertTrue(CourseHold.demand(0, 3, 20) < 0);
    }
    @Test void yawToMatchesMinecraftConvention() {
        assertEquals(0, CourseHold.yawTo(0, 0, 0, 10), 1e-9);    // +z is south, yaw 0
        assertEquals(-90, CourseHold.yawTo(0, 0, 10, 0), 1e-9);  // +x is east, yaw -90
        assertEquals(180, Math.abs(CourseHold.yawTo(0, 0, 0, -10)), 1e-9);
        assertEquals(-90, CourseHold.yawOf(1, 0), 1e-9);
    }
    @Test void compassRoundTrip() {
        assertEquals(0, CourseHold.yawToCompass(180), 1e-9);
        assertEquals(90, CourseHold.yawToCompass(-90), 1e-9);
        assertEquals(-90, CourseHold.compassToYaw(90), 1e-9);
        for (double c = 0; c < 360; c += 17) assertEquals(c, CourseHold.yawToCompass(CourseHold.compassToYaw(c)), 1e-9);
    }
    @Test void arrival() {
        assertTrue(CourseHold.arrived(0, 0, 3, 4, 5));
        assertFalse(CourseHold.arrived(0, 0, 3, 4, 4.9));
    }
    @Test void snapAxis() {
        assertArrayEquals(new int[] {1, 0}, CourseHold.snapAxis(0.9, 0.3));
        assertArrayEquals(new int[] {0, -1}, CourseHold.snapAxis(-0.2, -0.8));
    }
}
