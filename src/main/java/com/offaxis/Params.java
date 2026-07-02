package com.offaxis;

/** Mutable tunable state + project config constants (verbatim from the source demo). */
public class Params {
    public static final float SCREEN_WIDTH_CM = 30.0f;
    public static final float SCREEN_HEIGHT_CM = 20.0f;
    public static final float BOX_DEPTH_CM = 80.0f;
    public static final float DEFAULT_HEAD_Z = 60.0f;
    public static final float NEAR = 0.5f;
    public static final float FAR = 1000.0f;

    // Swarm tunables (App.PlaneSwarm reads these each frame; ControlPanel edits them).
    public int planeCount = 7;
    public float planeScale = 0.15f;   // multiplies the model's fit-to-~22-units normalize
    public float speedMin = 18f;       // cm/s toward the viewer (+Z)
    public float speedMax = 36f;
    public float flightYaw = 0f;       // radians, live orientation tuning
    public float flightPitch = 0f;     // radians, live orientation tuning
    public float planeMetalness = 0.15f;
    public float headSensitivity = 1.0f; // parallax gain for head tracking (HeadMapping.sensitivity)
    public float lightIntensity = 5000f;
    public float ambientIntensity = 5.0f;
}
