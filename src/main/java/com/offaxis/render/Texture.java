package com.offaxis.render;

import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL13.*;
import static org.lwjgl.opengl.GL30.glGenerateMipmap;

/** An OpenGL 2D texture decoded from encoded JPEG/PNG bytes. */
public class Texture {
    private final int id;

    private Texture(int id) { this.id = id; }

    public static Texture fromEncodedBytes(byte[] encoded) {
        ByteBuffer raw = ByteBuffer.allocateDirect(encoded.length).put(encoded).flip();
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer w = stack.mallocInt(1), h = stack.mallocInt(1), c = stack.mallocInt(1);
            // glTF UVs use a top-left origin (V increases downward), which matches STB's default
            // top-to-bottom load (data row 0 = image top = v=0). Flipping would map textures
            // upside-down — and vertically misalign the metallic-roughness map (wood -> black metal).
            STBImage.stbi_set_flip_vertically_on_load(false);
            ByteBuffer pixels = STBImage.stbi_load_from_memory(raw, w, h, c, 4);
            if (pixels == null) throw new RuntimeException("stb failed to decode texture: " + STBImage.stbi_failure_reason());
            int id = glGenTextures();
            glBindTexture(GL_TEXTURE_2D, id);
            glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, w.get(0), h.get(0), 0, GL_RGBA, GL_UNSIGNED_BYTE, pixels);
            glGenerateMipmap(GL_TEXTURE_2D);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
            STBImage.stbi_image_free(pixels);
            return new Texture(id);
        }
    }

    public static Texture white1x1() {
        int id = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, id);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer px = stack.malloc(4);
            px.put((byte) 0xFF).put((byte) 0xFF).put((byte) 0xFF).put((byte) 0xFF).flip();
            glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, 1, 1, 0, GL_RGBA, GL_UNSIGNED_BYTE, px);
        }
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        return new Texture(id);
    }

    public static Texture solid1x1(int r, int g, int b, int a) {
        int id = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, id);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer px = stack.malloc(4);
            px.put((byte) r).put((byte) g).put((byte) b).put((byte) a).flip();
            glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, 1, 1, 0, GL_RGBA, GL_UNSIGNED_BYTE, px);
        }
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        return new Texture(id);
    }

    public void bind(int unit) {
        glActiveTexture(GL_TEXTURE0 + unit);
        glBindTexture(GL_TEXTURE_2D, id);
    }
    public void destroy() { glDeleteTextures(id); }
}
