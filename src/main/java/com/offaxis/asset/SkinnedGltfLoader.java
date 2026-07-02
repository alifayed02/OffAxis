package com.offaxis.asset;

import com.offaxis.render.Mesh;
import com.offaxis.scene.AnimationChannel;
import com.offaxis.scene.Material;
import com.offaxis.scene.SkinnedModel;
import com.offaxis.scene.Skeleton;
import de.javagl.jgltf.model.AccessorModel;
import de.javagl.jgltf.model.AnimationModel;
import de.javagl.jgltf.model.GltfModel;
import de.javagl.jgltf.model.MeshModel;
import de.javagl.jgltf.model.MeshPrimitiveModel;
import de.javagl.jgltf.model.NodeModel;
import de.javagl.jgltf.model.SkinModel;
import de.javagl.jgltf.model.io.GltfModelReader;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.nio.FloatBuffer;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.lwjgl.opengl.GL11.GL_TRIANGLES;

/** Loads the single skinned mesh + 6-joint skeleton + rotation animation from a glTF.
 *  loadData() is GL-free (geometry + skeleton); upload() creates GL resources. */
public final class SkinnedGltfLoader {
    private SkinnedGltfLoader() {}

    public record PrimGeo(float[] interleaved, int[] indices, MeshPrimitiveModel prim) {}

    public static final class SkinnedMeshData {
        public final List<PrimGeo> prims;
        public final Skeleton skeleton;
        public final Matrix4f normalize;
        SkinnedMeshData(List<PrimGeo> prims, Skeleton skeleton, Matrix4f normalize) {
            this.prims = prims; this.skeleton = skeleton; this.normalize = normalize;
        }
    }

    public static SkinnedMeshData loadData(Path gltfFile) {
        try {
            GltfModel gltf = new GltfModelReader().read(gltfFile.toUri());

            // Find the node carrying the skin (the skinned mesh).
            NodeModel skinnedNode = null;
            for (NodeModel n : gltf.getNodeModels())
                if (n.getSkinModel() != null && !n.getMeshModels().isEmpty()) { skinnedNode = n; break; }
            if (skinnedNode == null) throw new IllegalStateException("no skinned mesh node found");

            SkinModel skin = skinnedNode.getSkinModel();
            List<NodeModel> joints = skin.getJoints();
            int jc = joints.size();

            // Inverse-bind matrices (column-major, 16 floats each).
            FloatBuffer ibmBuf = GltfAccessors.floats(skin.getInverseBindMatrices());
            float[] ibm = new float[jc * 16];
            ibmBuf.get(ibm);
            Matrix4f[] inverseBind = new Matrix4f[jc];
            for (int j = 0; j < jc; j++)
                inverseBind[j] = new Matrix4f().set(Arrays.copyOfRange(ibm, j * 16, j * 16 + 16));

            // Bind-pose local TRS + parent indices + external parent globals.
            int[] parent = new int[jc];
            Matrix4f[] externalParent = new Matrix4f[jc];
            Vector3f[] bindT = new Vector3f[jc], bindS = new Vector3f[jc];
            Quaternionf[] bindR = new Quaternionf[jc];
            for (int j = 0; j < jc; j++) {
                NodeModel jn = joints.get(j);
                bindT[j] = vec3(jn.getTranslation(), 0f);
                bindR[j] = quat(jn.getRotation());
                bindS[j] = vec3(jn.getScale(), 1f);
                int pIdx = joints.indexOf(jn.getParent());
                parent[j] = pIdx;
                externalParent[j] = new Matrix4f();
                if (pIdx < 0 && jn.getParent() != null)
                    externalParent[j].set(jn.getParent().computeGlobalTransform(new float[16]));
            }

            // Rotation animation channels -> per-joint AnimationChannel.
            AnimationChannel[] channels = new AnimationChannel[jc];
            float duration = 0f;
            for (AnimationModel anim : gltf.getAnimationModels()) {
                for (AnimationModel.Channel ch : anim.getChannels()) {
                    if (!"rotation".equals(ch.getPath())) continue;
                    int j = joints.indexOf(ch.getNodeModel());
                    if (j < 0) continue;
                    AnimationModel.Sampler smp = ch.getSampler();
                    float[] times = toArray(GltfAccessors.floats(smp.getInput()));
                    float[] quats = toArray(GltfAccessors.floats(smp.getOutput())); // vec4 x,y,z,w
                    Quaternionf[] rots = new Quaternionf[times.length];
                    for (int k = 0; k < times.length; k++)
                        rots[k] = new Quaternionf(quats[k * 4], quats[k * 4 + 1], quats[k * 4 + 2], quats[k * 4 + 3]);
                    channels[j] = new AnimationChannel(times, rots);
                    duration = Math.max(duration, channels[j].duration());
                }
            }

            Skeleton skeleton = new Skeleton(jc, parent, externalParent, bindT, bindR, bindS, inverseBind, channels, duration);

            // Geometry: interleave pos/normal/uv/tangent/joints/weights.
            List<PrimGeo> prims = new ArrayList<>();
            for (MeshModel mm : skinnedNode.getMeshModels())
                for (MeshPrimitiveModel prim : mm.getMeshPrimitiveModels())
                    prims.add(buildGeo(prim));

            // Fit/center bounds are measured on the *bind-pose skinned* positions (Σ wᵢ·palette·v),
            // because those — not the raw mesh-local POSITION — are what actually renders (scene space).
            Matrix4f normalize = computeNormalize(prims, skeleton);

            return new SkinnedMeshData(prims, skeleton, normalize);
        } catch (Exception e) {
            System.err.println("Skinned model load failed: " + gltfFile + " — " + e.getMessage());
            return null;
        }
    }

    /** Bind-pose skinned bounds -> fit-to-22-units scale about the center. */
    private static Matrix4f computeNormalize(List<PrimGeo> prims, Skeleton skeleton) {
        Matrix4f[] palette = new Matrix4f[skeleton.jointCount()];
        for (int i = 0; i < palette.length; i++) palette[i] = new Matrix4f();
        skeleton.computePalette(0f, palette);

        float[] min = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE};
        float[] max = {-Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
        Vector3f acc = new Vector3f(), tmp = new Vector3f();
        for (PrimGeo g : prims) {
            float[] v = g.interleaved();
            for (int o = 0; o + 19 < v.length; o += 20) {
                acc.set(0f, 0f, 0f);
                for (int k = 0; k < 4; k++) {
                    float w = v[o + 16 + k];
                    if (w == 0f) continue;
                    int j = (int) v[o + 12 + k];
                    tmp.set(v[o], v[o + 1], v[o + 2]);
                    palette[j].transformPosition(tmp);
                    acc.add(tmp.mul(w));
                }
                min[0]=Math.min(min[0],acc.x); max[0]=Math.max(max[0],acc.x);
                min[1]=Math.min(min[1],acc.y); max[1]=Math.max(max[1],acc.y);
                min[2]=Math.min(min[2],acc.z); max[2]=Math.max(max[2],acc.z);
            }
        }
        float sx = max[0]-min[0], sy = max[1]-min[1], sz = max[2]-min[2];
        float maxDim = Math.max(sx, Math.max(sy, sz));
        float fit = maxDim > 0 ? 22.0f / maxDim : 1.0f;
        float cx = (min[0]+max[0])/2f, cy = (min[1]+max[1])/2f, cz = (min[2]+max[2])/2f;
        return new Matrix4f().scaling(fit).translate(-cx, -cy, -cz);
    }

    private static PrimGeo buildGeo(MeshPrimitiveModel prim) {
        FloatBuffer pos = GltfAccessors.floats(prim.getAttributes().get("POSITION"));
        AccessorModel nAcc = prim.getAttributes().get("NORMAL");
        AccessorModel uvAcc = prim.getAttributes().get("TEXCOORD_0");
        AccessorModel tAcc = prim.getAttributes().get("TANGENT");
        AccessorModel jAcc = prim.getAttributes().get("JOINTS_0");
        AccessorModel wAcc = prim.getAttributes().get("WEIGHTS_0");
        if (jAcc == null || wAcc == null) throw new IllegalStateException("skinned primitive missing JOINTS_0/WEIGHTS_0");
        FloatBuffer nor = nAcc != null ? GltfAccessors.floats(nAcc) : null;
        FloatBuffer uv = uvAcc != null ? GltfAccessors.floats(uvAcc) : null;
        FloatBuffer tan = tAcc != null ? GltfAccessors.floats(tAcc) : null;
        float[] jnt = GltfAccessors.readVec4(jAcc);
        float[] wgt = GltfAccessors.readVec4(wAcc);

        int vtx = pos.limit() / 3;
        float[] out = new float[vtx * 20];
        for (int i = 0; i < vtx; i++) {
            int o = i * 20;
            out[o] = pos.get(i*3); out[o+1] = pos.get(i*3+1); out[o+2] = pos.get(i*3+2);
            if (nor != null) { out[o+3]=nor.get(i*3); out[o+4]=nor.get(i*3+1); out[o+5]=nor.get(i*3+2); }
            else { out[o+3]=0f; out[o+4]=1f; out[o+5]=0f; }
            out[o+6] = uv != null ? uv.get(i*2) : 0f;
            out[o+7] = uv != null ? uv.get(i*2+1) : 0f;
            if (tan != null) { out[o+8]=tan.get(i*4); out[o+9]=tan.get(i*4+1); out[o+10]=tan.get(i*4+2); out[o+11]=tan.get(i*4+3); }
            else { out[o+8]=0f; out[o+9]=0f; out[o+10]=0f; out[o+11]=1f; }
            out[o+12]=jnt[i*4];   out[o+13]=jnt[i*4+1]; out[o+14]=jnt[i*4+2]; out[o+15]=jnt[i*4+3];
            out[o+16]=wgt[i*4];   out[o+17]=wgt[i*4+1]; out[o+18]=wgt[i*4+2]; out[o+19]=wgt[i*4+3];
        }
        int[] indices = GltfAccessors.readIndices(prim.getIndices(), vtx);
        return new PrimGeo(out, indices, prim);
    }

    public static SkinnedModel upload(SkinnedMeshData data) {
        if (data == null) return null;
        List<SkinnedModel.Primitive> prims = new ArrayList<>();
        for (PrimGeo g : data.prims) {
            Mesh mesh = new Mesh(g.interleaved(), g.indices(), new int[]{3, 3, 2, 4, 4, 4}, GL_TRIANGLES);
            Material mat = MaterialFactory.build(g.prim());
            prims.add(new SkinnedModel.Primitive(mesh, mat));
        }
        return new SkinnedModel(prims, data.skeleton, data.normalize);
    }

    private static Vector3f vec3(float[] a, float def) {
        return a == null ? new Vector3f(def, def, def) : new Vector3f(a[0], a[1], a[2]);
    }
    private static Quaternionf quat(float[] a) {
        return a == null ? new Quaternionf() : new Quaternionf(a[0], a[1], a[2], a[3]);
    }
    private static float[] toArray(FloatBuffer b) {
        float[] out = new float[b.limit()]; b.get(out); return out;
    }
}
