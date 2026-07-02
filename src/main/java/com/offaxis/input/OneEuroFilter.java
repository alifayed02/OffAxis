package com.offaxis.input;

/**
 * One Euro Filter (Casiez, Roussel &amp; Vogel, 2012) — an adaptive low-pass filter for noisy
 * interactive signals. It smooths heavily when the signal changes slowly (removing jitter at
 * rest) and lightly when it changes quickly (keeping lag low during fast motion), which is
 * exactly the jitter-vs-lag tradeoff webcam head tracking needs. One instance per scalar signal.
 */
public class OneEuroFilter {
    private final float minCutoff; // Hz — lower = more smoothing (less jitter) when nearly still
    private final float beta;      // speed coefficient — higher = less lag during fast motion
    private final float dCutoff;   // Hz — cutoff for the derivative estimate (usually 1.0)

    private boolean initialized = false;
    private float xPrev, dxPrev;
    private long tPrevNanos;

    public OneEuroFilter(float minCutoff, float beta, float dCutoff) {
        this.minCutoff = minCutoff;
        this.beta = beta;
        this.dCutoff = dCutoff;
    }

    /** Smoothing factor for a given cutoff frequency and timestep. */
    static float alpha(float cutoff, float dt) {
        float tau = 1f / (2f * (float) Math.PI * cutoff);
        return 1f / (1f + tau / dt);
    }

    /** Filter one sample taken at time tNanos (e.g. System.nanoTime()). */
    public float filter(float x, long tNanos) {
        if (!initialized) {
            initialized = true;
            xPrev = x;
            dxPrev = 0f;
            tPrevNanos = tNanos;
            return x;
        }
        float dt = (tNanos - tPrevNanos) / 1_000_000_000f;
        if (dt <= 0f) dt = 1f / 30f; // guard against zero/negative timestep
        tPrevNanos = tNanos;

        // Low-pass the derivative, then set an adaptive cutoff from its magnitude.
        float dx = (x - xPrev) / dt;
        float aD = alpha(dCutoff, dt);
        float dxHat = aD * dx + (1f - aD) * dxPrev;
        dxPrev = dxHat;

        float cutoff = minCutoff + beta * Math.abs(dxHat);
        float a = alpha(cutoff, dt);
        float xHat = a * x + (1f - a) * xPrev;
        xPrev = xHat;
        return xHat;
    }
}
