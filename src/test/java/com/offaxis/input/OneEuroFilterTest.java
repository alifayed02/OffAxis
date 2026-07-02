package com.offaxis.input;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OneEuroFilterTest {
    private static final long DT = 33_000_000L; // ~30 fps in nanos

    @Test
    void constantSignalConvergesToValue() {
        OneEuroFilter f = new OneEuroFilter(1.0f, 0.02f, 1.0f);
        long t = 0;
        float out = 0f;
        for (int i = 0; i < 50; i++) { out = f.filter(5.0f, t); t += DT; }
        assertEquals(5.0f, out, 1e-3);
    }

    @Test
    void alphaIsBetweenZeroAndOne() {
        float a = OneEuroFilter.alpha(1.0f, 1f / 30f);
        assertTrue(a > 0f && a < 1f, "alpha=" + a);
    }

    @Test
    void smoothsAStepInsteadOfJumping() {
        OneEuroFilter f = new OneEuroFilter(1.0f, 0.0f, 1.0f); // beta=0 -> pure low-pass
        long t = 0;
        f.filter(0f, t); t += DT;          // establish baseline at 0
        float out = f.filter(10f, t);       // one step to 10
        assertTrue(out > 0f && out < 10f, "expected partial move, got " + out);
    }
}
