package com.offaxis.render;

import org.joml.Matrix4f;
import org.joml.Vector3fc;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL13.*;
import static org.lwjgl.opengl.GL30.*;

/** Depth-only shadow map for a single spotlight. */
public class ShadowMap {
    private final int size;
    private int fbo, depthTex;

    public ShadowMap(int size) {
        this.size = size;
        fbo = glGenFramebuffers();
        depthTex = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, depthTex);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_DEPTH_COMPONENT24, size, size, 0, GL_DEPTH_COMPONENT, GL_FLOAT, 0);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
        glBindFramebuffer(GL_FRAMEBUFFER, fbo);
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_TEXTURE_2D, depthTex, 0);
        glDrawBuffer(GL_NONE);
        glReadBuffer(GL_NONE);
        if (glCheckFramebufferStatus(GL_FRAMEBUFFER) != GL_FRAMEBUFFER_COMPLETE)
            throw new RuntimeException("Shadow FBO incomplete");
        glBindFramebuffer(GL_FRAMEBUFFER, 0);
    }

    /** proj(fov, aspect=1, near, far) * lookAt(lightPos, target, +Y). Pure — safe to unit test. */
    public static Matrix4f computeLightViewProj(Vector3fc lightPos, Vector3fc target, float fovRad, float near, float far) {
        Matrix4f view = new Matrix4f().lookAt(
                lightPos.x(), lightPos.y(), lightPos.z(),
                target.x(), target.y(), target.z(), 0f, 1f, 0f);
        Matrix4f proj = new Matrix4f().perspective(fovRad, 1f, near, far);
        return proj.mul(view);
    }

    public void bindForWrite() {
        glBindFramebuffer(GL_FRAMEBUFFER, fbo);
        glViewport(0, 0, size, size);
        glEnable(GL_DEPTH_TEST);   // depth writes are bypassed when the test is disabled
        glDepthMask(true);
        glDepthFunc(GL_LESS);
        glClear(GL_DEPTH_BUFFER_BIT);
    }

    public void bindDepthTexture(int unit) {
        glActiveTexture(GL_TEXTURE0 + unit);
        glBindTexture(GL_TEXTURE_2D, depthTex);
    }

    public int size() {
        return size;
    }

    public void destroy() {
        glDeleteFramebuffers(fbo);
        glDeleteTextures(depthTex);
    }
}
