#version 330 core
in vec2 vLocal;
in vec3 vCol;
in vec3 vGlow;
in float vA;
in float vHard;
out vec4 fragColor;

void main() {
    float d2 = dot(vLocal, vLocal);
    float soft = exp(-d2 * 2.8) * step(d2, 1.0);
    float dm = abs(vLocal.x) + abs(vLocal.y);
    float hardM = (1.0 - smoothstep(0.9, 1.0, dm)) * (0.75 + 0.25 * smoothstep(0.55, 0.9, dm));
    float m = mix(soft, hardM, vHard);
    float a = m * vA;
    if (a < 0.002) discard;
    fragColor = vec4((vCol * 0.8 + vGlow) * a, a * 0.5);
}
