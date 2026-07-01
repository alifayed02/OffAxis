package com.offaxis.render;

import com.offaxis.Params;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CameraTest {
    /** Reference impl of Three.js makePerspective(left,right,top,bottom,near,far). */
    private static Matrix4f reference(float head_x, float head_y, float head_z) {
        float halfW = Params.SCREEN_WIDTH_CM / 2f, halfH = Params.SCREEN_HEIGHT_CM / 2f;
        float scale = Params.NEAR / head_z;
        float left = (-halfW - head_x) * scale, right = (halfW - head_x) * scale;
        float bottom = (-halfH - head_y) * scale, top = (halfH - head_y) * scale;
        float n = Params.NEAR, f = Params.FAR;
        // Column-major OpenGL frustum matrix.
        Matrix4f m = new Matrix4f();
        m.m00(2 * n / (right - left));
        m.m11(2 * n / (top - bottom));
        m.m20((right + left) / (right - left));
        m.m21((top + bottom) / (top - bottom));
        m.m22(-(f + n) / (f - n));
        m.m23(-1f);
        m.m32(-2f * f * n / (f - n));
        m.m33(0f);
        return m;
    }

    private static void assertMatrixEquals(Matrix4f a, Matrix4f b) {
        float[] ea = new float[16], eb = new float[16];
        a.get(ea); b.get(eb);
        for (int i = 0; i < 16; i++) assertEquals(ea[i], eb[i], 1e-4, "element " + i);
    }

    private static final float ASPECT = Params.SCREEN_WIDTH_CM / Params.SCREEN_HEIGHT_CM;

    @Test
    void centeredHeadMatchesReference() {
        Camera cam = new Camera();
        cam.updateOffAxis(new Vector3f(0, 0, 60), ASPECT);
        assertMatrixEquals(reference(0, 0, 60), cam.projection());
    }

    @Test
    void offsetHeadMatchesReference() {
        Camera cam = new Camera();
        cam.updateOffAxis(new Vector3f(12, -8, 45), ASPECT);
        assertMatrixEquals(reference(12, -8, 45), cam.projection());
    }

    @Test
    void viewTranslatesByNegativeHead() {
        Camera cam = new Camera();
        cam.updateOffAxis(new Vector3f(5, 7, 60), ASPECT);
        Vector3f origin = new Vector3f(5, 7, 60).mulPosition(cam.view());
        // Head position maps to the view-space origin.
        assertEquals(0f, origin.x, 1e-4);
        assertEquals(0f, origin.y, 1e-4);
        assertEquals(0f, origin.z, 1e-4);
    }

    @Test
    void nearZeroHeadIsIgnored() {
        Camera cam = new Camera();
        cam.updateOffAxis(new Vector3f(0, 0, 60), ASPECT);
        Matrix4f before = new Matrix4f(cam.projection());
        cam.updateOffAxis(new Vector3f(0, 0, 0.05f), ASPECT); // below guard
        assertMatrixEquals(before, cam.projection());
    }
}
