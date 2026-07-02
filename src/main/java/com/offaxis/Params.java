package com.offaxis;

/** Mutable tunable state + project config constants (verbatim from the source demo). */
public class Params {
    public static final float SCREEN_WIDTH_CM = 30.0f;
    public static final float SCREEN_HEIGHT_CM = 20.0f;
    public static final float BOX_DEPTH_CM = 80.0f;
    public static final float DEFAULT_HEAD_Z = 60.0f;
    public static final float NEAR = 0.5f;
    public static final float FAR = 1000.0f;

    // Defaults match the initial model (Fortnite Plane); App.applyModelDefaults resets these per model.
    public String currentModel = "Fortnite Plane";
    public float modelScale = 1.0f;
    public float modelRotX = 0f;
    public float modelRotY = -1.6f;
    public float modelRotZ = 0f;
    public float modelZ = 5.0f;
    public float modelY = 9.0f;
    public float modelMetalness = 0.5f; // scales material metalness (0 = matte dielectric, 1 = as authored)
    public float lightIntensity = 5000f;
    public float ambientIntensity = 5.0f;
}
