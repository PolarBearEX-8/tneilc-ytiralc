#version 330 core

in vec2 uv;
out vec4 fragColor;

uniform vec4  uRect0;
uniform vec4  uRect1;
uniform float uRadius;
uniform float uScale;
uniform float uFbH;
uniform float uTime;
uniform vec3  uAccent;
uniform vec3  uAccent2;
uniform float uIntensity;
uniform int   uStyle;

const float TAU = 6.28318530718;

float sdRound(vec2 p, vec4 r, float rad) {
    vec2 c = r.xy + r.zw * 0.5;
    vec2 q = abs(p - c) - r.zw * 0.5 + rad;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - rad;
}

float hash(vec2 p) { return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453); }
float vnoise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1, 0)), u.x), mix(hash(i + vec2(0, 1)), hash(i + vec2(1, 1)), u.x), u.y);
}

vec4 effect(vec2 p, vec4 r) {
    if (r.z <= 0.0) return vec4(0.0);
    float rad = min(uRadius, min(r.z, r.w) * 0.5);
    float d = sdRound(p, r, rad);
    float inside = clamp(0.5 - d * uScale, 0.0, 1.0);
    if (inside <= 0.0) return vec4(0.0);
    vec2 l = (p - r.xy) / r.zw;
    float t = uTime;
    vec3 col = uAccent;
    float a = 0.0;

    if (uStyle == 1) {
        float v = 0.5 + 0.5 * sin(l.x * TAU * 0.8 - t * 0.45 + sin(l.y * 3.0 + t * 0.6) * 0.5);
        col = mix(uAccent, uAccent2, v);
        a = 0.34 * (0.55 + 0.45 * (1.0 - l.y));
    } else if (uStyle == 2) {
        float x = (p.x - r.x) / 40.0;
        float n = vnoise(vec2(x * 1.6 - t * 0.12, t * 0.08)) * 0.6 + vnoise(vec2(x * 3.7 + t * 0.09, 5.0 + t * 0.11)) * 0.4;
        float centre = 0.5 + 0.28 * sin(x * 2.1 + t * 0.35);
        float band = exp(-pow((l.y - centre) / 0.24, 2.0));
        col = mix(uAccent, uAccent2, n);
        a = 0.55 * band * smoothstep(0.3, 0.75, n);
    } else if (uStyle == 3) {
        float period = 5.5, ph = mod(t, period) / period;
        float sweep = smoothstep(0.0, 0.4, ph);
        float pos = mix(-30.0, r.z + 30.0, sweep);
        float dx = (p.x - r.x) - pos + (p.y - r.y) * 0.9;
        col = mix(vec3(1.0), uAccent, 0.35);
        a = 0.3 * exp(-dx * dx / 40.0) * step(ph, 0.4);
    } else if (uStyle == 4) {
        float rim = exp(-abs(d) * uScale * 0.55) * inside;
        vec2 hs = r.zw * 0.5, q = p - (r.xy + hs);
        float u = q.x / hs.x, v = q.y / hs.y, s;
        if (abs(v) >= abs(u)) s = v < 0.0 ? hs.x + q.x : 2.0 * hs.x + 2.0 * hs.y + (hs.x - q.x);
        else s = u > 0.0 ? 2.0 * hs.x + (hs.y + q.y) : 4.0 * hs.x + 2.0 * hs.y + (hs.y - q.y);
        s /= 4.0 * (hs.x + hs.y);
        float run = 0.0;
        for (int k = 0; k < 2; k++) {
            float rp = fract(t * 0.06 + float(k) * 0.5);
            float dd = abs(s - rp); dd = min(dd, 1.0 - dd);
            run += exp(-dd * dd / 0.0006);
        }
        col = mix(uAccent, vec3(1.0), 0.25 * run);
        a = rim * (0.25 + 1.1 * run) + 0.06 * (1.0 - l.y);
    }
    a *= uIntensity * inside;
    return vec4(col * a, a);
}

void main() {
    vec2 p = vec2(gl_FragCoord.x, uFbH - gl_FragCoord.y) / uScale;
    vec4 a = effect(p, uRect0);
    vec4 b = effect(p, uRect1);
    fragColor = a.a >= b.a ? a : b;
}
