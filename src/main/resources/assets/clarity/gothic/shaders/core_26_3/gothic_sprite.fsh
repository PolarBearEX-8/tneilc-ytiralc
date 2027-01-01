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
    vec2 uv = (vViewPos.xy * LProj.xy / d - LProj.zw) * 0.5 + 0.5; return 1.0 - smoothstep(0.05, 0.70, d - WorldZ.x / (texture(WorldDepth, uv).r + WorldZ.y) * 1.002);
#else
    return 1.0;
#endif
}
#else
float inWorld() { return 1.0; }
#endif
uniform sampler2D Sprite;
vec3 toLin(vec3 c) { return mix(c / 12.92, pow((c + 0.055) / 1.055, vec3(2.4)), step(0.04045, c)); }
void main() { vec4 t = texture(Sprite, vUv); fragColor = vec4(heat(toLin(t.rgb) * vColor.rgb) / FX, t.a * vColor.a * inWorld()); }
