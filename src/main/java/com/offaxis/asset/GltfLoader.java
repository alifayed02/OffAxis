package com.offaxis.asset;

import com.offaxis.render.Mesh;
import com.offaxis.render.Texture;
import com.offaxis.scene.Model;
import de.javagl.jgltf.model.AccessorModel;
import de.javagl.jgltf.model.GltfModel;
import de.javagl.jgltf.model.ImageModel;
import de.javagl.jgltf.model.MeshModel;
import de.javagl.jgltf.model.MeshPrimitiveModel;
import de.javagl.jgltf.model.NodeModel;
import de.javagl.jgltf.model.TextureModel;
import de.javagl.jgltf.model.io.GltfModelReader;
import de.javagl.jgltf.model.v2.MaterialModelV2;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.lwjgl.opengl.GL11.GL_TRIANGLES;

/** Loads a static glTF into a Model: POSITION/NORMAL/TEXCOORD_0/TANGENT + full PBR material per primitive. */
public final class GltfLoader {
    private GltfLoader() {}

    public static Model load(Path gltfFile) {
        try {
            GltfModel gltf = new GltfModelReader().read(gltfFile.toUri());

            // Pair every mesh primitive with its node's global (world) transform, so the
            // glTF node hierarchy (rotations/translations) is baked into the geometry —
            // matching the original demo, which rendered the fully-transformed gltf.scene.
            List<PrimInstance> prims = new ArrayList<>();
            for (NodeModel node : gltf.getNodeModels()) {
                if (node.getMeshModels().isEmpty()) continue;
                float[] gm = new float[16];
                node.computeGlobalTransform(gm);          // column-major 4x4 (verified in Step 1)
                Matrix4f world = new Matrix4f().set(gm);
                Matrix3f normalMat = new Matrix3f();
                world.normal(normalMat);                  // inverse-transpose upper 3x3
                for (MeshModel mm : node.getMeshModels())
                    for (MeshPrimitiveModel prim : mm.getMeshPrimitiveModels())
                        prims.add(new PrimInstance(prim, world, normalMat));
            }

            float[] min = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE};
            float[] max = {-Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
            for (PrimInstance pi : prims) accumulateBounds(pi, min, max);

            float sx = max[0]-min[0], sy = max[1]-min[1], sz = max[2]-min[2];
            float maxDim = Math.max(sx, Math.max(sy, sz));
            float fit = maxDim > 0 ? 22.0f / maxDim : 1.0f;
            float cx = (min[0]+max[0])/2f, cy = (min[1]+max[1])/2f, cz = (min[2]+max[2])/2f;

            Model model = new Model();
            for (PrimInstance pi : prims)
                model.addPrimitive(buildMesh(pi, fit, cx, cy, cz), buildMaterial(pi.prim()));
            return model;
        } catch (Exception e) {
            System.err.println("Model load failed: " + gltfFile + " — " + e.getMessage());
            return null;
        }
    }

    private record PrimInstance(MeshPrimitiveModel prim, Matrix4f world, Matrix3f normalMat) {}

    private static void accumulateBounds(PrimInstance pi, float[] min, float[] max) {
        FloatBuffer pos = floats(pi.prim().getAttributes().get("POSITION"));
        Vector3f v = new Vector3f();
        for (int i = 0; i + 2 < pos.limit(); i += 3) {
            v.set(pos.get(i), pos.get(i+1), pos.get(i+2));
            pi.world().transformPosition(v);
            min[0] = Math.min(min[0], v.x); max[0] = Math.max(max[0], v.x);
            min[1] = Math.min(min[1], v.y); max[1] = Math.max(max[1], v.y);
            min[2] = Math.min(min[2], v.z); max[2] = Math.max(max[2], v.z);
        }
    }

    private static Mesh buildMesh(PrimInstance pi, float fit, float cx, float cy, float cz) {
        MeshPrimitiveModel prim = pi.prim();
        FloatBuffer pos = floats(prim.getAttributes().get("POSITION"));
        AccessorModel nAcc = prim.getAttributes().get("NORMAL");
        AccessorModel uvAcc = prim.getAttributes().get("TEXCOORD_0");
        AccessorModel tAcc = prim.getAttributes().get("TANGENT");
        FloatBuffer nor = nAcc != null ? floats(nAcc) : null;
        FloatBuffer uv = uvAcc != null ? floats(uvAcc) : null;
        FloatBuffer tan = tAcc != null ? floats(tAcc) : null;

        int vtx = pos.limit() / 3;
        float[] out = new float[vtx * 12]; // pos3 + normal3 + uv2 + tangent4
        Vector3f p = new Vector3f(), n = new Vector3f(), t = new Vector3f();
        for (int i = 0; i < vtx; i++) {
            int o = i * 12;
            p.set(pos.get(i * 3), pos.get(i * 3 + 1), pos.get(i * 3 + 2));
            pi.world().transformPosition(p);
            out[o] = (p.x - cx) * fit; out[o + 1] = (p.y - cy) * fit; out[o + 2] = (p.z - cz) * fit;
            if (nor != null) {
                n.set(nor.get(i * 3), nor.get(i * 3 + 1), nor.get(i * 3 + 2));
                pi.normalMat().transform(n);
                if (n.lengthSquared() > 1e-12f) n.normalize();
                out[o + 3] = n.x; out[o + 4] = n.y; out[o + 5] = n.z;
            } else { out[o + 3] = 0f; out[o + 4] = 1f; out[o + 5] = 0f; }
            out[o + 6] = uv != null ? uv.get(i * 2) : 0f;
            out[o + 7] = uv != null ? uv.get(i * 2 + 1) : 0f;
            if (tan != null) {
                t.set(tan.get(i * 4), tan.get(i * 4 + 1), tan.get(i * 4 + 2));
                pi.normalMat().transform(t);
                if (t.lengthSquared() > 1e-12f) t.normalize();
                out[o + 8] = t.x; out[o + 9] = t.y; out[o + 10] = t.z;
                out[o + 11] = tan.get(i * 4 + 3); // handedness (w), unchanged
            } else { out[o + 8] = 0f; out[o + 9] = 0f; out[o + 10] = 0f; out[o + 11] = 1f; }
        }
        int[] indices = readIndices(prim.getIndices(), vtx);
        return new Mesh(out, indices, new int[]{3, 3, 2, 4}, GL_TRIANGLES);
    }

    private static com.offaxis.scene.Material buildMaterial(MeshPrimitiveModel prim) {
        com.offaxis.scene.Material mat = new com.offaxis.scene.Material();
        try {
            if (prim.getMaterialModel() instanceof MaterialModelV2 v2) {
                float[] bcf = v2.getBaseColorFactor();
                if (bcf != null && bcf.length == 4) mat.baseColorFactor = bcf.clone();
                mat.metallicFactor = v2.getMetallicFactor();
                mat.roughnessFactor = v2.getRoughnessFactor();
                mat.baseColor = tex(v2.getBaseColorTexture());
                mat.metallicRoughness = tex(v2.getMetallicRoughnessTexture());
                Texture nrm = tex(v2.getNormalTexture());
                if (nrm != null) { mat.normal = nrm; mat.hasNormalMap = true; mat.normalScale = safeScale(v2.getNormalScale()); }
                mat.occlusion = tex(v2.getOcclusionTexture());
                mat.occlusionStrength = safeScale(v2.getOcclusionStrength());
            }
        } catch (Exception e) {
            System.err.println("Material extraction failed, using defaults: " + e.getMessage());
        }
        return mat;
    }

    private static float safeScale(float v) { return (v <= 0f) ? 1f : v; }

    private static Texture tex(TextureModel tm) {
        if (tm == null) return null;
        try {
            ImageModel im = tm.getImageModel();
            ByteBuffer data = im.getImageData();
            byte[] bytes = new byte[data.remaining()];
            data.duplicate().get(bytes);
            return Texture.fromEncodedBytes(bytes);
        } catch (Exception e) { return null; }
    }

    private static FloatBuffer floats(AccessorModel acc) {
        return acc.getAccessorData().createByteBuffer().order(java.nio.ByteOrder.LITTLE_ENDIAN).asFloatBuffer();
    }

    private static int[] readIndices(AccessorModel acc, int vtxCount) {
        if (acc == null) { int[] seq = new int[vtxCount]; for (int i = 0; i < vtxCount; i++) seq[i] = i; return seq; }
        ByteBuffer bb = acc.getAccessorData().createByteBuffer().order(java.nio.ByteOrder.LITTLE_ENDIAN);
        int comp = acc.getComponentType();
        int n = acc.getCount();
        int[] out = new int[n];
        if (comp == 5125) { IntBuffer ib = bb.asIntBuffer(); for (int i = 0; i < n; i++) out[i] = ib.get(i); }
        else if (comp == 5123) { var sb = bb.asShortBuffer(); for (int i = 0; i < n; i++) out[i] = sb.get(i) & 0xFFFF; }
        else { for (int i = 0; i < n; i++) out[i] = bb.get(i) & 0xFF; }
        return out;
    }
}
