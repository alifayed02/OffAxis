package com.offaxis.scene;

import org.joml.Quaternionf;

/** One rotation animation track: ascending keyframe times (seconds) + unit quaternions,
 *  LINEAR interpolation. sample() clamps out-of-range times; clip looping is the caller's job. */
public class AnimationChannel {
    private final float[] times;
    private final Quaternionf[] rots;

    public AnimationChannel(float[] times, Quaternionf[] rots) {
        if (times.length == 0 || times.length != rots.length)
            throw new IllegalArgumentException("times/rots must be equal, non-zero length");
        this.times = times;
        this.rots = rots;
    }

    public float duration() { return times[times.length - 1]; }

    public void sample(float t, Quaternionf out) {
        int n = times.length;
        if (t <= times[0]) { out.set(rots[0]); return; }
        if (t >= times[n - 1]) { out.set(rots[n - 1]); return; }
        int lo = 0, hi = n - 1;                 // find last key <= t
        while (lo + 1 < hi) {
            int mid = (lo + hi) >>> 1;
            if (times[mid] <= t) lo = mid; else hi = mid;
        }
        float span = times[hi] - times[lo];
        float a = span > 1e-9f ? (t - times[lo]) / span : 0f;
        out.set(rots[lo]).slerp(rots[hi], a);
    }
}
