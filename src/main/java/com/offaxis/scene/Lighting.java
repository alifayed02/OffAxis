package com.offaxis.scene;

import com.offaxis.render.ShaderProgram;
import org.joml.Vector3f;

/** Scene lights (spot key + ambient env + cyan rim) for the PBR shader. */
public class Lighting {
    public final Vector3f spotPos = new Vector3f(0, 20, 10);
    public float spotIntensity;      // from Params.lightIntensity
    public float ambientIntensity;   // from Params.ambientIntensity
    public final Vector3f rimPos = new Vector3f(0, -10, -10);
    public final Vector3f rimColor = new Vector3f(0, 1, 1);
    // Procedural environment (image-based lighting): sky (up) / horizon / ground (down).
    public final Vector3f skyColor = new Vector3f(0.50f, 0.55f, 0.65f);
    public final Vector3f horizonColor = new Vector3f(0.35f, 0.38f, 0.42f);
    public final Vector3f groundColor = new Vector3f(0.12f, 0.12f, 0.14f);
    public float rimIntensity = 120f;

    public void apply(ShaderProgram s) {
        s.setVec3("uSpotPos", spotPos.x, spotPos.y, spotPos.z);
        // Radiance = intensity / dist^2 in the shader; scale the raw slider value to a sane range.
        s.setFloat("uSpotIntensity", spotIntensity * 0.15f);
        s.setVec3("uRimPos", rimPos.x, rimPos.y, rimPos.z);
        s.setVec3("uRimColor", rimColor.x, rimColor.y, rimColor.z);
        s.setFloat("uRimIntensity", rimIntensity);
        s.setVec3("uSkyColor", skyColor.x, skyColor.y, skyColor.z);
        s.setVec3("uHorizonColor", horizonColor.x, horizonColor.y, horizonColor.z);
        s.setVec3("uGroundColor", groundColor.x, groundColor.y, groundColor.z);
        s.setFloat("uEnvIntensity", ambientIntensity / 5f); // "Ambient" slider -> env intensity (default 5 -> 1.0)
    }

    public org.joml.Matrix4f lightViewProj() {
        return com.offaxis.render.ShadowMap.computeLightViewProj(
                spotPos, new org.joml.Vector3f(0f, 0f, 0f), (float) Math.toRadians(70.0), 1f, 300f);
    }
}
