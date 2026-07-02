package com.offaxis.scene;

import com.offaxis.render.Camera;
import com.offaxis.render.Mesh;
import com.offaxis.render.ShaderProgram;
import com.offaxis.render.ShadowMap;
import org.joml.Matrix4f;

import java.util.List;

/** A shared skinned glTF instance drawn many times: PBR primitives + skeleton + a fit/center
 *  normalize transform. Per-draw state (instance transform, joint palette) is passed in. */
public class SkinnedModel {
    public record Primitive(Mesh mesh, Material material) {}

    private final List<Primitive> primitives;
    private final Skeleton skeleton;
    private final Matrix4f normalize;
    private final Matrix4f scratch = new Matrix4f();

    public SkinnedModel(List<Primitive> primitives, Skeleton skeleton, Matrix4f normalize) {
        this.primitives = primitives;
        this.skeleton = skeleton;
        this.normalize = normalize;
    }

    public int jointCount() { return skeleton.jointCount(); }
    public Skeleton skeleton() { return skeleton; }

    public void renderInstance(ShaderProgram shader, Camera cam, Lighting lights, ShadowMap shadowMap,
                               Matrix4f instanceModel, Matrix4f[] palette, float metalness) {
        shader.use();
        instanceModel.mul(normalize, scratch); // model = instance * normalize
        shader.setMat4("uViewProjection", cam.viewProjection());
        shader.setMat4("uModel", scratch);
        shader.setVec3("uCameraPos", cam.position().x(), cam.position().y(), cam.position().z());
        shader.setFloat("uMetalnessScale", metalness);
        shader.setMat4Array("uJoints", palette);
        shader.setMat4("uLightViewProj", lights.lightViewProj());
        shadowMap.bindDepthTexture(4);
        shader.setInt("uShadowMap", 4);
        shader.setInt("uShadowEnabled", 1);
        lights.apply(shader);
        for (Primitive p : primitives) { p.material().apply(shader); p.mesh().draw(); }
    }

    public void renderDepthInstance(ShaderProgram depthShader, Matrix4f lightViewProj,
                                    Matrix4f instanceModel, Matrix4f[] palette) {
        depthShader.use();
        instanceModel.mul(normalize, scratch);
        depthShader.setMat4("uLightViewProj", lightViewProj);
        depthShader.setMat4("uModel", scratch);
        depthShader.setMat4Array("uJoints", palette);
        for (Primitive p : primitives) p.mesh().draw();
    }

    public void destroy() {
        for (Primitive p : primitives) { p.mesh().destroy(); p.material().destroy(); }
    }
}
