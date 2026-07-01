package com.offaxis.scene;

import com.offaxis.Params;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EnvironmentTest {
    @Test
    void gridVertexCountMatchesSourceGeneration() {
        float[] v = Environment.buildGridVertices();
        // Must be a whole number of xyz triplets, and a whole number of line segments (pairs).
        assertEquals(0, v.length % 3, "xyz triplets");
        assertEquals(0, (v.length / 3) % 2, "line segment pairs");
        assertTrue(v.length > 0);
    }

    @Test
    void exponentialZLinesReachBackWall() {
        // With numZLines=20 and z = -d * t^1.5, the last horizontal must sit at z = -BOX_DEPTH_CM.
        float[] v = Environment.buildGridVertices();
        float minZ = Float.POSITIVE_INFINITY;
        for (int i = 2; i < v.length; i += 3) minZ = Math.min(minZ, v[i]);
        assertEquals(-Params.BOX_DEPTH_CM, minZ, 1e-3);
    }
}
