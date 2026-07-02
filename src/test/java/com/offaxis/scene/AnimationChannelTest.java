package com.offaxis.scene;

import org.joml.Quaternionf;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AnimationChannelTest {
    private static AnimationChannel twoKey() {
        // t=0 -> identity, t=2 -> 90° about Z
        Quaternionf a = new Quaternionf(0, 0, 0, 1);
        Quaternionf b = new Quaternionf().rotateZ((float) Math.PI / 2f);
        return new AnimationChannel(new float[]{0f, 2f}, new Quaternionf[]{a, b});
    }

    @Test
    void durationIsLastKey() {
        assertEquals(2f, twoKey().duration(), 1e-6);
    }

    @Test
    void endpointsReturnExactKeys() {
        Quaternionf out = new Quaternionf();
        twoKey().sample(0f, out);
        assertEquals(1f, out.w, 1e-5);
        twoKey().sample(2f, out);
        assertEquals(new Quaternionf().rotateZ((float) Math.PI / 2f).w, out.w, 1e-5);
    }

    @Test
    void clampsBeyondRange() {
        Quaternionf out = new Quaternionf();
        twoKey().sample(-5f, out);
        assertEquals(1f, out.w, 1e-5);   // clamped to first key
        twoKey().sample(99f, out);
        assertEquals(new Quaternionf().rotateZ((float) Math.PI / 2f).w, out.w, 1e-5);
    }

    @Test
    void midpointSlerpsBetweenNeighbors() {
        Quaternionf out = new Quaternionf();
        twoKey().sample(1f, out); // halfway -> 45° about Z
        Quaternionf expected = new Quaternionf().rotateZ((float) Math.PI / 4f);
        assertEquals(expected.z, out.z, 1e-4);
        assertEquals(expected.w, out.w, 1e-4);
    }

    @Test
    void findsCorrectBracketWithManyKeys() {
        float[] t = new float[11];
        Quaternionf[] r = new Quaternionf[11];
        for (int i = 0; i < 11; i++) { t[i] = i; r[i] = new Quaternionf().rotateZ(i * 0.1f); }
        AnimationChannel ch = new AnimationChannel(t, r);
        Quaternionf out = new Quaternionf();
        ch.sample(5f, out); // exact key 5
        assertEquals(new Quaternionf().rotateZ(0.5f).z, out.z, 1e-4);
    }
}
