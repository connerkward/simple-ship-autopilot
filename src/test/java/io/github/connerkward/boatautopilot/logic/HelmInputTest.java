package io.github.connerkward.boatautopilot.logic;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class HelmInputTest {
    @Test void noKeysFollowsTheCourse() {
        var r = HelmInput.decide(false, false, 0, 0, 40);
        assertTrue(r.right()); assertFalse(r.left()); assertFalse(r.manual());
        r = HelmInput.decide(false, false, 0, 0, -40);
        assertTrue(r.left()); assertFalse(r.right()); assertFalse(r.manual());
    }
    @Test void onCourseNoRudder() {
        var r = HelmInput.decide(false, false, 90, 0, 91);
        assertFalse(r.left()); assertFalse(r.right()); assertFalse(r.manual());
    }
    @Test void aOrDPassesThroughAndTakesTheWheel() {
        var r = HelmInput.decide(true, false, 0, 0, 40);
        assertTrue(r.left()); assertFalse(r.right()); assertTrue(r.manual());
        r = HelmInput.decide(false, true, 0, 0, -40);
        assertTrue(r.right()); assertFalse(r.left()); assertTrue(r.manual());
    }
}
