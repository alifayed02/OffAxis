package com.offaxis.input;

import com.offaxis.Params;
import org.joml.Vector3f;

/** Shared mapping from a normalized face/cursor center + depth to a world-space head position.
 *  Mirrors the original demo's off-axis input mapping. Used by every HeadTracker. */
public final class HeadMapping {
    /** Parallax gain: head-movement -> virtual-head displacement. Live-tunable via ControlPanel
     *  (Params.headSensitivity, synced by App). Volatile so the webcam thread sees updates. */
    public static volatile float sensitivity = 1.0f;
    public static final float LIMIT = 50f;
    public static final float CALIBRATION = 4.5f;

    private HeadMapping() {}

    /** cx,cy are normalized [0,1] (0.5 = center); z is the head depth in cm. */
    public static Vector3f map(float cx, float cy, float z) {
        float wx = (0.5f - cx) * Params.SCREEN_WIDTH_CM * sensitivity;
        float wy = (0.5f - cy) * Params.SCREEN_HEIGHT_CM * sensitivity * 0.8f;
        return new Vector3f(clamp(wx, -LIMIT, LIMIT), clamp(wy, -LIMIT, LIMIT), z);
    }

    /** Estimate head depth from a normalized inter-eye distance. */
    public static float distanceToZ(float dPxNormalized) {
        if (dPxNormalized <= 0f) return 120f;
        return clamp(CALIBRATION / dPxNormalized, 15f, 120f);
    }

    private static float clamp(float v, float lo, float hi) { return Math.max(lo, Math.min(hi, v)); }
}
