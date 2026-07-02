package com.offaxis.core;

import org.lwjgl.glfw.GLFWErrorCallback;
import org.lwjgl.opengl.GL;

import java.util.function.BiConsumer;
import java.util.function.DoubleConsumer;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.system.MemoryUtil.NULL;

/** Owns the GLFW window and OpenGL 3.3 core context. Knows nothing about scenes. */
public class Window {
    private final int initialWidth, initialHeight;
    private final String title;
    private long handle;
    private int fbWidth, fbHeight;

    private boolean fullscreen = false;
    private int windowedX, windowedY, windowedW, windowedH;

    private DoubleConsumer scrollCb = y -> {};
    private BiConsumer<Integer, Integer> resizeCb = (w, h) -> {};
    private Runnable toggleCb = () -> {};
    private Runnable recenterCb = () -> {};

    public Window(int width, int height, String title) {
        this.initialWidth = width;
        this.initialHeight = height;
        this.title = title;
    }

    public void init() {
        GLFWErrorCallback.createPrint(System.err).set();
        if (!glfwInit()) throw new IllegalStateException("Unable to initialize GLFW");

        glfwDefaultWindowHints();
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 3);
        glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE);
        glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, GLFW_TRUE);
        glfwWindowHint(GLFW_SAMPLES, 4);
        glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);

        handle = glfwCreateWindow(initialWidth, initialHeight, title, NULL, NULL);
        if (handle == NULL) throw new RuntimeException("Failed to create GLFW window (need GL 3.3 core)");

        glfwMakeContextCurrent(handle);
        glfwSwapInterval(1);
        GL.createCapabilities();

        glfwSetFramebufferSizeCallback(handle, (win, w, h) -> {
            fbWidth = w; fbHeight = h;
            resizeCb.accept(w, h);
        });
        glfwSetScrollCallback(handle, (win, xo, yo) -> scrollCb.accept(yo));
        glfwSetKeyCallback(handle, (win, key, sc, action, mods) -> {
            if (key == GLFW_KEY_ESCAPE && action == GLFW_PRESS) glfwSetWindowShouldClose(win, true);
            if (key == GLFW_KEY_F && action == GLFW_PRESS) toggleFullscreen();
            if (key == GLFW_KEY_T && action == GLFW_PRESS) toggleCb.run();
            if (key == GLFW_KEY_C && action == GLFW_PRESS) recenterCb.run();
        });

        int[] w = new int[1], h = new int[1];
        glfwGetFramebufferSize(handle, w, h);
        fbWidth = w[0]; fbHeight = h[0];

        glfwShowWindow(handle);
    }

    public void toggleFullscreen() {
        if (!fullscreen) {
            int[] x = new int[1], y = new int[1], w = new int[1], h = new int[1];
            glfwGetWindowPos(handle, x, y);
            glfwGetWindowSize(handle, w, h);
            windowedX = x[0]; windowedY = y[0]; windowedW = w[0]; windowedH = h[0];
            long mon = glfwGetPrimaryMonitor();
            var mode = glfwGetVideoMode(mon);
            glfwSetWindowMonitor(handle, mon, 0, 0, mode.width(), mode.height(), mode.refreshRate());
            fullscreen = true;
        } else {
            glfwSetWindowMonitor(handle, NULL, windowedX, windowedY, windowedW, windowedH, 0);
            fullscreen = false;
        }
        glfwSwapInterval(1);
    }

    public void onScroll(DoubleConsumer cb) { this.scrollCb = cb; }
    public void onFramebufferResize(BiConsumer<Integer, Integer> cb) { this.resizeCb = cb; }
    public void onToggleTracker(Runnable cb) { this.toggleCb = cb; }
    public void onRecenter(Runnable cb) { this.recenterCb = cb; }

    public boolean shouldClose() { return glfwWindowShouldClose(handle); }
    public void pollEvents() { glfwPollEvents(); }
    public void swapBuffers() { glfwSwapBuffers(handle); }
    public long handle() { return handle; }
    public int framebufferWidth() { return fbWidth; }
    public int framebufferHeight() { return fbHeight; }

    public void destroy() {
        glfwDestroyWindow(handle);
        glfwTerminate();
    }
}
