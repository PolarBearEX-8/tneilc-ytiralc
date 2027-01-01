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
#ifdef GOTHIC_WORLD
layout(location = 1) in vec3 vViewPos;
#ifdef GOTHIC_WORLD_DEPTH
uniform sampler2D WorldDepth;
#endif
layout(std140) uniform GothicLens {
    vec4 LProj;
    vec4 LLens;
    vec4 LAxis;
    vec4 LRight;
    vec4 LZoom;
    vec4 LRip;
    vec4 LLightA;
    vec4 LLightB;
    vec4 WorldZ;
};
float inWorld() {
    float d = -vViewPos.z; if (d <= 0.0) return 0.0;
#ifdef GOTHIC_WORLD_DEPTH
    vec2 uv = (vViewPos.xy * LProj.xy / d - LProj.zw) * 0.5 + 0.5; if (d > WorldZ.x / (texture(WorldDepth, uv).r + WorldZ.y) * 1.002 + 0.05) return 0.0;
#endif
    return 1.0;
}
#else
float inWorld() { return 1.0; }
#endif
float h(vec2 p) { return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5); }
float n(vec2 p) { vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f); return mix(mix(h(i), h(i + vec2(1.0, 0.0)), f.x), mix(h(i + vec2(0.0, 1.0)), h(i + vec2(1.0, 1.0)), f.x), f.y); }
void main() {
    float seen = inWorld(); if (seen <= 0.0) discard;
    float a = clamp(vColor.a, 0.0, 1.0), v = vUv.y * 2.0 - 1.0, u = vUv.x, s = vColor.g * 17.0; vec3 c;
    if (vColor.r < 0.5) { float w = exp(-v * v * 90.0) * 2.6 + exp(-v * v * 9.0) * 0.55, k = pow(max(0.0, 1.0 - a), 2.2) * (0.72 + 0.5 * n(vec2(u * 5.0 - a * 14.0 + s, 2.0))); c = mix(vec3(1.0, 0.13, 0.02), vec3(1.0, 0.80, 0.48), exp(-v * v * 60.0) * (1.0 - a)) * w * k * 2.4; }
    else {
        float g = 0.30 + 0.62 * sqrt(a), z = 0.0, wob = (n(vec2(u * 1.7 + s, a * 3.0)) - 0.5) * 0.55 * a;
        for (int i = 0; i < 3; i++) { float ph = u * 5.2 - a * 3.4 + s + float(i) * 2.0944, y = sin(ph) * g + wob + (n(vec2(u * 7.0 + s, float(i) * 9.0 + a * 4.0)) - 0.5) * 0.34 * a, d = abs(v - y), th = 0.020 + 0.085 * a; z += exp(-d * d / (th * th)) * (0.55 + 0.45 * cos(ph)); }
        float m = exp(-v * v * 3.0) * 0.10, er = smoothstep(a * 1.25 - 0.35, a * 1.25 + 0.10, n(vec2(u * 4.0 + s * 3.0, v * 2.5 + a * 2.0)) + 0.18), k = pow(max(0.0, 1.0 - a), 1.5) * er * (1.0 - smoothstep(0.82, 1.0, abs(v)));
        c = mix(vec3(1.0, 0.42, 0.12), vec3(0.62, 0.035, 0.008), smoothstep(0.0, 0.42, a)) * (z * 1.25 + m) * k * 1.7;
    }
    fragColor = vec4(heat(c) * vColor.b * seen * smoothstep(0.0, 0.45, u) / FX, 1.0);
}
