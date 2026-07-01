package com.offaxis.input;

import com.offaxis.Params;
import org.joml.Vector3f;

/** Head tracker driven by the webcam via OpenCV/YuNet on a background thread. */
public class WebcamHeadTracker implements HeadTracker {
    private final FaceTracker face = new FaceTracker();
    private final Object lock = new Object();
    private final Vector3f target = new Vector3f(0, 0, Params.DEFAULT_HEAD_Z);
    private volatile boolean running = false;
    private volatile boolean faceDetected = false;
    private Thread thread;

    @Override
    public boolean start() {
        if (running) return true;
        if (!face.open()) return false;
        running = true;
        thread = new Thread(this::loop, "webcam-head-tracker");
        thread.setDaemon(true);
        thread.start();
        return true;
    }

    private void loop() {
        while (running) {
            try {
                FaceTracker.Face f = face.detect();
                faceDetected = f.found();
                if (f.found()) {
                    Vector3f m = HeadMapping.map(f.cx(), f.cy(), HeadMapping.distanceToZ(f.dPx()));
                    synchronized (lock) { target.set(m); }
                }
            } catch (Throwable t) {
                faceDetected = false; // never let the thread die on a transient error
            }
        }
    }

    @Override
    public Vector3f getTargetHead() {
        synchronized (lock) { return new Vector3f(target); }
    }

    public boolean faceDetected() { return faceDetected; }

    @Override public String name() { return "Webcam"; }

    @Override
    public void close() {
        running = false;
        if (thread != null) {
            try { thread.join(500); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
            thread = null;
        }
        face.close();
        faceDetected = false;
    }
}
