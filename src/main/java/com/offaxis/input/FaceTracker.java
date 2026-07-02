package com.offaxis.input;

import org.bytedeco.javacpp.indexer.FloatIndexer;
import org.bytedeco.opencv.opencv_core.Mat;
import org.bytedeco.opencv.opencv_core.Size;
import org.bytedeco.opencv.opencv_objdetect.FaceDetectorYN;
import org.bytedeco.opencv.opencv_videoio.VideoCapture;

/** OpenCV webcam capture + YuNet face detection. The landmark->Face math (fromLandmarks)
 *  is pure and unit-tested; the OpenCV I/O (open/detect/close) is runtime-verified. */
public class FaceTracker {
    public record Face(float cx, float cy, float dPx, boolean found) {}
    private static final Face NOT_FOUND = new Face(0.5f, 0.5f, 0f, false);

    private static final String MODEL = "models/face_detection_yunet.onnx";

    private VideoCapture cap;
    private FaceDetectorYN detector;
    private final Mat frame = new Mat();
    private final Mat small = new Mat();
    private final Mat faces = new Mat();

    private long lastLog = 0;
    private int detCount = 0;
    private long detWindowStart = System.currentTimeMillis();
    private void logThrottled(String msg) {
        long now = System.currentTimeMillis();
        if (now - lastLog > 1000) { lastLog = now; System.out.println("[HEADTRACK] " + msg); }
    }

    /** Pure: YuNet eye landmarks (pixels) -> normalized, mirrored Face. */
    public static Face fromLandmarks(float rEyeX, float rEyeY, float lEyeX, float lEyeY, int frameW, int frameH) {
        float midX = (rEyeX + lEyeX) / 2f;
        float midY = (rEyeY + lEyeY) / 2f;
        float cx = 1f - midX / frameW;   // mirror horizontally (front-facing camera)
        float cy = midY / frameH;
        float dx = rEyeX - lEyeX, dy = rEyeY - lEyeY;
        float dPx = (float) Math.sqrt(dx * dx + dy * dy) / frameW;
        return new Face(cx, cy, dPx, true);
    }

    public boolean open() {
        try {
            cap = new VideoCapture(0);
            System.out.println("[HEADTRACK] VideoCapture(0).isOpened()=" + cap.isOpened());
            if (!cap.isOpened()) { close(); return false; }
            detector = FaceDetectorYN.create(MODEL, "", new Size(320, 320));
            // Default score_threshold (0.9) is too strict for a live webcam feed — it filters out
            // most frames' detections. Lower it so faces are detected consistently.
            if (detector != null && !detector.isNull()) detector.setScoreThreshold(0.6f);
            boolean ok = detector != null && !detector.isNull();
            System.out.println("[HEADTRACK] YuNet FaceDetectorYN loaded=" + ok + " (model=" + MODEL + ")");
            if (!ok) { close(); return false; }
            return true;
        } catch (Throwable t) {
            System.err.println("[HEADTRACK] FaceTracker.open failed: " + t);
            close();
            return false;
        }
    }

    /** Grab a frame, detect the largest face, return its normalized Face (or NOT_FOUND). */
    public Face detect() {
        if (cap == null || detector == null) return NOT_FOUND;
        try {
            if (!cap.read(frame) || frame.empty()) { logThrottled("detect: NO FRAME (cap.read failed or empty)"); return NOT_FOUND; }
            // Downscale to ~640 wide before detection: YuNet is tuned for small inputs, and running it on
            // full 1080p is slow (low detection FPS -> choppy tracking). Landmarks come back in the resized
            // space; fromLandmarks normalizes by detW/detH so the mapping is unchanged.
            int detW = 640;
            int detH = Math.max(1, Math.round(frame.rows() * (640f / frame.cols())));
            org.bytedeco.opencv.global.opencv_imgproc.resize(frame, small, new Size(detW, detH));
            detector.setInputSize(new Size(detW, detH));
            detector.detect(small, faces);

            detCount++;
            long now = System.currentTimeMillis();
            if (now - detWindowStart >= 1000) {
                System.out.println("[HEADTRACK] detect FPS=" + detCount + " (input " + detW + "x" + detH + "), faces=" + faces.rows());
                detCount = 0; detWindowStart = now;
            }
            if (faces.rows() < 1) return NOT_FOUND;

            // Pick the largest face by box area (cols 2,3 = w,h). Row layout: x,y,w,h, rEye(4,5), lEye(6,7), ...
            FloatIndexer idx = faces.createIndexer();
            try {
                int best = 0; float bestArea = -1f;
                for (int r = 0; r < faces.rows(); r++) {
                    float area = idx.get(r, 2) * idx.get(r, 3);
                    if (area > bestArea) { bestArea = area; best = r; }
                }
                return fromLandmarks(idx.get(best, 4), idx.get(best, 5), idx.get(best, 6), idx.get(best, 7), detW, detH);
            } finally {
                idx.release();
            }
        } catch (Throwable t) {
            System.err.println("FaceTracker.detect failed: " + t.getMessage());
            return NOT_FOUND;
        }
    }

    public void close() {
        try { if (cap != null) cap.release(); } catch (Throwable ignored) {}
        cap = null; detector = null;
    }
}
