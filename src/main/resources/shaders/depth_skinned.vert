#version 330 core
layout (location = 0) in vec3 aPos;
layout (location = 4) in vec4 aJoints;
layout (location = 5) in vec4 aWeights;
uniform mat4 uLightViewProj;
uniform mat4 uModel;
const int MAX_JOINTS = 6;
uniform mat4 uJoints[MAX_JOINTS];
void main() {
    mat4 skin =
        aWeights.x * uJoints[int(aJoints.x)] +
        aWeights.y * uJoints[int(aJoints.y)] +
        aWeights.z * uJoints[int(aJoints.z)] +
        aWeights.w * uJoints[int(aJoints.w)];
    gl_Position = uLightViewProj * uModel * (skin * vec4(aPos, 1.0));
}
