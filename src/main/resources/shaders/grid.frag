#version 330 core
in vec3 vPos;
uniform vec3 uColor;
out vec4 FragColor;
void main() {
    // Steady grid glow — no pulsation, no along-line brightness banding.
    // Gentle depth fade for the "deep chamber" feel, clamped so even the
    // farthest lines stay clearly visible (no missing/gapped lines).
    float depth = clamp(-vPos.z / 80.0, 0.0, 1.0); // 0 at the front opening, 1 at the back wall
    float glow = mix(0.9, 0.4, depth);             // near -> far, never fades to 0
    FragColor = vec4(uColor * glow, 1.0);
}
