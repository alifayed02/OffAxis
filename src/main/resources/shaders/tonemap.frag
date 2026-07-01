#version 330 core
in vec2 vUv;
uniform sampler2D uScene;
out vec4 FragColor;
// ACES filmic approximation (Narkowicz), matches THREE.ACESFilmicToneMapping look.
vec3 aces(vec3 x) {
    float a = 2.51, b = 0.03, c = 2.43, d = 0.59, e = 0.14;
    return clamp((x * (a * x + b)) / (x * (c * x + d) + e), 0.0, 1.0);
}
void main() {
    vec3 hdr = texture(uScene, vUv).rgb;
    vec3 mapped = aces(hdr);
    mapped = pow(mapped, vec3(1.0 / 2.2)); // gamma
    FragColor = vec4(mapped, 1.0);
}
