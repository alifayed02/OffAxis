package com.offaxis.asset;

import com.offaxis.render.Texture;
import com.offaxis.scene.Material;
import de.javagl.jgltf.model.ImageModel;
import de.javagl.jgltf.model.MeshPrimitiveModel;
import de.javagl.jgltf.model.TextureModel;
import de.javagl.jgltf.model.v2.MaterialModelV2;

import java.nio.ByteBuffer;

/** Builds a PBR Material from a glTF v2 primitive. Requires a GL context (creates Textures). */
public final class MaterialFactory {
    private MaterialFactory() {}

    public static Material build(MeshPrimitiveModel prim) {
        Material mat = new Material();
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
}
