#version 330 core
#ifndef VARIANT
#define VARIANT 0
#endif

in vec3 vPos;
out vec4 fragColor;

uniform mat4  uViewProj;
uniform vec3  uO, uR, uU, uF;
uniform float uS;
uniform vec3  uBoxC, uBoxH;
uniform float uTime;
uniform vec3  uC1, uC2;
uniform vec4  uP;
uniform vec4  uQ;
uniform float uOpacity;
uniform float uStepScale;

const float PI = 3.14159265, TAU = 6.2831853;

mat2 rot(float a) { float c = cos(a), s = sin(a); return mat2(c, -s, s, c); }
float sat(float x) { return clamp(x, 0.0, 1.0); }
float hash11(float p) { p = fract(p * 0.1031); p *= p + 33.33; p *= p + p; return fract(p); }
float hash12(vec2 p) { vec3 p3 = fract(vec3(p.xyx) * 0.1031); p3 += dot(p3, p3.yzx + 33.33); return fract((p3.x + p3.y) * p3.z); }
float hash13(vec3 p) { p = fract(p * 0.1031); p += dot(p, p.zyx + 31.32); return fract((p.x + p.y) * p.z); }
vec3  hash33(vec3 p) { p = fract(p * vec3(0.1031, 0.1030, 0.0973)); p += dot(p, p.yxz + 33.33); return fract((p.xxy + p.yxx) * p.zyx); }
float vnoise(vec3 p) {
    vec3 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    float a = mix(mix(hash13(i), hash13(i + vec3(1, 0, 0)), f.x), mix(hash13(i + vec3(0, 1, 0)), hash13(i + vec3(1, 1, 0)), f.x), f.y);
    float b = mix(mix(hash13(i + vec3(0, 0, 1)), hash13(i + vec3(1, 0, 1)), f.x), mix(hash13(i + vec3(0, 1, 1)), hash13(i + vec3(1, 1, 1)), f.x), f.y);
    return mix(a, b, f.z);
}
float fbm(vec3 p) { return vnoise(p) * 0.62 + vnoise(p * 2.07 + 5.3) * 0.38; }
float noise1(float x) { float i = floor(x), f = fract(x); f = f * f * (3.0 - 2.0 * f); return mix(hash11(i), hash11(i + 1.0), f); }

float glowFall(float d, float core, float R) {
    float x = max(d, 0.0);
    float w = max(1.0 - x / R, 0.0);
    return w * w * w / (1.0 + (x * x) / (core * core));
}
float sdSeg(vec3 p, vec3 a, vec3 b) { vec3 pa = p - a, ba = b - a; return length(pa - ba * clamp(dot(pa, ba) / dot(ba, ba), 0.0, 1.0)); }
float sdRing(vec3 p, float R) { return length(vec2(length(p.xz) - R, p.y)); }

float gCoreD = 1e9; vec3 gCoreC = vec3(0.0); float gCoreW = 0.01;
void core(float d, vec3 c, float w) { float k = d / w; if (k < gCoreD) { gCoreD = k; gCoreC = c; gCoreW = w; } }

float bodyHit(vec3 ro, vec3 rd, float H);

const vec2 NOHIT = vec2(1e9, -1e9);
const vec2 ALL = vec2(-1e9, 1e9);
vec2 hull(vec2 a, vec2 b) { return vec2(min(a.x, b.x), max(a.y, b.y)); }
vec2 raySphere(vec3 ro, vec3 rd, vec3 c, float R) {
    vec3 oc = ro - c;
    float b = dot(oc, rd), h = b * b - (dot(oc, oc) - R * R);
    if (h <= 0.0) return NOHIT;
    h = sqrt(h);
    return vec2(-b - h, -b + h);
}
vec2 rayCyl(vec3 ro, vec3 rd, float R, float y0, float y1) {
    float a = dot(rd.xz, rd.xz), b = dot(ro.xz, rd.xz), c = dot(ro.xz, ro.xz) - R * R;
    vec2 t = ALL;
    if (a > 1e-9) { float h = b * b - a * c; if (h <= 0.0) return NOHIT; h = sqrt(h); t = vec2((-b - h) / a, (-b + h) / a); }
    else if (c > 0.0) return NOHIT;
    if (abs(rd.y) > 1e-9) { float s0 = (y0 - ro.y) / rd.y, s1 = (y1 - ro.y) / rd.y; t = vec2(max(t.x, min(s0, s1)), min(t.y, max(s0, s1))); }
    else if (ro.y < y0 || ro.y > y1) return NOHIT;
    return t.x < t.y ? t : NOHIT;
}
vec2 rayBox(vec3 ro, vec3 rd, vec3 lo, vec3 hi) {
    vec3 inv = 1.0 / (rd + vec3(1e-9));
    vec3 a = (lo - ro) * inv, b = (hi - ro) * inv;
    vec3 mn = min(a, b), mx = max(a, b);
    float t0 = max(max(mn.x, mn.y), mn.z), t1 = min(min(mx.x, mx.y), mx.z);
    return t0 < t1 ? vec2(t0, t1) : NOHIT;
}

bool gCoreOnly = false;

#define FLOOR
#define SIZE uP.x
#define AGE uQ.x
#define SEED uQ.y
float ease(float x) { x = sat(x); return 1.0 - (1.0 - x) * (1.0 - x) * (1.0 - x); }

#if VARIANT == 0
#define STEPS 26
#define HAS_SETUP
#define HAS_BOUND
vec2 gRing[3];
void setup(vec3 ro, vec3 rd) {
    for (int k = 0; k < 3; k++) {
        float fk = float(k);
        float a = sat((AGE - fk * 0.14) / (1.0 - fk * 0.14));
        gRing[k] = vec2(SIZE * ease(a) * (1.0 - 0.12 * fk), (1.0 - a) * smoothstep(0.0, 0.06, a));
    }
}
vec2 bound(vec3 ro, vec3 rd) {
    float R = 0.0, f = 0.0;
    for (int k = 0; k < 3; k++) { R = max(R, gRing[k].x); f = max(f, gRing[k].y); }
    return f > 0.0 ? rayCyl(ro, rd, R + 0.36, -1.0, 0.39) : NOHIT;
}
void fx(vec3 p, inout vec3 emit, inout float smoke) {
    float r = length(p.xz);
    vec3 q = p - vec3(0.0, 0.03, 0.0);
    for (int k = 0; k < 3; k++) {
        float fk = float(k);
        float f = gRing[k].y;
        float d = length(vec2(r - gRing[k].x, q.y));
        vec3 c = mix(uC1, uC2, fk * 0.5);
        core(d + (1.0 - f) * 0.2, c, 0.012 * (1.0 - 0.25 * fk));
        emit += c * glowFall(d, 0.04, 0.36) * f * 4.0;
    }
}

#elif VARIANT == 1
#define STEPS 30
#define HAS_BOUND
vec2 bound(vec3 ro, vec3 rd) {
    float R = SIZE * ease(AGE * 1.15);
    float f = (1.0 - smoothstep(0.35, 1.0, AGE)) * smoothstep(0.0, 0.05, AGE);
    float hgt = 0.42 * SIZE * (1.0 - AGE * 0.6);
    return f > 0.0 ? rayCyl(ro, rd, R + 0.5, -1.0, max(max(0.53, hgt), 0.6)) : NOHIT;
}
void fx(vec3 p, inout vec3 emit, inout float smoke) {
    float R = SIZE * ease(AGE * 1.15);
    float f = (1.0 - smoothstep(0.35, 1.0, AGE)) * smoothstep(0.0, 0.05, AGE);
    float r = length(p.xz);
    float d = sdRing(p - vec3(0.0, 0.03, 0.0), R);
    core(d + (1.0 - f) * 0.2, uC1, 0.022);
    emit += uC1 * glowFall(d, 0.06, 0.5) * f * 3.2;
    float wall = abs(r - R);
    float hgt = 0.42 * SIZE * (1.0 - AGE * 0.6);
    emit += mix(uC1, uC2, sat(p.y / hgt)) * glowFall(wall, 0.02, 0.16) * smoothstep(hgt, 0.0, p.y) * f * 4.0;
    emit += uC2 * smoothstep(R, R * 0.2, r) * exp(-p.y * 9.0) * f * (1.0 - smoothstep(0.0, 0.4, AGE)) * 0.9;
}

#elif VARIANT == 2
#define STEPS 32
#define HAS_BOUND
vec2 bound(vec3 ro, vec3 rd) {
    float R = SIZE * 0.85 * ease(AGE * 1.1), tw = 0.16 + 0.34 * AGE;
    float f = (1.0 - smoothstep(0.3, 1.0, AGE)) * smoothstep(0.0, 0.06, AGE);
    return f > 0.0 ? rayCyl(ro, rd, R + 1.55 * tw, -1.0, 0.1 + 0.3 * AGE + 1.55 * tw) : NOHIT;
}
void fx(vec3 p, inout vec3 emit, inout float smoke) {
    float R = SIZE * 0.85 * ease(AGE * 1.1);
    float r = length(p.xz);
    float tube = length(vec2(r - R, p.y - (0.1 + 0.3 * AGE))) / (0.16 + 0.34 * AGE);
    if (tube >= 1.55) return;
    float n = fbm(vec3(p.x * 3.0, p.y * 3.6 - AGE * 1.2, p.z * 3.0) + SEED * 13.0);
    float f = (1.0 - smoothstep(0.3, 1.0, AGE)) * smoothstep(0.0, 0.06, AGE);
    float d = smoothstep(1.0, 0.25, tube + (n - 0.5) * 1.1) * f;
    smoke += d * 5.0;
    float lit = 0.55 + 0.45 * sat(p.y * 2.0 + n * 0.6);
    emit += mix(uC2, uC1, lit) * d * 2.6 * lit;
}

#elif VARIANT == 3
#define STEPS 34
#define HAS_SETUP
#define HAS_BOUND
vec3 gA[12], gB[12];
int gAct[12];
int gN;
float gF;
vec3 gC;
vec2 gSpan;
void setup(vec3 ro, vec3 rd) {
    float t = AGE * 1.1;
    gF = (1.0 - smoothstep(0.45, 1.0, AGE)) * smoothstep(0.0, 0.05, AGE);
    gC = mix(uC1, uC2, smoothstep(0.2, 0.9, AGE));
    gN = 0;
    gSpan = NOHIT;
    for (int k = 0; k < 12; k++) {
        float fk = float(k);
        float a = fk * TAU / 12.0 + hash11(fk + SEED * 30.0) * 0.5;
        float sp = (0.6 + 0.7 * hash11(fk * 3.1 + SEED * 11.0)) * SIZE * 1.6;
        float up = 2.6 + 1.6 * hash11(fk * 7.7 + SEED);
        vec3 dir = vec3(cos(a), 0.0, sin(a));
        vec3 a0 = dir * sp * t + vec3(0.0, up * t - 4.4 * t * t, 0.0);
        float tb = max(t - 0.08, 0.0);
        vec3 a1 = dir * sp * tb + vec3(0.0, up * tb - 4.4 * tb * tb, 0.0);
        a0.y = max(a0.y, 0.02); a1.y = max(a1.y, 0.02);
        gA[k] = a0; gB[k] = a1;
        vec3 m = (a0 + a1) * 0.5;
        float rr = length(a0 - a1) * 0.5 + 0.26;
        vec2 hit = raySphere(ro, rd, m, rr);
        if (hit.x < hit.y && gF > 0.0) { gAct[gN] = k; gN++; gSpan = hull(gSpan, hit); }
    }
    if (AGE < 0.2) gSpan = hull(gSpan, raySphere(ro, rd, vec3(0.0), 1.0));
}
vec2 bound(vec3 ro, vec3 rd) { return gSpan; }
void fx(vec3 p, inout vec3 emit, inout float smoke) {
    for (int j = 0; j < 12; j++) {
        if (j >= gN) break;
        int k = gAct[j];
        float d = sdSeg(p, gA[k], gB[k]);
        core(d + (1.0 - gF) * 0.2, gC, 0.012);
        emit += gC * glowFall(d, 0.03, 0.26) * gF * 3.6;
    }
    emit += mix(uC1, vec3(1.0), 0.5) * glowFall(length(p), 0.14, 1.0) * 5.0 * (1.0 - smoothstep(0.0, 0.2, AGE));
}

#elif VARIANT == 4
#define HAS_SURFACE
#define STEPS 1
void fx(vec3 p, inout vec3 emit, inout float smoke) {}
float lineD(vec2 p, vec2 a, vec2 b) { vec2 pa = p - a, ba = b - a; return length(pa - ba * clamp(dot(pa, ba) / dot(ba, ba), 0.0, 1.0)); }
vec4 surface(vec3 ro, vec3 rd, float tn, float tf) {
    if (rd.y > -1e-4) return vec4(0.0);
    float t = -(ro.y - 0.03) / rd.y;
    if (t < 0.0) return vec4(0.0);
    vec2 p = (ro + rd * t).xz;
    float grow = ease(AGE * 2.2);
    float R = SIZE * 0.9 * (0.55 + 0.45 * grow);
    float f = (1.0 - smoothstep(0.55, 1.0, AGE)) * smoothstep(0.0, 0.08, AGE);
    vec2 q = rot(AGE * 1.6 + SEED * 6.0) * p / R;
    float r = length(q), a = atan(q.y, q.x);
    float d = min(abs(r - 1.0), abs(r - 0.86));
    d = min(d, abs(r - 0.42));
    for (int k = 0; k < 6; k++) {
        float a0 = float(k) * TAU / 6.0, a1 = a0 + TAU / 3.0;
        d = min(d, lineD(q, vec2(cos(a0), sin(a0)) * 0.86, vec2(cos(a1), sin(a1)) * 0.86));
    }
    float seg = abs(fract(a / TAU * 24.0) - 0.5);
    float tick = max(abs(r - 0.93) - 0.035, seg - 0.06 / max(r, 0.2) * 0.25);
    d = min(d, max(tick, 0.0) + 0.004);
    float px = d * R;
    float line = 1.0 / (1.0 + pow(px / 0.012, 4.0));
    float halo = glowFall(px, 0.03, 0.3);
    float sweep = 0.6 + 0.4 * sin(a * 3.0 - AGE * 14.0);
    vec3 c = mix(uC1, uC2, sat(r));
    vec3 col = (mix(c, vec3(1.0), 0.5) * line + c * halo * 0.9) * f * sweep * step(r, 1.3);
    return vec4(col, 0.0);
}

#else
#define HAS_SURFACE
#define STEPS 1
void fx(vec3 p, inout vec3 emit, inout float smoke) {}
vec4 surface(vec3 ro, vec3 rd, float tn, float tf) {
    float R = SIZE * ease(AGE * 1.1);
    float f = (1.0 - smoothstep(0.3, 1.0, AGE)) * smoothstep(0.0, 0.05, AGE);
    float b = dot(ro, rd), c = dot(ro, ro) - R * R, disc = b * b - c;
    if (disc <= 0.0) return vec4(0.0);
    float sq = sqrt(disc);
    vec3 col = vec3(0.0);
    for (int i = 0; i < 2; i++) {
        float t = i == 0 ? -b - sq : -b + sq;
        if (t < 0.0) continue;
        vec3 p = ro + rd * t;
        if (p.y < 0.0) continue;
        vec3 n = p / R;
        float fres = pow(1.0 - abs(dot(n, rd)), 2.5);
        float band = pow(0.5 + 0.5 * sin(n.y * 9.0 - AGE * 16.0), 8.0);
        float foot = smoothstep(0.12, 0.0, n.y);
        col += (mix(uC1, uC2, n.y) * (fres * 0.9 + band * 0.25 + foot * 0.9) + vec3(1.0) * pow(fres, 4.0) * 0.4) * (i == 0 ? 1.0 : 0.5);
    }
    return vec4(col * f, 0.0);
}
#endif

#ifndef STEPS
#define STEPS 36
#endif

vec2 boxHit(vec3 ro, vec3 inv, vec3 c, vec3 h) {
    vec3 t0 = (c - h - ro) * inv, t1 = (c + h - ro) * inv;
    vec3 a = min(t0, t1), b = max(t0, t1);
    return vec2(max(max(a.x, a.y), a.z), min(min(b.x, b.y), b.z));
}
float bodyHit(vec3 ro, vec3 rd, float H) {
    vec3 inv = 1.0 / (rd + vec3(1e-6));
    float k = H / 1.8, t = 1e9;
    vec2 a = boxHit(ro, inv, vec3(0.0, 0.35, 0.0) * k, vec3(0.234, 0.35, 0.117) * k);
    if (a.y > max(a.x, 0.0)) t = min(t, max(a.x, 0.0));
    a = boxHit(ro, inv, vec3(0.0, 1.053, 0.0) * k, vec3(0.468, 0.353, 0.117) * k);
    if (a.y > max(a.x, 0.0)) t = min(t, max(a.x, 0.0));
    a = boxHit(ro, inv, vec3(0.0, 1.64, 0.0) * k, vec3(0.234, 0.234, 0.234) * k);
    if (a.y > max(a.x, 0.0)) t = min(t, max(a.x, 0.0));
    return t;
}

void main() {
    vec3 rdW = normalize(vPos);
    vec3 ro = vec3(dot(-uO, uR), dot(-uO, uU), dot(-uO, uF)) / uS;
    vec3 rd = normalize(vec3(dot(rdW, uR), dot(rdW, uU), dot(rdW, uF)));
    vec3 inv = 1.0 / (rd + vec3(1e-6));
    vec2 bh = boxHit(ro, inv, uBoxC, uBoxH);
    float tn = max(bh.x, 0.0), tf = bh.y;
    if (tf <= tn) discard;
    float tEntry = tn;
#ifdef FLOOR
    if (rd.y < 0.0) tf = min(tf, -ro.y / rd.y);
    else if (ro.y < 0.0) tn = max(tn, -ro.y / rd.y);
#endif
#ifdef BOUND_R
    {
        float R = BOUND_R;
        float a = dot(rd.xz, rd.xz), b = dot(ro.xz, rd.xz), c = dot(ro.xz, ro.xz) - R * R;
        float disc = b * b - a * c;
        if (disc <= 0.0 || a < 1e-7) { if (c > 0.0) discard; }
        else { float sq = sqrt(disc); tn = max(tn, (-b - sq) / a); tf = min(tf, (-b + sq) / a); }
    }
#endif
#ifdef BODY
    tf = min(tf, bodyHit(ro, rd, uP.x));
#endif
#ifdef BODY_IF
    if (BODY_IF) tf = min(tf, bodyHit(ro, rd, uP.x));
#endif
    if (tf <= tn) discard;

    float dt = (tf - tn) / float(STEPS);
#ifdef HAS_SETUP
    setup(ro, rd);
#endif
#ifdef HAS_BOUND
    {
        vec2 bb = bound(ro, rd);
        float mn = max(tn, bb.x), mf = min(tf, bb.y);
        if (mf > mn) {
            int need = int(ceil((mf - mn) / dt - 1e-3));
            int n = clamp(need, 1, STEPS);
            tn = mn; tf = mf; dt = (mf - mn) / float(n);
        } else {
#ifdef HAS_SURFACE
            tf = tn;
#else
            discard;
#endif
        }
    }
#endif
    int steps = tf > tn ? int((tf - tn) / dt + 0.5) : 0;
    float lod = uStepScale > 0.0 ? uStepScale : 1.0;
    int cap = clamp(int(float(STEPS) * lod + 0.5), 6, STEPS);
    if (steps > cap) { dt = (tf - tn) / float(cap); steps = cap; }
    float jit = hash12(gl_FragCoord.xy + fract(uTime) * 61.0);
    float t = tn + dt * jit;
    vec3 col = vec3(0.0);
    float T = 1.0, bestT = t, bestD = 1e9, bestW = 1.0;
    for (int i = 0; i < STEPS; i++) {
        if (i >= steps) break;
        vec3 emit = vec3(0.0); float smoke = 0.0;
        gCoreD = 1e9;
        fx(ro + rd * t, emit, smoke);
        if (gCoreD < bestD) { bestD = gCoreD; bestT = t; bestW = gCoreW; }
        col += T * emit * dt;
        T *= exp(-smoke * dt);
        t += dt;
    }
#ifndef SHARP_L
#define SHARP_L 1.0
#endif
    if (steps > 0 && bestD < 9.0 + SHARP_L * dt / bestW) {
        gCoreOnly = true;
        float lo = max(bestT - dt, tn), hi = min(bestT + dt, tf);
        vec3 e; float s;
        for (int i = 0; i < 5; i++) {
            float m1 = lo + (hi - lo) * 0.382, m2 = lo + (hi - lo) * 0.618;
            gCoreD = 1e9; fx(ro + rd * m1, e, s); float d1 = gCoreD;
            gCoreD = 1e9; fx(ro + rd * m2, e, s); float d2 = gCoreD;
            if (d1 < d2) hi = m2; else lo = m1;
        }
        gCoreD = 1e9; fx(ro + rd * (lo + hi) * 0.5, e, s);
        gCoreOnly = false;
        float k = gCoreD;
        float line = 1.0 / (1.0 + k * k * k * k);
        col += T * (mix(gCoreC, vec3(1.0), 0.5) * line + gCoreC * 0.8 / (1.0 + k * k) * max(1.0 - k / 9.0, 0.0));
    }
#ifdef HAS_SURFACE
    vec4 sf = surface(ro, rd, tn, tf);
    col += sf.rgb; T *= 1.0 - sf.a;
#endif
    col *= uOpacity;
    float alpha = (1.0 - T) * uOpacity;
    if (alpha < 0.003 && max(col.r, max(col.g, col.b)) < 0.003) discard;
    float mx = max(col.r, max(col.g, col.b));
    if (mx > 0.8) { float n = 0.8 + (1.0 - exp(-(mx - 0.8) * 2.5)) * 0.2; col = mix(col * (n / mx), vec3(n), sat((mx - 0.8) * 0.35)); }
    float dn = hash12(gl_FragCoord.xy * 1.37 + 7.0) - 0.5;
    col = max(col + dn / 255.0, 0.0);

    vec4 clip = uViewProj * vec4(rdW * (max(tEntry, 0.06) * uS), 1.0);
    vec4 clipP = uViewProj * vec4(vPos, 1.0);
    float nd = clip.z / clip.w, ndP = clipP.z / clipP.w;
    float za = ndP * 0.5 + 0.5, zb = ndP;
    float z = abs(za - gl_FragCoord.z) <= abs(zb - gl_FragCoord.z) ? nd * 0.5 + 0.5 : nd;
#ifndef EARLY_Z
    gl_FragDepth = clamp(z, 0.0, 1.0);
#endif
    fragColor = vec4(col, alpha);
}
