#version 330 core
// One thread: brightest near the head, fading down the tail, soft across.
in vec2 vLocal;
flat in vec3 vCol;
flat in float vA;
out vec4 fragColor;

void main() {
    if (vA < 0.002) discard;
    float across = exp(-vLocal.y * vLocal.y * 3.2) * smoothstep(1.0, 0.6, abs(vLocal.y));
    float along = smoothstep(-1.0, 0.75, vLocal.x) * smoothstep(1.0, 0.80, vLocal.x);
    fragColor = vec4(pow(vCol * across * along * vA, vec3(1.0 / 2.2)), 0.0);
}
