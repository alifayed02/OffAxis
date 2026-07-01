package com.offaxis.render;

import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL30.*;

/** VAO/VBO(/EBO) wrapper with interleaved vertex attributes. */
public class Mesh {
    private final int vao, vbo, ebo;
    private final int count;
    private final int primitive;
    private final boolean indexed;

    public Mesh(float[] interleaved, int[] indices, int[] attribSizes, int glPrimitive) {
        this.primitive = glPrimitive;
        this.indexed = indices != null && indices.length > 0;

        int stride = 0;
        for (int s : attribSizes) stride += s;

        vao = glGenVertexArrays();
        glBindVertexArray(vao);

        vbo = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, vbo);
        glBufferData(GL_ARRAY_BUFFER, interleaved, GL_STATIC_DRAW);

        int offset = 0;
        for (int i = 0; i < attribSizes.length; i++) {
            glEnableVertexAttribArray(i);
            glVertexAttribPointer(i, attribSizes[i], GL_FLOAT, false, stride * Float.BYTES, (long) offset * Float.BYTES);
            offset += attribSizes[i];
        }

        if (indexed) {
            ebo = glGenBuffers();
            glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, ebo);
            glBufferData(GL_ELEMENT_ARRAY_BUFFER, indices, GL_STATIC_DRAW);
            count = indices.length;
        } else {
            ebo = 0;
            count = interleaved.length / stride;
        }
        glBindVertexArray(0);
    }

    public static Mesh positions(float[] xyz, int glPrimitive) {
        return new Mesh(xyz, null, new int[]{3}, glPrimitive);
    }

    public void draw() {
        glBindVertexArray(vao);
        if (indexed) glDrawElements(primitive, count, GL_UNSIGNED_INT, 0);
        else glDrawArrays(primitive, 0, count);
        glBindVertexArray(0);
    }

    public void destroy() {
        glDeleteVertexArrays(vao);
        glDeleteBuffers(vbo);
        if (indexed) glDeleteBuffers(ebo);
    }
}
