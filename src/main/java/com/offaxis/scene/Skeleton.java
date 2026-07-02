package com.offaxis.scene;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** A joint hierarchy + one looping rotation clip. computePalette() produces the per-joint
 *  skinning matrices (globalPose · inverseBind) for a given time. Not thread-safe (reuses scratch). */
public class Skeleton {
    private final int jointCount;
    private final int[] parent;
    private final Matrix4f[] externalParent;
    private final Vector3f[] bindT, bindS;
    private final Quaternionf[] bindR;
    private final Matrix4f[] inverseBind;
    private final AnimationChannel[] channels;
    private final float duration;

    // scratch
    private final Matrix4f[] local, global;
    private final boolean[] computed;
    private final Quaternionf tmpRot = new Quaternionf();

    public Skeleton(int jointCount, int[] parent, Matrix4f[] externalParent,
                    Vector3f[] bindT, Quaternionf[] bindR, Vector3f[] bindS,
                    Matrix4f[] inverseBind, AnimationChannel[] channels, float duration) {
        this.jointCount = jointCount;
        this.parent = parent;
        this.externalParent = externalParent;
        this.bindT = bindT; this.bindR = bindR; this.bindS = bindS;
        this.inverseBind = inverseBind;
        this.channels = channels;
        this.duration = duration;
        this.local = new Matrix4f[jointCount];
        this.global = new Matrix4f[jointCount];
        for (int i = 0; i < jointCount; i++) { local[i] = new Matrix4f(); global[i] = new Matrix4f(); }
        this.computed = new boolean[jointCount];
    }

    public int jointCount() { return jointCount; }
    public float duration() { return duration; }

    public void computePalette(float time, Matrix4f[] out) {
        float t = 0f;
        if (duration > 0f) { t = time % duration; if (t < 0f) t += duration; }
        for (int j = 0; j < jointCount; j++) {
            if (channels[j] != null) channels[j].sample(t, tmpRot); else tmpRot.set(bindR[j]);
            local[j].identity().translate(bindT[j]).rotate(tmpRot).scale(bindS[j]);
            computed[j] = false;
        }
        for (int j = 0; j < jointCount; j++) resolve(j).mul(inverseBind[j], out[j]);
    }

    private Matrix4f resolve(int j) {
        if (computed[j]) return global[j];
        if (parent[j] < 0) externalParent[j].mul(local[j], global[j]);
        else resolve(parent[j]).mul(local[j], global[j]);
        computed[j] = true;
        return global[j];
    }
}
