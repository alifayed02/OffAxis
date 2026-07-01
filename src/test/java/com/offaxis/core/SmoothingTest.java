package com.offaxis.core;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SmoothingTest {
    @Test
    void lerpMovesFractionTowardTarget() {
        Vector3f cur = new Vector3f(0, 0, 0);
        Smoothing.lerp(cur, new Vector3f(10, 20, -30), 0.1f);
        assertEquals(1f, cur.x, 1e-5);
        assertEquals(2f, cur.y, 1e-5);
        assertEquals(-3f, cur.z, 1e-5);
    }

    @Test
    void repeatedLerpConverges() {
        Vector3f cur = new Vector3f(0, 0, 0);
        Vector3f tgt = new Vector3f(100, 0, 0);
        for (int i = 0; i < 200; i++) Smoothing.lerp(cur, tgt, 0.1f);
        assertEquals(100f, cur.x, 1e-2);
    }
}
