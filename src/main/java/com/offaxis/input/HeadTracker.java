package com.offaxis.input;

import org.joml.Vector3f;

/** Source of a target head position (cm-space). Swappable (mouse / webcam). */
public interface HeadTracker {
    /** Acquire resources (camera/model). Returns false if unavailable. */
    boolean start();
    Vector3f getTargetHead();
    String name();
    void close();
}
