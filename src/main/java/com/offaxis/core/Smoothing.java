package com.offaxis.core;

import org.joml.Vector3f;
import org.joml.Vector3fc;

/** Exponential smoothing helper (THREE.Vector3.lerp analog). */
public final class Smoothing {
    private Smoothing() {}
    public static void lerp(Vector3f current, Vector3fc target, float alpha) {
        current.x += (target.x() - current.x) * alpha;
        current.y += (target.y() - current.y) * alpha;
        current.z += (target.z() - current.z) * alpha;
    }
}
