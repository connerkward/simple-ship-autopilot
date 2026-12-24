package io.github.connerkward.boatautopilot.logic;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class StallDetectorTest {
    @Test void cruisingNeverStalls() {
        var d = new StallDetector();
        for (int i = 0; i < 2000; i++) assertEquals(StallDetector.Result.OK, d.update(6));
    }
    @Test void stallsAfterMovingThenStopping() {
        var d = new StallDetector();
        for (int i = 0; i < 50; i++) d.update(5);
        StallDetector.Result r = StallDetector.Result.OK; int t = 0;
        while (r == StallDetector.Result.OK && t < 1000) { r = d.update(0.0); t++; }
        assertEquals(StallDetector.Result.STALLED, r);
        assertEquals(StallDetector.STALL_TICKS, t);
    }
    @Test void briefSlowdownIsNotAStall() {
        var d = new StallDetector();
        d.update(5);
        for (int i = 0; i < 60; i++) assertEquals(StallDetector.Result.OK, d.update(0.0));
        for (int i = 0; i < 60; i++) assertEquals(StallDetector.Result.OK, d.update(3.0));
        for (int i = 0; i < 60; i++) assertEquals(StallDetector.Result.OK, d.update(0.0));
    }
    @Test void neverMovedIsReportedOnceNotAStall() {
        var d = new StallDetector(); int never = 0;
        for (int i = 0; i < 2000; i++) {
            var r = d.update(0.0);
            assertNotEquals(StallDetector.Result.STALLED, r);
            if (r == StallDetector.Result.NEVER_MOVED) never++;
        }
        assertEquals(1, never);
    }
}
