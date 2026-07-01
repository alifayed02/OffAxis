package com.offaxis.render;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ShadowMapTest {
    @Test
    void targetProjectsToClipCenter() {
        Vector3f light = new Vector3f(0, 20, 10);
        Vector3f target = new Vector3f(0, 0, 0);
        Matrix4f m = ShadowMap.computeLightViewProj(light, target, (float) Math.toRadians(70), 1f, 300f);
        // The look-at target maps to the center of the light's image (NDC x=y=0).
        Vector3f ndc = new Vector3f(target).mulProject(m);
        assertEquals(0f, ndc.x, 1e-4);
        assertEquals(0f, ndc.y, 1e-4);
        assertTrue(ndc.z > -1.0001f && ndc.z < 1.0001f, "target within depth range");
    }

    @Test
    void offAxisPointShiftsInClip() {
        Vector3f light = new Vector3f(0, 20, 10);
        Vector3f target = new Vector3f(0, 0, 0);
        Matrix4f m = ShadowMap.computeLightViewProj(light, target, (float) Math.toRadians(70), 1f, 300f);
        // A point to the world +X of the target should land on one consistent side in the light's clip X.
        Vector3f ndc = new Vector3f(8, 0, 0).mulProject(m);
        assertTrue(Math.abs(ndc.x) > 1e-3, "off-axis point is not centered");
    }
}
