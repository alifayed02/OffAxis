package com.offaxis.scene;

import com.offaxis.render.ShaderProgram;
import com.offaxis.render.Texture;

/** A glTF metallic-roughness material: textures + scalar factors, bound for the PBR shader.
 *  Texture fields default to shared neutral 1x1 textures (filled by ensureDefaults, which needs a GL context). */
public class Material {
    public Texture baseColor, metallicRoughness, normal, occlusion; // owned textures may be set by the loader
    public float[] baseColorFactor = {1f, 1f, 1f, 1f};
    public float metallicFactor = 1f, roughnessFactor = 1f, normalScale = 1f, occlusionStrength = 1f;
    public boolean hasNormalMap = false;

    // Shared neutral defaults (one set for the whole app; never destroyed by a Material).
    private static Texture defBaseColor, defMR, defNormal, defWhite;

    /** Fill any null texture slot with a shared neutral default. Requires a GL context. */
    public void ensureDefaults() {
        if (defBaseColor == null) {
            defBaseColor = Texture.solid1x1(255, 255, 255, 255); // white
            defMR = Texture.solid1x1(255, 255, 255, 255);        // metallic=B=1, roughness=G=1 -> factors used
            defNormal = Texture.solid1x1(128, 128, 255, 255);    // flat tangent-space normal (0,0,1)
            defWhite = Texture.solid1x1(255, 255, 255, 255);     // occlusion=1 -> no occlusion
        }
        if (baseColor == null) baseColor = defBaseColor;
        if (metallicRoughness == null) metallicRoughness = defMR;
        if (normal == null) normal = defNormal;
        if (occlusion == null) occlusion = defWhite;
    }

    public void apply(ShaderProgram s) {
        ensureDefaults();
        baseColor.bind(0);        s.setInt("uBaseColorTex", 0);
        metallicRoughness.bind(1); s.setInt("uMetallicRoughnessTex", 1);
        normal.bind(2);           s.setInt("uNormalTex", 2);
        occlusion.bind(3);        s.setInt("uOcclusionTex", 3);
        s.setVec4("uBaseColorFactor", baseColorFactor[0], baseColorFactor[1], baseColorFactor[2], baseColorFactor[3]);
        s.setFloat("uMetallicFactor", metallicFactor);
        s.setFloat("uRoughnessFactor", roughnessFactor);
        s.setFloat("uNormalScale", normalScale);
        s.setFloat("uOcclusionStrength", occlusionStrength);
        s.setInt("uHasNormalMap", hasNormalMap ? 1 : 0);
    }

    /** Free only textures unique to this material (not the shared defaults). */
    public void destroy() {
        destroyIfOwned(baseColor); destroyIfOwned(metallicRoughness);
        destroyIfOwned(normal);    destroyIfOwned(occlusion);
    }
    private static void destroyIfOwned(Texture t) {
        if (t != null && t != defBaseColor && t != defMR && t != defNormal && t != defWhite) t.destroy();
    }
}
