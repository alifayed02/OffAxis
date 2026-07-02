#version 330 core
layout (location = 0) in vec3 aPos;
layout (location = 1) in vec3 aNormal;
layout (location = 2) in vec2 aUv;
layout (location = 3) in vec4 aTangent;
layout (location = 4) in vec4 aJoints;   // joint indices stored as floats
layout (location = 5) in vec4 aWeights;
uniform mat4 uViewProjection;
uniform mat4 uModel;
uniform mat4 uLightViewProj;
const int MAX_JOINTS = 6;
uniform mat4 uJoints[MAX_JOINTS];
out vec3 vWorldPos;
out vec3 vNormal;
out vec4 vTangent;
out vec2 vUv;
out vec4 vLightSpacePos;
void main() {
    mat4 skin =
        aWeights.x * uJoints[int(aJoints.x)] +
        aWeights.y * uJoints[int(aJoints.y)] +
        aWeights.z * uJoints[int(aJoints.z)] +
        aWeights.w * uJoints[int(aJoints.w)];
    vec4 skinned = skin * vec4(aPos, 1.0);
    vec4 world = uModel * skinned;
    vWorldPos = world.xyz;
    mat3 nm = mat3(uModel * skin);
    vNormal = normalize(nm * aNormal);
    vTangent = vec4(normalize(nm * aTangent.xyz), aTangent.w);
    vUv = aUv;
    vLightSpacePos = uLightViewProj * world;
    gl_Position = uViewProjection * world;
}
