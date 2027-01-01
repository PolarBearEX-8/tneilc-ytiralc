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
#define BH uP.x
#define BW uP.y
#define AGE uQ.x
#define SEED uQ.y
#define HAS_SETUP
#define HAS_BOUND
float ease(float x) { x = sat(x); return 1.0 - (1.0 - x) * (1.0 - x) * (1.0 - x); }

#if VARIANT == 0
#define STEPS 18
vec3 soulPos(float a) {
    float up = ease(a * 0.95);
    float ang = a * 9.0 + SEED * 6.0;
    float rad = 0.34 * sin(sat(a) * PI) + 0.03;
    return vec3(cos(ang) * rad, BH * 0.55 + up * (BH * 0.6 + 2.2), sin(ang) * rad);
}
vec3 gTrail[8];
float gFade, gBodyK;
void setup(vec3 ro, vec3 rd) {
    gFade = smoothstep(0.0, 0.08, AGE) * smoothstep(1.0, 0.72, AGE);
    gBodyK = 1.0 - smoothstep(0.0, 0.35, AGE);
    gTrail[0] = soulPos(AGE);
    for (int i = 1; i <= 7; i++) gTrail[i] = soulPos(max(AGE - float(i) / 7.0 * 0.4, 0.0));
}
vec2 bound(vec3 ro, vec3 rd) {
    vec3 lo = gTrail[0], hi = gTrail[0];
    for (int i = 1; i <= 7; i++) { lo = min(lo, gTrail[i]); hi = max(hi, gTrail[i]); }
    vec2 t = gFade > 0.0 ? rayBox(ro, rd, lo - 1.0, hi + 1.0) : NOHIT;
    if (gBodyK > 0.0) t = hull(t, rayCyl(ro, rd, BW * 0.55, -1.0, BH * 1.05));
    return t;
}
void fx(vec3 p, inout vec3 emit, inout float smoke) {
    float dh = length(p - gTrail[0]);
    emit += mix(uC1, vec3(1.0), 0.55) * glowFall(dh, 0.1, 1.0) * 9.0 * gFade;
    float best = 1e9, bu = 0.0;
    for (int i = 1; i <= 7; i++) {
        float d = sdSeg(p, gTrail[i], gTrail[i - 1]);
        if (d < best) { best = d; bu = float(i) / 7.0; }
    }
    float body = smoothstep(BW * 0.55, 0.0, length(p.xz)) * smoothstep(BH * 1.05, BH * 0.2, p.y) * gBodyK;
    if (best >= 0.5 && body <= 0.0) return;
    float n = fbm(vec3(p.x * 5.0, p.y * 3.0 - uTime * 0.8, p.z * 5.0));
    float w = 0.07 + 0.16 * bu;
    float tr = glowFall(best, w * (0.6 + 0.8 * n), 0.5) * (1.0 - bu) * (1.0 - bu);
    emit += mix(uC1, uC2, bu) * tr * 5.0 * gFade;
    emit += uC2 * body * n * 2.2;
}

#elif VARIANT == 1
#define STEPS 20
float gR, gCool, gLife, gFlash, gRR, gRF, gGrow;
void setup(vec3 ro, vec3 rd) {
    gGrow = ease(AGE * 1.5);
    gR = 0.25 + 1.75 * gGrow;
    gCool = smoothstep(0.12, 0.8, AGE);
    gLife = 1.0 - smoothstep(0.55, 1.0, AGE);
    gFlash = 1.0 - smoothstep(0.0, 0.14, AGE);
    gRR = 3.0 * ease(AGE * 1.25);
    gRF = (1.0 - smoothstep(0.35, 0.85, AGE)) * smoothstep(0.0, 0.05, AGE);
}
vec2 bound(vec3 ro, vec3 rd) {
    float rs = gLife > 0.0 ? 1.6 * gR : 0.0;
    if (gFlash > 0.0) rs = max(rs, 2.6);
    vec2 t = rs > 0.0 ? raySphere(ro, rd, vec3(0.0, BH * 0.5, 0.0), rs) : NOHIT;
    if (gRF > 0.0) t = hull(t, rayCyl(ro, rd, gRR + 0.6, -1.0, 0.63));
    return t;
}
void fx(vec3 p, inout vec3 emit, inout float smoke) {
    vec3 c = vec3(0.0, BH * 0.5, 0.0);
    vec3 q = p - c;
    float r = length(q);
    if (!gCoreOnly) {
        float shell = r / gR;
        if (gLife > 0.0 && shell < 1.6) {
            float n = fbm(q * (2.6 / (0.6 + gGrow)) + vec3(0.0, -uTime * 0.6, SEED * 9.0));
            float dens = smoothstep(1.0, 0.55, shell + (n - 0.5) * (0.5 + 0.7 * gCool)) * smoothstep(0.42 * gCool, 0.42 * gCool + 0.3, shell + n * 0.35);
            float heat = dens * (1.0 - gCool) * (1.2 - shell);
            vec3 fire = mix(uC2, uC1, sat(heat * 1.6)) + vec3(1.0, 0.95, 0.8) * pow(sat(heat), 3.0) * 1.2;
            emit += fire * dens * (1.0 - gCool * 0.92) * 4.2 * gLife;
            smoke += dens * gCool * 3.0 * gLife;
            emit += uC2 * dens * gCool * 0.25 * gLife * (1.0 - shell);
        }
        emit += vec3(1.0, 0.95, 0.85) * glowFall(r, 0.3, 2.6) * 6.0 * gFlash;
    }
    float ring = sdRing(p - vec3(0.0, 0.03, 0.0), gRR);
    core(ring + (1.0 - gRF) * 0.3, uC1, 0.02);
    emit += uC1 * glowFall(ring, 0.07, 0.6) * 3.0 * gRF;
}

#elif VARIANT == 2
#define STEPS 20
#define SHARP_L 6.0
float boltX(float y, float s) { return (noise1(y * 1.3 + s) - 0.5) * 1.1 + (noise1(y * 4.1 + s * 2.0) - 0.5) * 0.34 + (noise1(y * 13.0 + s * 3.0) - 0.5) * 0.09; }
float gS, gOn, gFlick, gBy, gAf, gScR;
vec2 gBase, gCS;
void setup(vec3 ro, vec3 rd) {
    float strike = AGE < 0.22 ? 0.0 : 1.0;
    gS = SEED * 40.0 + strike * 7.0;
    float la = strike < 0.5 ? AGE / 0.22 : (AGE - 0.22) / 0.34;
    gOn = (1.0 - smoothstep(0.25, 1.0, la)) * step(AGE, 0.56);
    gFlick = 0.7 + 0.3 * step(0.5, fract(la * 7.0));
    gBy = 3.2 + 2.0 * hash11(gS);
    gBase = vec2(boltX(gBy, gS), boltX(gBy, gS + 31.0)) * smoothstep(0.0, 2.5, gBy);
    gCS = vec2(cos(gS), sin(gS));
    gAf = smoothstep(0.2, 0.3, AGE) * (1.0 - smoothstep(0.5, 1.0, AGE));
    gScR = 0.5 + 0.9 * ease(AGE);
}
vec2 bound(vec3 ro, vec3 rd) {
    if (gOn > 0.0) return ALL;
    if (gAf <= 0.0) return NOHIT;
    return hull(rayCyl(ro, rd, gScR + 0.5, -1.0, 0.53), rayCyl(ro, rd, 0.9, -1.0, 3.2));
}
void fx(vec3 p, inout vec3 emit, inout float smoke) {
    if (gOn > 0.01) {
        float sway = smoothstep(0.0, 2.5, p.y);
        vec2 off = vec2(boltX(p.y, gS), boltX(p.y, gS + 31.0)) * sway;
        float d = length(p.xz - off);
        core(d + (1.0 - gOn) * 0.4, mix(uC1, vec3(1.0), 0.6), 0.03);
        if (!gCoreOnly) emit += mix(uC1, uC2, 0.35) * glowFall(d, 0.09, 1.3) * 5.5 * gOn * gFlick;
        if (p.y < gBy && p.y > gBy - 2.4) {
            float t = sat((gBy - p.y) / 2.4);
            vec2 bo = gBase + gCS * t * 1.5 + vec2(boltX(p.y * 2.0, gS + 5.0), boltX(p.y * 2.0, gS + 9.0)) * 0.3 * t;
            float db = length(p.xz - bo);
            core(db + (1.0 - gOn) * 0.4 + t * 0.02, uC1, 0.018 * (1.0 - t * 0.6));
            if (!gCoreOnly) emit += uC2 * glowFall(db, 0.05, 0.6) * 2.4 * gOn * (1.0 - t);
        }
    }
    if (gCoreOnly) return;
    float r = length(p);
    emit += mix(uC1, vec3(1.0), 0.5) * glowFall(r, 0.35, 2.2) * 5.0 * gOn;
    if (gAf > 0.0) {
        float scorch = sdRing(p - vec3(0.0, 0.03, 0.0), gScR);
        emit += uC2 * glowFall(scorch, 0.06, 0.5) * 2.0 * gAf;
        float rx = length(p.xz);
        if (rx < 0.9) {
            float n = fbm(vec3(p.x * 3.0, p.y * 2.0 - uTime * 0.7, p.z * 3.0));
            emit += uC2 * smoothstep(0.9, 0.1, rx) * exp(-p.y * 2.2) * n * 0.9 * gAf;
        }
    }
}

#elif VARIANT == 3
#define STEPS 22
float gOpen, gR, gPop, gRing;
void setup(vec3 ro, vec3 rd) {
    gOpen = ease(AGE * 4.0) * (1.0 - smoothstep(0.86, 0.93, AGE));
    gR = 0.34 * gOpen;
    gPop = smoothstep(0.86, 0.9, AGE) * (1.0 - smoothstep(0.9, 1.0, AGE));
    gRing = 2.0 * smoothstep(0.88, 1.0, AGE);
}
vec2 bound(vec3 ro, vec3 rd) {
    float rs = gOpen > 0.0 ? 1.95 : 0.0;
    if (gPop > 0.0) rs = max(rs, gRing + 0.4);
    return rs > 0.0 ? raySphere(ro, rd, vec3(0.0, BH * 0.55, 0.0), rs) : NOHIT;
}
void fx(vec3 p, inout vec3 emit, inout float smoke) {
    vec3 c = vec3(0.0, BH * 0.55, 0.0);
    float R = gR, open = gOpen;
    vec3 q = p - c;
    q.xy = rot(0.42) * q.xy;
    q.yz = rot(0.2) * q.yz;
    float r = length(q), rc = length(q.xz);
    smoke += smoothstep(R, R * 0.82, r) * 60.0;
    float band = smoothstep(R * 1.05, R * 1.45, rc) * smoothstep(R * 4.6, R * 1.6, rc);
    float thin = exp(-abs(q.y) * (26.0 - 14.0 * sat(rc / (R * 4.6 + 1e-3))));
    float bt = band * thin * open;
    if (bt > 2e-6) {
        float ang = atan(q.z, q.x);
        float sw = fbm(vec3(ang * 2.0 + rc * 7.0 - uTime * (3.5 - rc), rc * 9.0, uTime * 0.2 + SEED));
        float sw2 = vnoise(vec3(cos(ang) * 3.0, sin(ang) * 3.0, rc * 16.0 - uTime * 2.0));
        float d = bt * (0.35 + 0.9 * sw * sw2 * 2.0);
        vec3 dc = mix(uC1, uC2, smoothstep(R * 1.4, R * 4.2, rc)) + vec3(1.0) * smoothstep(R * 1.9, R * 1.1, rc) * 0.6;
        emit += dc * d * 5.0;
    }
    float rim = abs(r - R * 1.08);
    emit += mix(uC1, vec3(1.0), 0.5) * glowFall(rim, 0.012, 0.16) * 5.0 * open * step(R * 0.9, r);
    float mm = smoothstep(1.9, R, r) * open * smoothstep(R, R * 1.6, r);
    if (mm > 0.0) {
        float inx = fbm(vec3(q.x * 2.2, q.y * 2.2, q.z * 2.2) + normalize(q + 1e-3) * uTime * 1.6);
        emit += uC2 * smoothstep(0.55, 0.85, inx) * 0.55 * mm;
    }
    if (gPop > 0.0) {
        emit += vec3(1.0) * glowFall(r, 0.2, 2.0) * 10.0 * gPop;
        float ring = abs(r - gRing);
        emit += uC1 * glowFall(ring, 0.04, 0.4) * 3.0 * gPop * exp(-abs(q.y) * 6.0);
    }
}

#else
#define STEPS 18
float gInOut, gW, gTop;
vec3 gRing[3];
void setup(vec3 ro, vec3 rd) {
    float inn = smoothstep(0.0, 0.1, AGE), out_ = 1.0 - smoothstep(0.7, 1.0, AGE);
    gInOut = inn * out_;
    gW = (BW * 0.5 + 0.12) * (0.6 + 0.4 * inn) * (0.35 + 0.65 * out_);
    gTop = 8.5 * ease(AGE * 2.2);
    for (int k = 0; k < 3; k++) {
        float u = fract(AGE * 1.6 + float(k) / 3.0);
        gRing[k] = vec3(u * 3.4 * BH / 1.8, (BW * 0.5 + 0.28) * (1.0 + 0.5 * u), sin(u * PI) * gInOut);
    }
}
vec2 bound(vec3 ro, vec3 rd) {
    if (gInOut <= 0.0) return NOHIT;
    float R = max(max(gW * 3.4, (BW * 0.5 + 0.28) * 1.5 + 0.4), BW * 0.5 + 0.9);
    return rayCyl(ro, rd, R, -1.0, max(gTop, 3.4 * BH / 1.8 + 0.4));
}
void fx(vec3 p, inout vec3 emit, inout float smoke) {
    float r = length(p.xz);
    float w = gW, top = gTop;
    float beam = glowFall(r, w * 0.5, w * 3.2) * smoothstep(top, top - 1.5, p.y);
    if (beam > 0.0 && !gCoreOnly) {
        float n = vnoise(vec3(p.x * 6.0, p.y * 0.9 - uTime * 4.0, p.z * 6.0));
        emit += (mix(uC1, uC2, sat(p.y / 8.0)) * (0.6 + 0.6 * n) + vec3(1.0) * glowFall(r, w * 0.2, w * 1.2) * 0.9) * beam * 1.5 * gInOut;
    }
    for (int k = 0; k < 3; k++) {
        float d = sdRing(p - vec3(0.0, gRing[k].x, 0.0), gRing[k].y);
        float f = gRing[k].z;
        core(d + (1.0 - f) * 0.3, uC1, 0.014);
        emit += uC1 * glowFall(d, 0.04, 0.4) * 2.2 * f;
    }
    if (gCoreOnly) return;
    float spk = smoothstep(w * 3.4, w, r) * smoothstep(top, top - 2.0, p.y);
    if (spk > 0.0) {
        vec3 g = vec3(p.x * 3.6, p.y * 1.6 - uTime * 2.6, p.z * 3.6);
        vec3 id = floor(g), f3 = fract(g) - 0.5, o = hash33(id) - 0.5;
        float sp = step(0.7, hash13(id + 2.2)) * spk;
        emit += mix(uC1, vec3(1.0), 0.6) * sp * glowFall(length(f3 - o * 0.7), 0.03, 0.3) * 14.0 * gInOut;
    }
    float gr = sdRing(p - vec3(0.0, 0.03, 0.0), (BW * 0.5 + 0.45));
    emit += uC2 * glowFall(gr, 0.05, 0.45) * 1.6 * gInOut;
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
