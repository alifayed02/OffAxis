package com.offaxis.input;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FaceTrackerMathTest {
    @Test
    void centeredEyesGiveCenter() {
        // eyes at (40,50) and (60,50) in a 100x100 frame -> midpoint (50,50).
        FaceTracker.Face f = FaceTracker.fromLandmarks(40, 50, 60, 50, 100, 100);
        assertTrue(f.found());
        assertEquals(0.5f, f.cx(), 1e-5); // mirrored: 1 - 0.5 = 0.5
        assertEquals(0.5f, f.cy(), 1e-5);
        assertEquals(0.2f, f.dPx(), 1e-5); // |60-40|/100
    }

    @Test
    void horizontalMirrorApplied() {
        // eyes shifted to image-left (midX=30) -> mirrored cx = 1 - 0.3 = 0.7
        FaceTracker.Face f = FaceTracker.fromLandmarks(20, 50, 40, 50, 100, 100);
        assertEquals(0.7f, f.cx(), 1e-5);
    }

    @Test
    void dpxNormalizedByWidth() {
        FaceTracker.Face f = FaceTracker.fromLandmarks(0, 0, 30, 40, 100, 100);
        assertEquals(0.5f, f.dPx(), 1e-5); // sqrt(30^2+40^2)=50 -> /100
    }
}
