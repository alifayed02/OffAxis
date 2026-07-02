#version 330 core
in vec3 vWorldPos;
in vec3 vNormal;
in vec4 vTangent;
in vec2 vUv;
in vec4 vLightSpacePos;

uniform sampler2D uBaseColorTex;
uniform sampler2D uMetallicRoughnessTex;
uniform sampler2D uNormalTex;
uniform sampler2D uOcclusionTex;
uniform sampler2D uShadowMap;

uniform vec4 uBaseColorFactor;
uniform float uMetallicFactor;
uniform float uMetalnessScale; // global metalness override (1 = as-authored; lower = more dielectric)
uniform float uRoughnessFactor;
uniform float uNormalScale;
uniform float uOcclusionStrength;
uniform int uHasNormalMap;

uniform vec3 uCameraPos;
uniform vec3 uSpotPos;
uniform float uSpotIntensity;
uniform vec3 uRimPos;
uniform vec3 uRimColor;
uniform float uRimIntensity;
uniform vec3 uSkyColor;
uniform vec3 uHorizonColor;
uniform vec3 uGroundColor;
uniform float uEnvIntensity;
uniform int uShadowEnabled;

out vec4 FragColor;
const float PI = 3.14159265359;

vec3 srgbToLinear(vec3 c) { return pow(c, vec3(2.2)); }

float distributionGGX(vec3 N, vec3 H, float rough) {
    float a = rough * rough; float a2 = a * a;
    float NdotH = max(dot(N, H), 0.0);
    float d = NdotH * NdotH * (a2 - 1.0) + 1.0;
    return a2 / (PI * d * d + 1e-5);
}
float geometrySchlickGGX(float NdotV, float rough) {
    float r = rough + 1.0; float k = (r * r) / 8.0;
    return NdotV / (NdotV * (1.0 - k) + k);
}
float geometrySmith(vec3 N, vec3 V, vec3 L, float rough) {
    return geometrySchlickGGX(max(dot(N, V), 0.0), rough) * geometrySchlickGGX(max(dot(N, L), 0.0), rough);
}
vec3 fresnelSchlick(float cosT, vec3 F0) { return F0 + (1.0 - F0) * pow(clamp(1.0 - cosT, 0.0, 1.0), 5.0); }
vec3 fresnelSchlickRough(float cosT, vec3 F0, float rough) {
    return F0 + (max(vec3(1.0 - rough), F0) - F0) * pow(clamp(1.0 - cosT, 0.0, 1.0), 5.0);
}

vec3 getNormal() {
    vec3 N = normalize(vNormal);
    if (uHasNormalMap == 1 && dot(vTangent.xyz, vTangent.xyz) > 0.1) {
        vec3 T = normalize(vTangent.xyz - N * dot(N, vTangent.xyz));
        vec3 B = cross(N, T) * vTangent.w;
        vec3 n = texture(uNormalTex, vUv).rgb * 2.0 - 1.0;
        n.xy *= uNormalScale;
        return normalize(mat3(T, B, N) * n);
    }
    return N;
}

vec3 brdf(vec3 N, vec3 V, vec3 L, vec3 radiance, vec3 albedo, float metallic, float rough, vec3 F0) {
    float NdotL = max(dot(N, L), 0.0);
    if (NdotL <= 0.0) return vec3(0.0);
    vec3 H = normalize(V + L);
    float NDF = distributionGGX(N, H, rough);
    float G = geometrySmith(N, V, L, rough);
    vec3 F = fresnelSchlick(max(dot(H, V), 0.0), F0);
    vec3 spec = (NDF * G * F) / max(4.0 * max(dot(N, V), 0.0) * NdotL, 0.001);
    vec3 kd = (vec3(1.0) - F) * (1.0 - metallic);
    return (kd * albedo / PI + spec) * radiance * NdotL;
}

float shadowFactor(vec3 N, vec3 L) {
    if (uShadowEnabled != 1) return 1.0;
    vec3 p = vLightSpacePos.xyz / vLightSpacePos.w;
    p = p * 0.5 + 0.5;
    if (p.z > 1.0 || p.x < 0.0 || p.x > 1.0 || p.y < 0.0 || p.y > 1.0) return 1.0;
    float bias = max(0.0015 * (1.0 - dot(N, L)), 0.0004);
    vec2 texel = 1.0 / vec2(textureSize(uShadowMap, 0));
    float sh = 0.0;
    for (int x = -1; x <= 1; x++)
        for (int y = -1; y <= 1; y++) {
            float d = texture(uShadowMap, p.xy + vec2(x, y) * texel).r;
            sh += (p.z - bias > d) ? 0.0 : 1.0;
        }
    return sh / 9.0;
}

// Procedural environment: vertical gradient (sky up, horizon, ground down).
vec3 envColor(vec3 dir) {
    float t = clamp(dir.y, -1.0, 1.0);
    vec3 c = (t > 0.0) ? mix(uHorizonColor, uSkyColor, t)
                       : mix(uHorizonColor, uGroundColor, -t);
    return c * uEnvIntensity;
}
// Softened hemisphere irradiance (wide average biased by the normal's up-ness).
vec3 envIrradiance(vec3 N) {
    float t = 0.5 + 0.5 * clamp(N.y, -1.0, 1.0);
    vec3 upper = mix(uHorizonColor, uSkyColor, 0.5);
    vec3 lower = mix(uHorizonColor, uGroundColor, 0.5);
    return mix(lower, upper, t) * uEnvIntensity;
}

void main() {
    vec4 bc = texture(uBaseColorTex, vUv) * uBaseColorFactor;
    vec3 albedo = srgbToLinear(bc.rgb);
    vec2 mr = texture(uMetallicRoughnessTex, vUv).bg; // B=metallic, G=roughness
    float metallic = clamp(mr.x * uMetallicFactor * uMetalnessScale, 0.0, 1.0);
    float rough = clamp(mr.y * uRoughnessFactor, 0.04, 1.0);
    float ao = 1.0 + uOcclusionStrength * (texture(uOcclusionTex, vUv).r - 1.0);

    vec3 N = getNormal();
    vec3 V = normalize(uCameraPos - vWorldPos);
    vec3 F0 = mix(vec3(0.04), albedo, metallic);

    vec3 Lo = vec3(0.0);
    // Spotlight (key) — shadowed
    {
        vec3 d = uSpotPos - vWorldPos;
        vec3 L = normalize(d);
        vec3 radiance = vec3(uSpotIntensity / max(dot(d, d), 1.0));
        Lo += brdf(N, V, L, radiance, albedo, metallic, rough, F0) * shadowFactor(N, L);
    }
    // Rim point light
    {
        vec3 d = uRimPos - vWorldPos;
        vec3 L = normalize(d);
        vec3 radiance = uRimColor * (uRimIntensity / max(dot(d, d), 1.0));
        Lo += brdf(N, V, L, radiance, albedo, metallic, rough, F0);
    }
    // Image-based ambient from the procedural environment.
    vec3 F = fresnelSchlickRough(max(dot(N, V), 0.0), F0, rough);
    vec3 kd = (vec3(1.0) - F) * (1.0 - metallic);
    vec3 irradiance = envIrradiance(N);
    vec3 diffuseIBL = kd * albedo * irradiance;
    vec3 R = reflect(-V, N);
    vec3 prefiltered = mix(envColor(R), irradiance, rough); // rougher -> blurrier reflection
    vec3 specularIBL = prefiltered * F;
    vec3 ambient = (diffuseIBL + specularIBL) * ao;

    vec3 color = Lo + ambient;
    FragColor = vec4(color, 1.0); // linear HDR; ACES pass tone-maps + gammas
}
