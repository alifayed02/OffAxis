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
    private long lastLog = 0;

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
        try {
            while (running) {
                try {
                    FaceTracker.Face f = face.detect();
                    faceDetected = f.found();
                    if (f.found()) {
                        Vector3f m = HeadMapping.map(f.cx(), f.cy(), HeadMapping.distanceToZ(f.dPx()));
                        synchronized (lock) { target.set(m); }
                        long now = System.currentTimeMillis();
                        if (now - lastLog > 1000) {
                            lastLog = now;
                            System.out.printf("[HEADTRACK] face cx=%.3f cy=%.3f dPx=%.4f -> target=(%.1f, %.1f, %.1f)%n",
                                    f.cx(), f.cy(), f.dPx(), m.x, m.y, m.z);
                        }
                    } else {
                        Thread.sleep(10); // no frame/face this tick — avoid busy-spinning a core
                    }
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    break;
                } catch (Throwable t) {
                    faceDetected = false;
                    try { Thread.sleep(10); } catch (InterruptedException ignored) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
        } finally {
            // Release the camera on THIS thread only, after the last detect() returns —
            // never concurrently with an in-flight native cap.read().
            face.close();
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
        boolean hadThread = thread != null;
        running = false;
        Thread t = thread;
        if (t != null) {
            try { t.join(1000); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
            thread = null;
        }
        if (!hadThread) {
            // No capture thread owns the camera (start() failed or was never called) — close directly.
            face.close();
        }
        faceDetected = false;
    }
}
