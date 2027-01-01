#version 330 core

in vec2 uv;
layout(location = 0) out vec4 oBody;
layout(location = 1) out vec4 oCore;

uniform int   uStyle;
uniform float uTime;

const float AA = 2.0 / 256.0;

float hash(vec2 p) { return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453); }
float vnoise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1, 0)), u.x), mix(hash(i + vec2(0, 1)), hash(i + vec2(1, 1)), u.x), u.y);
}
float fbm(vec2 p) { float s = 0.0, a = 0.5; for (int i = 0; i < 4; i++) { s += a * vnoise(p); p = p * 2.03 + 7.1; a *= 0.5; } return s; }

float sdSeg(vec2 p, vec2 a, vec2 b) {
    vec2 pa = p - a, ba = b - a;
    float h = clamp(dot(pa, ba) / dot(ba, ba), 0.0, 1.0);
    return length(pa - ba * h);
}
float sdTri(vec2 p, vec2 p0, vec2 p1, vec2 p2) {
    vec2 e0 = p1 - p0, e1 = p2 - p1, e2 = p0 - p2;
    vec2 v0 = p - p0, v1 = p - p1, v2 = p - p2;
    vec2 pq0 = v0 - e0 * clamp(dot(v0, e0) / dot(e0, e0), 0.0, 1.0);
    vec2 pq1 = v1 - e1 * clamp(dot(v1, e1) / dot(e1, e1), 0.0, 1.0);
    vec2 pq2 = v2 - e2 * clamp(dot(v2, e2) / dot(e2, e2), 0.0, 1.0);
    float s = sign(e0.x * e2.y - e0.y * e2.x);
    vec2 d = min(min(vec2(dot(pq0, pq0), s * (v0.x * e0.y - v0.y * e0.x)),
                     vec2(dot(pq1, pq1), s * (v1.x * e1.y - v1.y * e1.x))),
                     vec2(dot(pq2, pq2), s * (v2.x * e2.y - v2.y * e2.x)));
    return -sqrt(d.x) * sign(d.y);
}
float fill(float d) { return smoothstep(AA, -AA, d); }
float glow(float d, float k) { return exp(-max(d, 0.0) * k); }
float smin(float a, float b, float k) { float h = clamp(0.5 + 0.5 * (b - a) / k, 0.0, 1.0); return mix(b, a, h) - k * h * (1.0 - h); }

void main() {
    vec2 p = uv * 2.0 - 1.0;
    float t = uTime;
    float bodyA = 0.0, shade = 1.0, core = 0.0;

    if (uStyle == 0) {
        vec2 T = vec2(0.0, 0.52), L = vec2(-0.56, -0.12), R = vec2(0.56, -0.12);
        float c = min(sdSeg(p, L, T), sdSeg(p, T, R));
        float d = c - 0.115;
        float pulse = 0.88 + 0.12 * sin(t * 4.0);
        bodyA = max(fill(d), glow(d, 9.0) * 0.75 * pulse);
        shade = mix(0.85, 1.0, fill(d));
        core = fill(c - 0.045) + glow(c - 0.045, 30.0) * 0.4;
    } else if (uStyle == 1) {
        vec2 T = vec2(0.0, 0.84), R = vec2(0.52, -0.6), N = vec2(0.0, -0.26), L = vec2(-0.52, -0.6);
        float d = min(sdTri(p, T, R, N), sdTri(p, T, N, L));
        float n = fbm(vec2(p.x * 3.0, p.y * 2.2 - t * 2.4));
        float f = fill(d);
        float rim = smoothstep(-0.09, -0.005, d) * f;
        bodyA = max(f, glow(d, 11.0) * 0.6);
        shade = mix(0.55 + 0.45 * n, 1.0, rim);
        float spine = exp(-abs(p.x) * 26.0) * smoothstep(-0.3, 0.8, p.y) * f;
        core = max(rim * 0.85, spine * (0.6 + 0.4 * n));
    } else if (uStyle == 2) {
        vec2 H = vec2(0.0, 0.42);
        float dh = length(p - H) - 0.19;
        float y = clamp((p.y + 0.86) / 1.28, 0.0, 1.0);
        float wob = (fbm(vec2(p.y * 4.0 - t * 3.0, 1.7)) - 0.5) * 0.09 * (1.0 - y);
        float wid = 0.19 * pow(y, 0.8);
        float dt = abs(p.x - wob) - wid;
        dt = max(dt, -p.y - 0.86);
        dt = max(dt, p.y - H.y);
        float d = smin(dh, dt, 0.08);
        float fade = pow(y, 1.4);
        bodyA = max(fill(d) * mix(0.4, 1.0, fade), glow(dh, 7.0) * 0.8);
        float streak = 0.72 + 0.28 * fbm(vec2(p.x * 16.0, p.y * 3.0 - t * 5.0));
        shade = mix(streak, 1.0, fill(dh));
        core = fill(length(p - H) - 0.11) + glow(length(p - H) - 0.11, 18.0) * 0.5;
        for (int i = 0; i < 6; i++) {
            float fi = float(i);
            float life = fract(t * 0.9 + fi * 0.173);
            vec2 sp = H + vec2((hash(vec2(fi, floor(t * 0.9 + fi * 0.173))) - 0.5) * 0.5, -0.15 - life * 1.0);
            float s = exp(-length(p - sp) * 60.0) * (1.0 - life);
            bodyA = max(bodyA, s);
            core = max(core, s * 0.8);
        }
    } else if (uStyle == 3) {
        vec2 T = vec2(0.0, 0.86), R = vec2(0.44, -0.04), B = vec2(0.0, -0.72), L = vec2(-0.44, -0.04);
        float d = min(sdTri(p, T, R, B), sdTri(p, T, B, L));
        vec2 C = vec2(0.0, 0.08);
        float a = atan(p.y - C.y, p.x - C.x);
        float fa = floor((a + 3.14159) / 6.28318 * 8.0);
        float ang = (fa + 0.5) / 8.0 * 6.28318 - 3.14159;
        float light = 0.5 + 0.5 * cos(ang - t * 0.8);
        float edges = 0.0;
        edges = max(edges, exp(-sdSeg(p, C, T) * 90.0));
        edges = max(edges, exp(-sdSeg(p, C, R) * 90.0));
        edges = max(edges, exp(-sdSeg(p, C, B) * 90.0));
        edges = max(edges, exp(-sdSeg(p, C, L) * 90.0));
        float rim = smoothstep(-0.06, 0.0, d);
        float f = fill(d);
        bodyA = max(f, glow(d, 12.0) * 0.5);
        shade = (0.45 + 0.55 * light) * (1.0 - 0.25 * rim) + edges * 0.3;
        float sweep = fract(t * 0.35) * 3.2 - 1.6;
        float glint = exp(-pow((p.x * 0.7 + p.y) - sweep, 2.0) * 60.0);
        core = f * clamp(glint * 0.9 + edges * 0.55 + rim * 0.5 + pow(light, 6.0) * 0.4, 0.0, 1.0);
    } else if (uStyle == 4) {
        for (int i = 0; i < 3; i++) {
            float fi = float(i);
            float yo = 0.5 - fi * 0.42;
            float wv = 0.56 - fi * 0.06;
            vec2 T = vec2(0.0, yo), L = vec2(-wv, yo - 0.4), R = vec2(wv, yo - 0.4);
            float c = min(sdSeg(p, L, T), sdSeg(p, T, R));
            float d = c - (0.085 - fi * 0.012);
            float act = 0.3 + 0.7 * pow(0.5 + 0.5 * sin(t * 5.5 + fi * 1.15), 3.0);
            bodyA = max(bodyA, max(fill(d) * (0.45 + 0.55 * act), glow(d, 13.0) * 0.55 * act));
            core = max(core, fill(c - 0.03) * act);
        }
        shade = 1.0;
    } else if (uStyle == 5) {
        vec2 O = vec2(0.0, -0.78);
        vec2 q = p - O;
        float r = length(q);
        float a = abs(atan(q.x, q.y));
        float half_ = 0.42;
        float dSec = max(max(r - 1.58, 0.16 - r), (a - half_) * r);
        float f = fill(dSec);
        float rings = smoothstep(0.75, 1.0, fract(r * 3.2 - t * 1.6)) * smoothstep(0.16, 0.5, r);
        float outer = exp(-abs(r - 1.55) * 60.0) * step(a, half_ + 0.02);
        float sides = exp(-abs((a - half_) * r) * 70.0) * step(r, 1.58) * step(0.16, r);
        bodyA = max(f * (0.26 + 0.38 * smoothstep(0.2, 1.5, r) + rings * 0.55), max(outer, sides * 0.8));
        bodyA = max(bodyA, glow(dSec, 10.0) * 0.35);
        shade = 1.0;
        core = max(outer, rings * f * 0.6);
    } else if (uStyle == 6) {
        vec2 T = vec2(0.0, 0.26), R = vec2(0.4, -0.68), L = vec2(-0.4, -0.68);
        float d = sdTri(p, T, R, vec2(0.0, -0.5));
        d = min(d, sdTri(p, T, vec2(0.0, -0.5), L)) - 0.04;
        float f = fill(d);
        bodyA = max(f, glow(d, 10.0) * 0.5);
        shade = mix(0.75, 1.0, smoothstep(-0.7, 0.3, p.y));
        core = fill(d + 0.11) * 0.7;
        vec2 q = p - T;
        float ang = abs(atan(q.x, q.y));
        for (int i = 0; i < 3; i++) {
            float ph = fract(t * 1.1 + float(i) / 3.0);
            float rr = 0.12 + ph * 0.6;
            float ring = exp(-abs(length(q) - rr) * 55.0) * smoothstep(1.1, 0.6, ang) * (1.0 - ph);
            bodyA = max(bodyA, ring);
            core = max(core, ring * 0.7);
        }
    } else {
        vec2 q = p;
        float n = fbm(vec2(q.x * 3.0, q.y * 2.5 - t * 3.2));
        q.x += (n - 0.5) * 0.22 * smoothstep(-0.4, 0.8, q.y);
        float base = length(q - vec2(0.0, -0.32)) - 0.38;
        float tipd = sdTri(q, vec2(0.0, 0.88), vec2(0.33, -0.2), vec2(-0.33, -0.2));
        float d = smin(base, tipd, 0.18);
        float f = fill(d);
        bodyA = max(f, glow(d, 8.0) * 0.55);
        shade = mix(0.6, 1.0, n) * mix(1.0, 0.8, smoothstep(0.0, 0.8, q.y));
        float inner = smin(length(q - vec2(0.0, -0.38)) - 0.2, sdTri(q, vec2(0.0, 0.42), vec2(0.17, -0.3), vec2(-0.17, -0.3)), 0.12);
        core = fill(inner) * (0.7 + 0.3 * n) + glow(inner, 14.0) * 0.3;
    }

    bodyA = clamp(bodyA, 0.0, 1.0);
    core = clamp(core, 0.0, 1.0);
    oBody = vec4(vec3(clamp(shade, 0.0, 1.0)), bodyA);
    oCore = vec4(1.0, 1.0, 1.0, core);
}
