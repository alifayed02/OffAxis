package com.offaxis.spike;

import org.bytedeco.opencv.opencv_core.Mat;
import org.bytedeco.opencv.opencv_core.Size;
import org.bytedeco.opencv.opencv_objdetect.FaceDetectorYN;

/** Temporary feasibility spike: proves OpenCV natives + the YuNet model load under Elide.
 *  Does NOT open the camera (that needs macOS permission + a human). Removed in Task 6. */
public final class OpenCvSpike {
    public static void main(String[] args) {
        // 1. OpenCV core native loads (allocating a Mat forces JavaCPP native load).
        Mat probe = new Mat(64, 64, org.bytedeco.opencv.global.opencv_core.CV_8UC3);
        System.out.println("OpenCV Mat allocated: " + probe.rows() + "x" + probe.cols());

        // 2. YuNet model loads (objdetect + dnn natives + the ONNX file).
        FaceDetectorYN det = FaceDetectorYN.create("models/face_detection_yunet.onnx", "", new Size(64, 64));
        System.out.println("YuNet model loaded: " + (det != null && !det.isNull()));

        // 3. Run detection on a blank image (expect 0 faces, no crash — proves the pipeline runs).
        Mat faces = new Mat();
        det.setInputSize(new Size(probe.cols(), probe.rows()));
        det.detect(probe, faces);
        System.out.println("Detection ran; faces rows = " + faces.rows());
        System.out.println("SPIKE_OK");
    }
}
