#version 330
#extension GL_ARB_separate_shader_objects : require
layout(location = 0) in vec3 vPos; layout(location = 2) in vec2 vUv; layout(location = 4) in vec3 vExtra; layout(location = 0) out vec4 fragColor;
layout(std140) uniform GothicScene {
    mat4 Proj; mat4 View;
    vec4 DirDir[2]; vec4 DirCol[2];
    vec4 PointPos[4]; vec4 PointCol[4];
    vec4 Misc;
    vec4 Fog;
    vec4 Paint[10];
};
#if !defined(GOTHIC_RIBBON) && !defined(GOTHIC_FLAME)
uniform sampler2D Sprite;
#endif
float h3(vec3 p) { p = fract(p * 0.3183099 + 0.1); p *= 17.0; return fract(p.x * p.y * p.z * (p.x + p.y + p.z)); }
float n3(vec3 x) { vec3 i = floor(x), f = fract(x); f = f * f * (3.0 - 2.0 * f); return mix(mix(mix(h3(i), h3(i + vec3(1, 0, 0)), f.x), mix(h3(i + vec3(0, 1, 0)), h3(i + vec3(1, 1, 0)), f.x), f.y), mix(mix(h3(i + vec3(0, 0, 1)), h3(i + vec3(1, 0, 1)), f.x), mix(h3(i + vec3(0, 1, 1)), h3(i + vec3(1, 1, 1)), f.x), f.y), f.z); }
vec3 toLin(vec3 c) { return mix(c / 12.92, pow((c + 0.055) / 1.055, vec3(2.4)), step(0.04045, c)); }
const float EXPOSURE = 1.5, S = 0.76, DS = 0.15;
vec3 toSrgb(vec3 c) { c = clamp(c, 0.0, 1.0); return mix(c * 12.92, 1.055 * pow(c, vec3(1.0 / 2.4)) - 0.055, step(0.0031308, c)); }
vec3 neutral(vec3 c) { c *= EXPOSURE; float x = min(c.r, min(c.g, c.b)); c -= x < 0.08 ? x - 6.25 * x * x : 0.04; float p = max(c.r, max(c.g, c.b)); if (p < S) return c; float d = 1.0 - S, np = 1.0 - d * d / (p + d - S); c *= np / p; return mix(c, vec3(np), 1.0 - 1.0 / (DS * (p - np) + 1.0)); }
#ifdef GOTHIC_8BIT
const float FX = 8.0;
#else
const float FX = 1.0;
#endif
vec3 heat(vec3 c) {
    float m = max(c.r, max(c.g, c.b)); if (Paint[9].x < 0.5 || m < 1e-5) return c;
    float t = c.g / max(c.r, 1e-5); vec3 g = mix(mix(Paint[6].rgb, Paint[7].rgb, smoothstep(0.02, 0.22, t)), Paint[8].rgb, smoothstep(0.35, 0.85, t));
    return mix(c, g * m, smoothstep(0.08, 0.45, (c.r - c.b) / m));
}
float fogAt(float d) { return Fog.w * clamp((d - Misc.z) / max(Misc.w - Misc.z, 0.001), 0.0, 1.0); }
void main() {
    float t = Misc.x, dark = 0.0; vec3 c = vec3(0.0);
#ifdef GOTHIC_FLAME
    float s = vExtra.x, y = vUv.y, x = (vUv.x - 0.5) * 2.0; bool jet = vExtra.z > 0.5; float sp = jet ? 5.5 : 2.2;
    float n = n3(vec3(x * 1.4 + s * 7.0, y * (jet ? 2.6 : 1.7) - t * sp, s * 3.0 + t * 0.7)) - 0.5, n2 = n3(vec3(x * 3.0, y * 5.0 - t * sp * 1.7, s * 9.0)) - 0.5; x += n * (0.35 + 0.9 * y) * y * 1.5 + n2 * 0.35 * y;
    float w = jet ? mix(0.85, 0.10, pow(max(0.0, y), 0.75)) : (0.62 * pow(clamp(y * 3.4, 0.0, 1.0), 0.55) * pow(max(0.0, 1.0 - y), 0.72) + 0.02), b = 1.0 - smoothstep(w * 0.25, w, abs(x)); b *= smoothstep(0.0, jet ? 0.02 : 0.10, y) * (1.0 - smoothstep(0.72, 1.0, y + n2 * 0.3));
    float k = 1.0 - smoothstep(0.0, w * 0.62, abs(x)); k *= 1.0 - smoothstep(0.15, 0.75, y); c = (mix(vec3(1.0, 0.16, 0.02), vec3(1.0, 0.55, 0.16), b * b) * b * 1.15 + vec3(1.0, 0.82, 0.50) * k * 1.6) * vExtra.y;
#endif
#ifdef GOTHIC_EMBER
    vec4 k = texture(Sprite, vUv); c = vExtra * toLin(k.rgb) * k.a * 3.2;
#endif
#ifdef GOTHIC_HALO
    vec4 k = texture(Sprite, vUv); c = toLin(k.rgb) * k.a * vExtra.x;
#endif
#ifdef GOTHIC_RIBBON
    float a = vUv.x, y = vUv.y * 2.0 - 1.0, d = vExtra.x; bool flat_ = vExtra.y > 0.5; if (a >= 1.0) discard;
    float n = n3(vec3(d * (flat_ ? 5.0 : 2.2), y * 2.2, t * (flat_ ? 0.6 : 1.4))) * 0.6 + n3(vec3(d * 9.0, y * 5.0, t * 2.0)) * 0.4, e = smoothstep(a * 1.15 - 0.12, a * 1.15 + 0.18, n + 0.08) * (1.0 - smoothstep(0.55, 1.0, abs(y))), k = exp(-y * y * (flat_ ? 5.0 : 14.0)) * exp(-a * 3.5);
    c = (mix(vec3(1.0, 0.40, 0.10), vec3(0.75, 0.05, 0.01), smoothstep(0.0, 0.5, a)) * e * (1.0 - a) * 0.9 + vec3(1.0, 0.7, 0.35) * k * 1.3) * (flat_ ? (0.55 + 0.45 * step(0.5, fract(d * 4.2 + abs(y) * 0.35))) : 1.0);
#endif
#ifdef GOTHIC_PRINT
    float a = vExtra.x; vec3 k = texture(Sprite, vUv).rgb; float n = n3(vec3((vUv * 2.0 - 1.0) * 6.0, vExtra.z)), h = exp(-a * 5.0), cr = k.g * (1.0 - smoothstep(0.45, 1.0, a + n * 0.25)), em = k.r * smoothstep(a * 1.3 - 0.1, a * 1.3 + 0.12, n + 0.12);
    c = (mix(vec3(1.0, 0.10, 0.015), vec3(1.0, 0.62, 0.24), h) * em * (0.35 + 2.6 * h) + vec3(1.0, 0.24, 0.05) * cr * (0.7 + 1.6 * h) + vec3(1.0, 0.12, 0.02) * k.b * 0.22 * h) * (1.0 - smoothstep(0.8, 1.0, a)); dark = k.r * 0.55 * (1.0 - smoothstep(0.6, 1.0, a));
#endif
    float fog = fogAt(length(vPos)); c = heat(c) * (1.0 - fog);
#ifdef GOTHIC_SMOKE
    if (vExtra.z > 0.5) { vec2 q = abs(vUv * 2.0 - 1.0); float r = vExtra.z > 1.5 ? pow(q.x * q.x * q.x * q.x + q.y * q.y * q.y * q.y, 0.25) : length(q); fragColor = vec4(0.0, 0.0, 0.0, vExtra.y * (1.0 - smoothstep(vExtra.z > 1.5 ? 0.5 : 0.82, 1.0, r)) * (1.0 - fog)); return; }
    vec4 q = texture(Sprite, vUv); fragColor = vec4(toSrgb(neutral(toLin(q.rgb) * vExtra.x * Misc.y)), q.a * vExtra.y * (1.0 - fog));
#else
#ifdef GOTHIC_GLOW
    fragColor = vec4(c / FX, 0.0);
#else
    vec3 o = toSrgb(neutral(c));
#ifdef GOTHIC_PRINT
    fragColor = vec4(o, 1.0 - pow(1.0 - dark * (1.0 - fog), 0.4545) * (1.0 - max(o.r, max(o.g, o.b))));
#else
    fragColor = vec4(o, max(o.r, max(o.g, o.b)));
#endif
#endif
#endif
}
