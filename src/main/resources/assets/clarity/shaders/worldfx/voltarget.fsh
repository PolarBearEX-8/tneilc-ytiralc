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

#define BH uP.x
#define BW uP.y
#define RAD (BW * 0.5 + 0.22)
#define BODY_IF (uP.z > 0.5)

#if VARIANT == 0
#define STEPS 30
#define HAS_BOUND
vec2 bound(vec3 ro, vec3 rd) {
    float y = BH * (0.5 - 0.5 * cos(uTime * 1.7));
    return rayCyl(ro, rd, RAD + 0.45, y - 0.6, y + 0.6);
}
void fx(vec3 p, inout vec3 emit, inout float smoke) {
    float ph = uTime * 1.7;
    float y = BH * (0.5 - 0.5 * cos(ph));
    float vel = sin(ph);
    float d = sdRing(p - vec3(0.0, y, 0.0), RAD);
    vec3 c = mix(uC1, vec3(1.0), uQ.x * 0.7);
    core(d, c, 0.016 + 0.01 * uQ.x);
    emit += c * glowFall(d, 0.04, 0.45) * (2.6 + 3.0 * uQ.x);
    float back = (y - p.y) * sign(vel);
    float wall = abs(length(p.xz) - RAD);
    float tail = smoothstep(0.55 * abs(vel) + 0.02, 0.0, back) * step(0.0, back);
    emit += mix(uC2, uC1, tail) * glowFall(wall, 0.012, 0.1) * tail * tail * 5.0;
}

#elif VARIANT == 1
#define STEPS 34
#define HAS_BOUND
vec2 bound(vec3 ro, vec3 rd) { return rayCyl(ro, rd, RAD + 0.36, -0.02, BH + 0.12); }
void fx(vec3 p, inout vec3 emit, inout float smoke) {
    float r = length(p.xz);
    if (abs(r - RAD) > 0.36) return;
    float th = atan(p.z, p.x);
    float inY = smoothstep(-0.02, 0.1, p.y) * smoothstep(BH + 0.12, BH - 0.05, p.y);
    for (int k = 0; k < 2; k++) {
        float a0 = p.y * 3.4 / (BH / 1.8) - uTime * 2.4 + float(k) * PI;
        float da = th - a0; da -= TAU * floor(da / TAU + 0.5);
        float d = length(vec2(r - RAD, r * da * 0.72));
        vec3 c = mix(k == 0 ? uC1 : uC2, vec3(1.0), uQ.x * 0.7);
        float pulse = 0.65 + 0.35 * sin(p.y * 5.0 - uTime * 6.0 + float(k) * 2.0);
        core(d + (1.0 - inY) * 0.3, c, 0.014);
        emit += c * glowFall(d, 0.035, 0.36) * inY * (2.4 * pulse + 3.0 * uQ.x);
    }
}

#elif VARIANT == 2
#define STEPS 34
#define HAS_SETUP
#define HAS_BOUND
vec3 gHead[3], gCol[3];
float gHeadA[3];
void setup(vec3 ro, vec3 rd) {
    float R = RAD + 0.06;
    for (int k = 0; k < 3; k++) {
        float fk = float(k);
        float head = uTime * 3.3 + fk * TAU / 3.0;
        gHeadA[k] = head;
        gHead[k] = vec3(cos(head) * R, BH * (0.5 + 0.32 * sin(head * 0.9 + fk * 2.1)), sin(head) * R);
        gCol[k] = mix(mix(uC1, uC2, fk * 0.5), vec3(1.0), uQ.x * 0.7);
    }
}
vec2 bound(vec3 ro, vec3 rd) { return rayCyl(ro, rd, RAD + 0.06 + 0.45, BH * 0.18 - 0.45, BH * 0.82 + 0.45); }
void fx(vec3 p, inout vec3 emit, inout float smoke) {
    float r = length(p.xz);
    float R = RAD + 0.06;
    if (abs(r - R) > 0.45) return;
    float th = atan(p.z, p.x);
    for (int k = 0; k < 3; k++) {
        float fk = float(k);
        float head = gHeadA[k];
        float da = mod(head - th, TAU);
        float u = da / 2.4;
        vec3 c = gCol[k];
        if (u < 1.0) {
            float ya = BH * (0.5 + 0.32 * sin((head - da) * 0.9 + fk * 2.1));
            float d = length(vec2(r - R, p.y - ya));
            float f = (1.0 - u) * (1.0 - u);
            emit += c * glowFall(d, 0.05 * (1.0 - u * 0.6), 0.34) * f * 4.2;
            core(d + u * 0.05, c, 0.022 * (1.0 - u));
        }
        emit += mix(c, vec3(1.0), 0.65) * glowFall(length(p - gHead[k]), 0.06, 0.45) * (10.0 + 8.0 * uQ.x);
    }
}

#elif VARIANT == 3
#define STEPS 34
#define HAS_SETUP
#define HAS_BOUND
mat2 gA[3], gB[3];
vec3 gCol[3];
float gR;
void setup(vec3 ro, vec3 rd) {
    gR = max(BH * 0.5, BW * 0.5) + 0.2;
    for (int k = 0; k < 3; k++) {
        float fk = float(k);
        gA[k] = rot(uTime * (0.9 + 0.3 * fk) + fk * 2.0);
        gB[k] = rot(1.05 * (fk - 1.0) + 0.5 * sin(uTime * 0.6 + fk));
        gCol[k] = mix(mix(uC1, uC2, fk * 0.5), vec3(1.0), uQ.x * 0.7);
    }
}
vec2 bound(vec3 ro, vec3 rd) { return raySphere(ro, rd, vec3(0.0, BH * 0.5, 0.0), gR + 0.3); }
void fx(vec3 p, inout vec3 emit, inout float smoke) {
    vec3 c0 = vec3(0.0, BH * 0.5, 0.0);
    vec3 q0 = p - c0;
    float l = length(q0);
    if (l > gR + 0.3 || l < gR * 0.86 - 0.3) return;
    for (int k = 0; k < 3; k++) {
        float fk = float(k);
        vec3 q = q0;
        q.xz = gA[k] * q.xz;
        q.xy = gB[k] * q.xy;
        float d = sdRing(q, gR * (1.0 - 0.07 * fk));
        core(d, gCol[k], 0.012);
        emit += gCol[k] * glowFall(d, 0.03, 0.3) * (1.8 + 3.0 * uQ.x);
    }
}

#else
#define STEPS 32
#define HAS_SETUP
#define HAS_BOUND
mat2 gSpin;
float gGR, gDY;
void setup(vec3 ro, vec3 rd) {
    gSpin = rot(uTime * 1.5);
    gGR = RAD + 0.1 * sin(uTime * 2.2);
    gDY = BH + 0.45 + 0.05 * sin(uTime * 2.0);
}
vec2 bound(vec3 ro, vec3 rd) {
    return hull(rayCyl(ro, rd, 0.63, -0.3, BH + 6.5), rayCyl(ro, rd, RAD + 0.51, -0.3, 0.45));
}
void fx(vec3 p, inout vec3 emit, inout float smoke) {
    float r = length(p.xz);
    vec3 c = mix(uC1, vec3(1.0), uQ.x * 0.7);
    float up = smoothstep(BH + 6.4, BH + 1.0, p.y) * smoothstep(BH + 0.25, BH + 0.9, p.y);
    if (up > 0.0 && r < 0.34 && !gCoreOnly) {
        float n = vnoise(vec3(p.x * 8.0, p.y * 1.2 - uTime * 5.0, p.z * 8.0));
        emit += mix(c, uC2, sat((p.y - BH) / 6.0)) * glowFall(r, 0.03, 0.34) * up * (2.0 + 2.0 * n);
    }
    core(r + (1.0 - up) * 0.4, c, 0.012);
    float gr = sdRing(p - vec3(0.0, 0.03, 0.0), gGR);
    core(gr, c, 0.014);
    emit += c * glowFall(gr, 0.04, 0.4) * (2.2 + 3.0 * uQ.x);
    vec3 q = p - vec3(0.0, gDY, 0.0);
    q.xz = gSpin * q.xz;
    float oct = (abs(q.x) + abs(q.y) * 0.7 + abs(q.z) - 0.11) * 0.577;
    emit += mix(c, vec3(1.0), 0.5) * glowFall(max(oct, 0.0), 0.02, 0.3) * 9.0;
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
