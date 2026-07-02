package com.offaxis;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ParamsTest {
    @Test
    void defaultsMatchSource() {
        Params p = new Params();
        assertEquals("Fortnite Plane", p.currentModel);
        assertEquals(1.0f, p.modelScale, 1e-6);
        assertEquals(0f, p.modelRotX, 1e-6);
        assertEquals(-1.6f, p.modelRotY, 1e-6);
        assertEquals(0f, p.modelRotZ, 1e-6);
        assertEquals(5.0f, p.modelZ, 1e-6);
        assertEquals(9.0f, p.modelY, 1e-6);
        assertEquals(0.5f, p.modelMetalness, 1e-6);
        assertEquals(5000f, p.lightIntensity, 1e-6);
        assertEquals(5.0f, p.ambientIntensity, 1e-6);
    }

    @Test
    void configConstants() {
        assertEquals(30.0f, Params.SCREEN_WIDTH_CM, 1e-6);
        assertEquals(20.0f, Params.SCREEN_HEIGHT_CM, 1e-6);
        assertEquals(80.0f, Params.BOX_DEPTH_CM, 1e-6);
        assertEquals(60.0f, Params.DEFAULT_HEAD_Z, 1e-6);
        assertEquals(0.5f, Params.NEAR, 1e-6);
        assertEquals(1000.0f, Params.FAR, 1e-6);
    }
}
