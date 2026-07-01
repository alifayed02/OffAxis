package com.offaxis.scene;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MaterialTest {
    @Test
    void glTFDefaultFactors() {
        Material m = new Material();
        assertArrayEquals(new float[]{1f, 1f, 1f, 1f}, m.baseColorFactor, 1e-6f);
        assertEquals(1f, m.metallicFactor, 1e-6);
        assertEquals(1f, m.roughnessFactor, 1e-6);
        assertEquals(1f, m.normalScale, 1e-6);
        assertEquals(1f, m.occlusionStrength, 1e-6);
        assertFalse(m.hasNormalMap);
    }
}
