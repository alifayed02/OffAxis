package com.offaxis.input;

import com.offaxis.Params;
import org.joml.Vector3f;

/** Default tracker: mouse X/Y -> head X/Y, scroll -> head Z (via the shared HeadMapping). */
public class MouseHeadTracker implements HeadTracker {
    private final Vector3f target = new Vector3f(0, 0, Params.DEFAULT_HEAD_Z);
    private float z = Params.DEFAULT_HEAD_Z;

    public void update(double cursorNormX, double cursorNormY) {
        Vector3f m = HeadMapping.map((float) cursorNormX, (float) cursorNormY, z);
        target.set(m.x, m.y, z);
    }

    public void addScroll(double yOffset) {
        z = Math.max(15f, Math.min(120f, z - (float) yOffset * 2.0f));
        target.z = z;
    }

    @Override public boolean start() { return true; }
    @Override public Vector3f getTargetHead() { return target; }
    @Override public String name() { return "Mouse"; }
    @Override public void close() { }
}
