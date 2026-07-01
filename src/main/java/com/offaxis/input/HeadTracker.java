package com.offaxis.input;

import org.joml.Vector3f;

/** Source of a target head position in cm-space. Swappable (mouse now, webcam later). */
public interface HeadTracker {
    Vector3f getTargetHead();
}
