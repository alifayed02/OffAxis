package com.offaxis.input;

import com.offaxis.Params;
import org.joml.Vector3f;

/** Default tracker: mouse X/Y -> head X/Y, scroll -> head Z. Reproduces the source mapping shape. */
public class MouseHeadTracker implements HeadTracker {
    private static final float SENSITIVITY = 2.5f;
    private static final float LIMIT = 50f;

    private final Vector3f target = new Vector3f(0, 0, Params.DEFAULT_HEAD_Z);

    public void update(double cursorNormX, double cursorNormY) {
        float wx = (float) (0.5 - cursorNormX) * Params.SCREEN_WIDTH_CM * SENSITIVITY;
        float wy = (float) (0.5 - cursorNormY) * Params.SCREEN_HEIGHT_CM * SENSITIVITY * 0.8f;
        target.x = clamp(wx, -LIMIT, LIMIT);
        target.y = clamp(wy, -LIMIT, LIMIT);
    }

    public void addScroll(double yOffset) {
        target.z = clamp(target.z - (float) yOffset * 2.0f, 15f, 120f);
    }

    @Override public Vector3f getTargetHead() { return target; }

    private static float clamp(float v, float lo, float hi) { return Math.max(lo, Math.min(hi, v)); }
}
