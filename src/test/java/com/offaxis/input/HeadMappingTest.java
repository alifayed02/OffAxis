package com.offaxis.input;

import com.offaxis.Params;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class HeadMappingTest {
    @Test
    void centerMapsToZeroXY() {
        Vector3f h = HeadMapping.map(0.5f, 0.5f, 60f);
        assertEquals(0f, h.x, 1e-5);
        assertEquals(0f, h.y, 1e-5);
        assertEquals(60f, h.z, 1e-5);
    }

    @Test
    void leftOfCenterGivesPositiveX() {
        assertTrue(HeadMapping.map(0.4f, 0.5f, 60f).x > 0f);
    }

    @Test
    void xyClamped() {
        Vector3f h = HeadMapping.map(-5f, 5f, 60f);
        assertEquals(50f, h.x, 1e-5);
        assertEquals(-50f, h.y, 1e-5);
    }

    @Test
    void distanceToZClamps() {
        assertEquals(15f, HeadMapping.distanceToZ(1.0f), 1e-5);   // 4.5/1.0=4.5 -> clamp lo 15
        assertEquals(120f, HeadMapping.distanceToZ(0.01f), 1e-5); // 4.5/0.01=450 -> clamp hi 120
        assertEquals(45f, HeadMapping.distanceToZ(0.1f), 1e-5);   // 4.5/0.1=45
        assertEquals(120f, HeadMapping.distanceToZ(0f), 1e-5);    // guard
    }
}
