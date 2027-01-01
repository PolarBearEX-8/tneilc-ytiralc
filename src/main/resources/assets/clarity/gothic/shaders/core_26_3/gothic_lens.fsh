#version 330
#extension GL_ARB_separate_shader_objects : require

layout(location = 2) in vec2 vUv; layout(location = 0) out vec4 fragColor;
#ifdef GOTHIC_LENS_FX
uniform sampler2D WorldFx; uniform sampler2D WeaponLayer;
#else
uniform sampler2D World;
#endif
vec3 toLin(vec3 c) { return mix(c / 12.92, pow((c + 0.055) / 1.055, vec3(2.4)), step(0.04045, c)); }
const float EXPOSURE = 1.5, S = 0.76, D = 0.15;
vec3 toSrgb(vec3 c) { c = clamp(c, 0.0, 1.0); return mix(c * 12.92, 1.055 * pow(c, vec3(1.0 / 2.4)) - 0.055, step(0.0031308, c)); }
vec3 neutral(vec3 c) { c *= EXPOSURE; float x = min(c.r, min(c.g, c.b)); c -= x < 0.08 ? x - 6.25 * x * x : 0.04; float p = max(c.r, max(c.g, c.b)); if (p < S) return c; float d = 1.0 - S, np = 1.0 - d * d / (p + d - S); c *= np / p; return mix(c, vec3(np), 1.0 - 1.0 / (D * (p - np) + 1.0)); }
vec3 unNeutral(vec3 c) { float np = max(c.r, max(c.g, c.b)); if (np >= S) { np = min(np, 0.985); float d = 1.0 - S, p = d * d / (1.0 - np) - d + S, g = 1.0 - 1.0 / (D * (p - np) + 1.0); c = max((min(c, vec3(np)) - np * g) / (1.0 - g), 0.0) * p / np; } float x = min(c.r, min(c.g, c.b)); return (c + (x < 0.04 ? sqrt(max(x, 0.0) / 6.25) - x : 0.04)) / EXPOSURE; }
#ifndef GOTHIC_LENS_FX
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
#ifdef GOTHIC_WORLD_DEPTH
uniform sampler2D WorldDepth;
vec3 lit(vec2 uv, vec3 c) {
    if (LLightA.w + LLightB.w < 0.01) return c; float d = WorldZ.x / (texture(WorldDepth, uv).r + WorldZ.y); if (d > 200.0) return c; vec2 n = uv * 2.0 - 1.0; vec3 p = vec3(n.x * LRight.w * LZoom.x, n.y * LZoom.x, -1.0) * d;
    float a = distance(p, LLightA.xyz), b = distance(p, LLightB.xyz); vec3 k = heat(vec3(1.0, 0.36, 0.12)) * LLightA.w * pow(max(a, 0.6), -1.35) * max(0.0, 1.0 - a / 34.0) + heat(vec3(1.0, 0.28, 0.07)) * LLightB.w * pow(max(b, 0.4), -1.5) * max(0.0, 1.0 - b / 14.0); return c + (c * 0.9 + 0.02) * k * 0.30;
}
#else
vec3 lit(vec2 uv, vec3 c) { return c; }
#endif
vec2 rip(vec2 uv) { vec2 d = uv - LRip.xy; d.x *= LRight.w; float l = length(d), q = (l - LRip.z) / 0.045, k = exp(-q * q) * LRip.w; d /= max(l, 1e-4); d.x /= LRight.w; return uv - d * k * 0.05; }
#ifdef GOTHIC_LENS_FX
vec4 w(vec2 uv) { return texture(WorldFx, clamp(uv, vec2(0.001), vec2(0.999))); }
void show(vec4 c, float rim) { fragColor = c * (1.0 - texture(WeaponLayer, vUv).a); }
#else
vec4 w(vec2 uv) { uv = clamp(uv, vec2(0.001), vec2(0.999)); return vec4(lit(uv, unNeutral(toLin(texture(World, uv).rgb))), 1.0); }
void show(vec4 c, float rim) { fragColor = vec4(toSrgb(neutral(c.rgb + heat(vec3(0.05, 0.012, 0.006)) * rim)) + (fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715)))) - 0.5) / 255.0, 1.0); }
#endif
void main() {
    vec2 uv = rip(vUv), nd = vUv * 2.0 - 1.0; float asp = LRight.w, R = LLens.w, aim = LAxis.w, r = 99.0; vec3 N = LAxis.xyz, X = LRight.xyz, Y = cross(N, X); vec2 p = vec2(0.0);
    if (R > 0.0) { vec3 ray = vec3((nd + LProj.zw) / LProj.xy, -1.0); float t = dot(LLens.xyz, N) / dot(ray, N); vec3 h = ray * t - LLens.xyz; p = vec2(dot(h, X), dot(h, Y)) / R; r = t > 0.0 ? length(p) : 99.0; }
    if (r < 1.0) {
        vec2 eye = vec2(dot(-LLens.xyz, X), dot(-LLens.xyz, Y)) / R, k = vec2(1.0 / asp, 1.0) / LZoom.x * 0.5, o = 0.5 - N.xy / N.z * k + uv - vUv, q = p * (1.0 + 0.07 * r * r) * LZoom.y, f = p * r * r * 0.010 * LZoom.y;
        vec4 c = w(o + q * k); c.r = w(o + (q + f) * k).r; c.b = w(o + (q - f) * k).b; float sh = length(p + eye * 0.055);
        c.rgb *= vec3(1.05, 0.99, 0.95) * (1.0 - smoothstep(0.70, 1.02, sh)) * (1.0 - smoothstep(0.90, 1.0, r)); show(c, pow(r, 5.0) * (1.0 - smoothstep(0.93, 1.0, r))); return;
    }
    float a = aim * smoothstep(1.0, 1.5, r);
#ifndef GOTHIC_LENS_FX
    if (a <= 0.002 && distance(uv, vUv) < 1e-5 && LLightA.w + LLightB.w < 0.01) { fragColor = texture(World, vUv); return; }
#endif
    vec4 c = w(uv);
    if (a > 0.002) { vec4 b = c; for (int i = 0; i < 8; i++) { float g = float(i) * 0.785; b += w(uv + vec2(cos(g) / asp, sin(g)) * 0.012 * a * (i % 2 == 0 ? 1.0 : 0.55)); } c = mix(c, b / 9.0, a); c.rgb *= 1.0 - 0.90 * a; }
    show(c, 0.0);
}
