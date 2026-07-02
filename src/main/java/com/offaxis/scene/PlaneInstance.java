package com.offaxis.scene;

import org.joml.Matrix4f;

/** One flying plane: position, speed, animation phase, and per-frame model matrix + joint palette. */
public class PlaneInstance {
    public float x, y, z, speed, phase;
    public final Matrix4f model = new Matrix4f();
    public Matrix4f[] palette;
}
