package com.offaxis.scene;

import com.offaxis.render.Camera;
import com.offaxis.render.Mesh;
import com.offaxis.render.ShaderProgram;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/** A loaded static glTF instance: PBR primitives (mesh + material) + a transform. */
public class Model {
    public record Primitive(Mesh mesh, Material material) {}

    private final List<Primitive> primitives = new ArrayList<>();
    private final Matrix4f transform = new Matrix4f();

    public void addPrimitive(Mesh mesh, Material material) { primitives.add(new Primitive(mesh, material)); }

    public void applyTransform(float scale, float rotX, float rotY, float rotZ, float posZ, float posYWorld) {
        transform.identity()
                 .translate(0f, posYWorld, posZ)
                 .rotateY(rotY)
                 .rotateX(rotX)
                 .rotateZ(rotZ)
                 .scale(scale);
    }

    public Matrix4f transform() { return transform; }

    private void renderCommon(ShaderProgram shader, Camera cam, Lighting lights, float metalnessScale) {
        shader.setMat4("uViewProjection", cam.viewProjection());
        shader.setMat4("uModel", transform);
        Matrix3f nm = new Matrix3f();
        transform.normal(nm);
        setMat3(shader, "uNormalMatrix", nm);
        shader.setVec3("uCameraPos", cam.position().x(), cam.position().y(), cam.position().z());
        shader.setFloat("uMetalnessScale", metalnessScale);
        lights.apply(shader);
    }

    public void render(ShaderProgram shader, Camera cam, Lighting lights) {
        shader.use();
        renderCommon(shader, cam, lights, 1.0f);
        shader.setInt("uShadowEnabled", 0);
        for (Primitive p : primitives) {
            p.material().apply(shader);
            p.mesh().draw();
        }
    }

    public void render(ShaderProgram shader, Camera cam, Lighting lights, com.offaxis.render.ShadowMap shadowMap, float metalnessScale) {
        shader.use();
        shader.setMat4("uLightViewProj", lights.lightViewProj());
        shadowMap.bindDepthTexture(4);
        shader.setInt("uShadowMap", 4);
        renderCommon(shader, cam, lights, metalnessScale);
        shader.setInt("uShadowEnabled", 1);
        for (Primitive p : primitives) {
            p.material().apply(shader);
            p.mesh().draw();
        }
    }

    public void renderDepth(ShaderProgram depthShader, Matrix4f lightViewProj) {
        depthShader.use();
        depthShader.setMat4("uLightViewProj", lightViewProj);
        depthShader.setMat4("uModel", transform);
        for (Primitive p : primitives) p.mesh().draw();
    }

    static void setMat3(ShaderProgram shader, String name, Matrix3f m) {
        try (var stack = org.lwjgl.system.MemoryStack.stackPush()) {
            var fb = stack.mallocFloat(9);
            m.get(fb);
            org.lwjgl.opengl.GL20.glUniformMatrix3fv(
                org.lwjgl.opengl.GL20.glGetUniformLocation(shader.id(), name), false, fb);
        }
    }

    public void destroy() {
        for (Primitive p : primitives) { p.mesh().destroy(); p.material().destroy(); }
    }
}
