package com.offaxis.scene;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SkeletonTest {
    // Two joints: joint0 at origin (root), joint1 translated +2 on X, child of joint0.
    private static Skeleton twoJoint(AnimationChannel joint1Channel, float duration) {
        int[] parent = {-1, 0};
        Matrix4f[] ext = {new Matrix4f(), new Matrix4f()}; // identity external parent
        Vector3f[] bindT = {new Vector3f(0, 0, 0), new Vector3f(2, 0, 0)};
        Quaternionf[] bindR = {new Quaternionf(), new Quaternionf()};
        Vector3f[] bindS = {new Vector3f(1, 1, 1), new Vector3f(1, 1, 1)};
        // inverseBind = inverse of each joint's bind global
        Matrix4f[] inv = {
            new Matrix4f(),                                   // joint0 bind global = I
            new Matrix4f().translate(2, 0, 0).invert()        // joint1 bind global = T(2)
        };
        AnimationChannel[] ch = {null, joint1Channel};
        return new Skeleton(2, parent, ext, bindT, bindR, bindS, inv, ch, duration);
    }

    @Test
    void bindPoseYieldsIdentityPalette() {
        Skeleton s = twoJoint(null, 0f);
        Matrix4f[] out = {new Matrix4f(), new Matrix4f()};
        s.computePalette(0f, out);
        assertTrue(out[0].equals(new Matrix4f(), 1e-5f));
        assertTrue(out[1].equals(new Matrix4f(), 1e-5f));
    }

    @Test
    void rotatedChildMovesVertexAsExpected() {
        // joint1 rotates 90° about Z at all times
        Quaternionf rz = new Quaternionf().rotateZ((float) Math.PI / 2f);
        AnimationChannel spin = new AnimationChannel(new float[]{0f, 1f}, new Quaternionf[]{rz, rz});
        Skeleton s = twoJoint(spin, 1f);
        Matrix4f[] out = {new Matrix4f(), new Matrix4f()};
        s.computePalette(0.5f, out);
        // A bind-space vertex at (3,0,0) -> palette1 * v == (2,1,0)
        Vector3f v = new Vector3f(3, 0, 0);
        out[1].transformPosition(v);
        assertEquals(2f, v.x, 1e-4);
        assertEquals(1f, v.y, 1e-4);
        assertEquals(0f, v.z, 1e-4);
    }

    @Test
    void timeWrapsByDuration() {
        Quaternionf a = new Quaternionf();                              // identity at t=0
        Quaternionf b = new Quaternionf().rotateZ((float) Math.PI / 2f); // 90° at t=1
        AnimationChannel ch = new AnimationChannel(new float[]{0f, 1f}, new Quaternionf[]{a, b});
        Skeleton s = twoJoint(ch, 1f);
        Matrix4f[] out = {new Matrix4f(), new Matrix4f()};
        Matrix4f[] out2 = {new Matrix4f(), new Matrix4f()};
        s.computePalette(0f, out);
        s.computePalette(2f, out2); // 2 % 1 == 0 -> same as t=0
        assertTrue(out[1].equals(out2[1], 1e-5f));
    }
}
