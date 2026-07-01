package com.offaxis.core;

import static org.lwjgl.glfw.GLFW.glfwGetTime;

/** Frame clock (THREE.Clock analog). Requires an initialized GLFW context. */
public class Time {
    private double last = glfwGetTime();
    private float delta = 0f;

    public void update() {
        double now = glfwGetTime();
        delta = (float) (now - last);
        last = now;
    }
    public float delta() { return delta; }
    public float elapsed() { return (float) glfwGetTime(); }
}
