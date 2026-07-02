package com.offaxis.render;

import org.joml.Matrix4f;
import org.lwjgl.system.MemoryStack;

import java.nio.FloatBuffer;

import static org.lwjgl.opengl.GL20.*;

/** Compiles and links a GLSL program; provides uniform setters. */
public class ShaderProgram {
    private final int program;

    public ShaderProgram(String vertSrc, String fragSrc) {
        int vs = compile(GL_VERTEX_SHADER, vertSrc);
        int fs = compile(GL_FRAGMENT_SHADER, fragSrc);
        program = glCreateProgram();
        glAttachShader(program, vs);
        glAttachShader(program, fs);
        glLinkProgram(program);
        if (glGetProgrami(program, GL_LINK_STATUS) == GL_FALSE)
            throw new RuntimeException("Shader link failed:\n" + glGetProgramInfoLog(program));
        glDeleteShader(vs);
        glDeleteShader(fs);
    }

    private static int compile(int type, String src) {
        int s = glCreateShader(type);
        glShaderSource(s, src);
        glCompileShader(s);
        if (glGetShaderi(s, GL_COMPILE_STATUS) == GL_FALSE)
            throw new RuntimeException("Shader compile failed:\n" + glGetShaderInfoLog(s) + "\n--- source ---\n" + src);
        return s;
    }

    public void use() { glUseProgram(program); }
    public int id() { return program; }
    private int loc(String n) { return glGetUniformLocation(program, n); }

    public void setInt(String n, int v) { glUniform1i(loc(n), v); }
    public void setFloat(String n, float v) { glUniform1f(loc(n), v); }
    public void setVec3(String n, float x, float y, float z) { glUniform3f(loc(n), x, y, z); }
    public void setVec4(String n, float x, float y, float z, float w) { glUniform4f(loc(n), x, y, z, w); }

    public void setMat4(String n, Matrix4f m) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            FloatBuffer fb = stack.mallocFloat(16);
            m.get(fb);
            glUniformMatrix4fv(loc(n), false, fb);
        }
    }

    public void setMat4Array(String n, Matrix4f[] mats) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            FloatBuffer fb = stack.mallocFloat(16 * mats.length);
            for (int i = 0; i < mats.length; i++) mats[i].get(16 * i, fb);
            glUniformMatrix4fv(loc(n), false, fb);
        }
    }

    public void destroy() { glDeleteProgram(program); }
}
