package com.offaxis;

/** Mutable tunable state + project config constants (verbatim from the source demo). */
public class Params {
    public static final float SCREEN_WIDTH_CM = 30.0f;
    public static final float SCREEN_HEIGHT_CM = 20.0f;
    public static final float BOX_DEPTH_CM = 80.0f;
    public static final float DEFAULT_HEAD_Z = 60.0f;
    public static final float NEAR = 0.5f;
    public static final float FAR = 1000.0f;

    // Defaults match the initial model (Basic Plane); App.applyModelDefaults resets these per model.
    public String currentModel = "Basic Plane";
    public float modelScale = 0.57f;
    public float modelRotX = (float) (Math.PI / 2.0); // 90° — the plane's upright orientation
    public float modelRotY = 0f;
    public float modelRotZ = 0f;
    public float modelZ = 5.0f;
    public float modelY = 9.0f;
    public float modelMetalness = 0.15f; // scales material metalness (low = matte; the plane is wood, not metal)
    public float lightIntensity = 5000f;
    public float ambientIntensity = 5.0f;
}
