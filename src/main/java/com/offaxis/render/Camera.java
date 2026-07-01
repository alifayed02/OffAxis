package com.offaxis.render;

import com.offaxis.Params;
import org.joml.Matrix4f;
import org.joml.Vector3fc;

/** Off-axis projection: asymmetric frustum with apex at the tracked head, screen at z=0. */
public class Camera {
    private final Matrix4f projection = new Matrix4f();
    private final Matrix4f view = new Matrix4f();
    private final org.joml.Vector3f position = new org.joml.Vector3f();

    public void updateOffAxis(Vector3fc head, float aspect) {
        float dist = head.z();
        if (dist < 0.1f) return; // guard: matches source `if (dist < 0.1) return;`

        float halfW = Params.SCREEN_WIDTH_CM / 2f;
        float halfH = halfW / aspect; // derive vertical extent from render aspect => no stretch
        float scale = Params.NEAR / dist;

        float left = (-halfW - head.x()) * scale;
        float right = (halfW - head.x()) * scale;
        float bottom = (-halfH - head.y()) * scale;
        float top = (halfH - head.y()) * scale;

        position.set(head.x(), head.y(), head.z());
        projection.setFrustum(left, right, bottom, top, Params.NEAR, Params.FAR);
        // Camera positioned at head, looking down -Z: view = inverse(translate(head)).
        view.identity().translate(-head.x(), -head.y(), -head.z());
    }

    public Matrix4f projection() { return projection; }
    public Matrix4f view() { return view; }
    public Matrix4f viewProjection() { return new Matrix4f(projection).mul(view); }
    public org.joml.Vector3fc position() { return position; }
}
