#version 330
#extension GL_ARB_separate_shader_objects : require

layout(location = 2) in vec2 vUv; layout(location = 3) in vec4 vColor; layout(location = 0) out vec4 fragColor;
#ifdef GOTHIC_8BIT
const float FX = 8.0;
#else
const float FX = 1.0;
#endif
layout(std140) uniform GothicFrame {
    mat4 Proj; mat4 View;
    vec4 DirDir[2]; vec4 DirCol[2];
    vec4 PointPos[4]; vec4 PointCol[4];
    vec4 Misc;
    vec4 LensC; vec4 LensN;
    vec4 Paint[10];
};
vec3 heat(vec3 c) {
    float m = max(c.r, max(c.g, c.b)); if (Paint[9].x < 0.5 || m < 1e-5) return c;
    float t = c.g / max(c.r, 1e-5); vec3 g = mix(mix(Paint[6].rgb, Paint[7].rgb, smoothstep(0.02, 0.22, t)), Paint[8].rgb, smoothstep(0.35, 0.85, t));
    return mix(c, g * m, smoothstep(0.08, 0.45, (c.r - c.b) / m));
}
float h(vec2 p) { return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5); }
float n(vec2 p) { vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f); return mix(mix(h(i), h(i + vec2(1.0, 0.0)), f.x), mix(h(i + vec2(0.0, 1.0)), h(i + vec2(1.0, 1.0)), f.x), f.y); }
void main() {
    float t = Misc.x, k = vColor.a, y = clamp(vUv.y, 0.0, 1.0), b = pow(y, 1.6) * max(k, 0.0), w = n(vec2(vUv.x * 14.0 - t * 9.0, vUv.y * 3.0)) * 0.6 + n(vec2(vUv.x * 30.0, vUv.y * 7.0 - t * 5.0)) * 0.4, q = clamp(k, 0.0, 1.0);
    float er = smoothstep(1.02 - q * 0.95, 1.42 - q * 0.95, w * 0.75 + y * 0.42), e = (b * (0.25 + 1.15 * w) * er + smoothstep(0.93, 1.0, y) * q * q * (0.5 + w)) * (1.0 - smoothstep(0.80, 1.0, vUv.x + 0.25 * w * (1.0 - y)));
    vec3 c = mix(vec3(0.75, 0.03, 0.006), vec3(1.0, 0.30, 0.05), clamp(e * 1.1, 0.0, 1.0)); c = mix(c, vec3(1.0, 0.86, 0.55), clamp(e * 1.5 - 0.85, 0.0, 1.0)); fragColor = vec4(heat(c) * e * 2.0 / FX, 1.0);
}
