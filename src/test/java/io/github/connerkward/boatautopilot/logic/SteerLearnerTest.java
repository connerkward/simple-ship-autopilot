package io.github.connerkward.boatautopilot.logic;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class SteerLearnerTest {
    @Test void correctWiringNeverFlips() {
        var l = new SteerLearner(1);
        for (int i = 0; i < 1000; i++) assertEquals(SteerLearner.Result.OK, l.update(60, 0.4, 5)); // turning toward the target
        assertEquals(1, l.sign());
    }
    @Test void flipsAfterWindowOfTurningAway() {
        var l = new SteerLearner(1);
        SteerLearner.Result r = SteerLearner.Result.OK;
        int ticks = 0;
        while (r == SteerLearner.Result.OK && ticks < 500) { r = l.update(60, -0.4, 5); ticks++; }
        assertEquals(SteerLearner.Result.FLIPPED, r);
        assertEquals(SteerLearner.WINDOW_TICKS, ticks);
        assertEquals(-1, l.sign());
    }
    @Test void slowShipOrSmallErrorNeverLearns() {
        var l = new SteerLearner(1);
        for (int i = 0; i < 1000; i++) {
            assertEquals(SteerLearner.Result.OK, l.update(60, -0.4, 0.2));
            assertEquals(SteerLearner.Result.OK, l.update(5, -0.4, 5));
        }
    }
    @Test void givesUpAfterMaxFlips() {
        var l = new SteerLearner(1);
        int flipped = 0; boolean gaveUp = false;
        for (int i = 0; i < 1000 && !gaveUp; i++) {
            var r = l.update(60, -0.4, 5);
            if (r == SteerLearner.Result.FLIPPED) flipped++;
            if (r == SteerLearner.Result.GAVE_UP) gaveUp = true;
        }
        assertEquals(SteerLearner.MAX_FLIPS, flipped);
        assertTrue(gaveUp);
    }
}
