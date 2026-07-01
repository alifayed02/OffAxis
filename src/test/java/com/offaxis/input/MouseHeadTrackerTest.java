package com.offaxis.input;

import com.offaxis.Params;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MouseHeadTrackerTest {
    @Test
    void centerCursorGivesZeroXY() {
        MouseHeadTracker t = new MouseHeadTracker();
        t.update(0.5, 0.5);
        Vector3f h = t.getTargetHead();
        assertEquals(0f, h.x, 1e-5);
        assertEquals(0f, h.y, 1e-5);
        assertEquals(Params.DEFAULT_HEAD_Z, h.z, 1e-5);
    }

    @Test
    void leftOfCenterGivesPositiveX() {
        MouseHeadTracker t = new MouseHeadTracker();
        t.update(0.4, 0.5);
        assertTrue(t.getTargetHead().x > 0f);
    }

    @Test
    void xyAreClamped() {
        MouseHeadTracker t = new MouseHeadTracker();
        t.update(-5.0, 5.0); // way off screen both directions
        Vector3f h = t.getTargetHead();
        assertEquals(50f, h.x, 1e-5);
        assertEquals(-50f, h.y, 1e-5);
    }

    @Test
    void scrollChangesZWithinClamp() {
        MouseHeadTracker t = new MouseHeadTracker();
        t.addScroll(100); // large positive
        assertEquals(15f, t.getTargetHead().z, 1e-5);
        MouseHeadTracker t2 = new MouseHeadTracker();
        t2.addScroll(-100); // large negative
        assertEquals(120f, t2.getTargetHead().z, 1e-5);
    }
}
