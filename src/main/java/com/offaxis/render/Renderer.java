package com.offaxis.render;

import com.offaxis.asset.Resources;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL30.*;

/** Owns the offscreen scene target and the ACES tone-mapping resolve pass. */
public class Renderer {
    private final Framebuffer scene;
    private final ShaderProgram tonemap;
    private final int emptyVao;

    public Renderer(int fbWidth, int fbHeight) {
        scene = new Framebuffer(fbWidth, fbHeight);
        tonemap = new ShaderProgram(
                Resources.readString("/shaders/tonemap.vert"),
                Resources.readString("/shaders/tonemap.frag"));
        emptyVao = glGenVertexArrays(); // required for attribute-less fullscreen draw
    }

    public void resize(int w, int h) { scene.resize(w, h); }

    public void beginScene() {
        scene.bind();
        glEnable(GL_DEPTH_TEST);
        glClearColor(0f, 0f, 0f, 1f);
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
    }

    public void endSceneToScreen(int screenW, int screenH) {
        glBindFramebuffer(GL_FRAMEBUFFER, 0);
        glViewport(0, 0, screenW, screenH);
        glDisable(GL_DEPTH_TEST);
        glClear(GL_COLOR_BUFFER_BIT);
        tonemap.use();
        scene.bindColorTexture(0);
        tonemap.setInt("uScene", 0);
        glBindVertexArray(emptyVao);
        glDrawArrays(GL_TRIANGLES, 0, 3);
        glBindVertexArray(0);
    }

    public void destroy() { scene.destroy(); tonemap.destroy(); glDeleteVertexArrays(emptyVao); }
}
