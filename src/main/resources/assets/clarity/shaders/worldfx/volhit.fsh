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

uniform vec4 uBody[18];
uniform vec3 uBMin;
uniform vec3 uBMax;
uniform vec3 uHit0;
#define BH uP.x
#define BW uP.y
#define AGE uQ.x
#define SEED uQ.y
#define POSED (uP.w > 1.5)
#define HAS_SETUP
#define HAS_BOUND
float ease(float x) { x = sat(x); return 1.0 - (1.0 - x) * (1.0 - x) * (1.0 - x); }

float sdBox(vec3 p, vec3 b) { vec3 q = abs(p) - b; return length(max(q, 0.0)) + min(max(q.x, max(q.y, q.z)), 0.0); }
vec3 boxLocal(int i, vec3 p, out vec3 h) {
    vec4 a = uBody[i * 3], b = uBody[i * 3 + 1], c = uBody[i * 3 + 2];
    h = vec3(a.w, b.w, c.w);
    vec3 q = p - a.xyz;
    return vec3(dot(q, b.xyz), dot(q, c.xyz), dot(q, cross(b.xyz, c.xyz)));
}
float sdBody(vec3 p) {
    if (POSED) {
        float d = 1e9;
        for (int i = 0; i < 6; i++) { vec3 h; vec3 q = boxLocal(i, p, h); d = min(d, sdBox(q, h)); }
        return d;
    }
    if (uP.w > 0.5) {
        float k = BH / 1.8;
        float d = sdBox(p - vec3(0.0, 0.35, 0.0) * k, vec3(0.234, 0.35, 0.117) * k);
        d = min(d, sdBox(p - vec3(0.0, 1.053, 0.0) * k, vec3(0.468, 0.353, 0.117) * k));
        return min(d, sdBox(p - vec3(0.0, 1.64, 0.0) * k, vec3(0.234) * k));
    }
    float rr = min(0.12, BW * 0.2);
    return sdBox(p - vec3(0.0, BH * 0.5, 0.0), vec3(BW * 0.5, BH * 0.5, BW * 0.5) - rr) - rr;
}

vec3 gDir;
vec3 gHit;
float gFade;
void findHit() {
    gDir = normalize(vec3(uQ.z, 0.0, uQ.w) + vec3(1e-5, 0.0, 0.0));
    vec3 p = uHit0 - gDir * (BW * 0.5 + 0.6);
    for (int i = 0; i < 10; i++) { float d = sdBody(p); if (d < 0.004) break; p += gDir * d; }
    gHit = p;
}
vec2 bodyBound(vec3 ro, vec3 rd, float grow) {
    if (POSED) return rayBox(ro, rd, uBMin - 0.25 - grow, uBMax + 0.25 + grow);
    return rayBox(ro, rd, vec3(-BW * 0.5 - 0.25 - grow, -0.05, -BW * 0.5 - 0.25 - grow), vec3(BW * 0.5 + 0.25 + grow, BH + 0.1 + grow, BW * 0.5 + 0.25 + grow));
}
float skin(vec3 p) {
    float d = sdBody(p);
    return d > 0.0 ? glowFall(d, 0.012, 0.11) : 0.55 * glowFall(-d, 0.03, 0.12);
}

float hitBody(vec3 ro, vec3 rd, out vec3 n, out float edge) {
    float best = 1e9; n = vec3(0.0, 1.0, 0.0); edge = 1.0;
    if (POSED) {
        for (int i = 0; i < 6; i++) {
            vec4 A = uBody[i * 3], B = uBody[i * 3 + 1], C = uBody[i * 3 + 2];
            vec3 ax = B.xyz, ay = C.xyz, az = cross(ax, ay), h = vec3(A.w, B.w, C.w);
            vec3 o = ro - A.xyz;
            vec3 lo = vec3(dot(o, ax), dot(o, ay), dot(o, az)), ld = vec3(dot(rd, ax), dot(rd, ay), dot(rd, az));
            vec3 li = 1.0 / (ld + vec3(1e-7));
            vec3 t0 = (-h - lo) * li, t1 = (h - lo) * li;
            vec3 mn = min(t0, t1), mx = max(t0, t1);
            float tn = max(max(mn.x, mn.y), mn.z), tf = min(min(mx.x, mx.y), mx.z);
            if (tn < tf && tn > 0.0 && tn < best) {
                best = tn;
                vec3 q = lo + ld * tn;
                vec3 e = h - abs(q);
                if (mn.x >= mn.y && mn.x >= mn.z) { n = -sign(ld.x) * ax; edge = min(e.y, e.z); }
                else if (mn.y >= mn.z)            { n = -sign(ld.y) * ay; edge = min(e.x, e.z); }
                else                              { n = -sign(ld.z) * az; edge = min(e.x, e.y); }
            }
        }
        return best;
    }
    vec3 inv = 1.0 / (rd + vec3(1e-7));
    for (int i = 0; i < 3; i++) {
        vec3 c, h;
        if (uP.w > 0.5) {
            float k = BH / 1.8;
            if (i == 0) { c = vec3(0.0, 0.35, 0.0) * k; h = vec3(0.234, 0.35, 0.117) * k; }
            else if (i == 1) { c = vec3(0.0, 1.053, 0.0) * k; h = vec3(0.468, 0.353, 0.117) * k; }
            else { c = vec3(0.0, 1.64, 0.0) * k; h = vec3(0.234) * k; }
        } else {
            if (i > 0) break;
            c = vec3(0.0, BH * 0.5, 0.0); h = vec3(BW * 0.5, BH * 0.5, BW * 0.5);
        }
        vec3 t0 = (c - h - ro) * inv, t1 = (c + h - ro) * inv;
        vec3 mn = min(t0, t1), mx = max(t0, t1);
        float tn = max(max(mn.x, mn.y), mn.z), tf = min(min(mx.x, mx.y), mx.z);
        if (tn < tf && tn > 0.0 && tn < best) {
            best = tn;
            vec3 q = ro + rd * tn - c;
            vec3 e = h - abs(q);
            if (mn.x >= mn.y && mn.x >= mn.z) { n = vec3(-sign(rd.x), 0.0, 0.0); edge = min(e.y, e.z); }
            else if (mn.y >= mn.z)            { n = vec3(0.0, -sign(rd.y), 0.0); edge = min(e.x, e.z); }
            else                              { n = vec3(0.0, 0.0, -sign(rd.z)); edge = min(e.x, e.y); }
        }
    }
    return best;
}

#if VARIANT == 0
#define STEPS 1
#define HAS_SURFACE
float gR;
void setup(vec3 ro, vec3 rd) {
    findHit();
    float a = sat(AGE / 0.8);
    gR = 0.04 + (BH * 0.8 + 0.2) * (1.0 - (1.0 - a) * (1.0 - a));
    gFade = smoothstep(0.0, 0.05, AGE) * (1.0 - smoothstep(0.55, 1.0, AGE));
}
vec2 bound(vec3 ro, vec3 rd) { return gFade > 0.0 ? bodyBound(ro, rd, 0.1) : NOHIT; }
void fx(vec3 p, inout vec3 emit, inout float smoke) {}
vec4 surface(vec3 ro, vec3 rd, float tn, float tf) {
    vec3 n; float edge;
    float t = hitBody(ro, rd, n, edge);
    vec3 col = vec3(0.0);
    if (t < 1e8) {
        vec3 p = ro + rd * t;
        float d = length(p - gHit);
        float band = glowFall(abs(d - gR), 0.018, 0.12);
        float passed = smoothstep(gR, 0.0, d) * 0.18;
        float rim = glowFall(edge, 0.006, 0.05) * smoothstep(gR + 0.05, gR - 0.1, d);
        vec3 c = mix(mix(uC1, vec3(1.0), 0.4 * band), uC2, sat(d / (BH * 0.9)) * 0.6);
        col += c * (band * 1.8 + passed + rim * 0.6) * gFade;
    }
    vec3 oc = ro - gHit;
    float tc = max(-dot(oc, rd), 0.0);
    col += mix(uC1, vec3(1.0), 0.6) * glowFall(length(oc + rd * tc), 0.04, 0.3) * 1.4 * (1.0 - smoothstep(0.0, 0.18, AGE));
    return vec4(col, 0.0);
}

#elif VARIANT == 1
#define STEPS 1
#define HAS_SURFACE
void setup(vec3 ro, vec3 rd) {
    findHit();
    gFade = smoothstep(0.0, 0.04, AGE) * pow(1.0 - AGE, 2.2);
}
vec2 bound(vec3 ro, vec3 rd) { return gFade > 0.0 ? bodyBound(ro, rd, 0.1) : NOHIT; }
float hitSide(vec3 p) {
    vec3 mid = POSED ? uBody[3].xyz : vec3(0.0, gHit.y, 0.0);
    return 0.3 + 0.7 * smoothstep(-0.3, 0.9, dot(normalize(p - mid + 1e-4), -gDir));
}
void fx(vec3 p, inout vec3 emit, inout float smoke) {}
vec4 surface(vec3 ro, vec3 rd, float tn, float tf) {
    vec3 n; float edge;
    float t = hitBody(ro, rd, n, edge);
    if (t > 1e8) return vec4(0.0);
    vec3 p = ro + rd * t;
    float side = hitSide(p);
    float line = glowFall(edge, 0.014, 0.1);
    vec3 c = mix(uC2, mix(uC1, vec3(1.0), 0.35), side);
    return vec4(c * (line * 2.6 + 0.08) * side * gFade, 0.0);
}

#elif VARIANT == 2
#define STEPS 30
float gR;
void setup(vec3 ro, vec3 rd) {
    findHit();
    gR = 0.1 + 0.85 * ease(AGE * 1.25);
    gFade = smoothstep(0.0, 0.04, AGE) * (1.0 - smoothstep(0.35, 1.0, AGE));
}
vec2 bound(vec3 ro, vec3 rd) { return gFade > 0.0 ? raySphere(ro, rd, gHit - gDir * 0.06, gR + 0.32) : NOHIT; }
void fx(vec3 p, inout vec3 emit, inout float smoke) {
    vec3 q = p - (gHit - gDir * 0.06);
    float along = dot(q, gDir);
    float radial = length(q - gDir * along);
    float d = length(vec2(radial - gR, along));
    vec3 c = mix(uC1, vec3(1.0), 0.25);
    core(d + (1.0 - gFade) * 0.3, c, 0.011);
    emit += mix(uC1, uC2, sat(gR - 0.2)) * glowFall(d, 0.035, 0.3) * 2.6 * gFade;
    emit += mix(uC1, vec3(1.0), 0.6) * glowFall(length(q), 0.06, 0.45) * 3.5 * (1.0 - smoothstep(0.0, 0.22, AGE));
}

#elif VARIANT == 3
#define STEPS 32
vec3 gA[10], gB[10];
int gAct[10];
int gN;
vec2 gSpan;
void setup(vec3 ro, vec3 rd) {
    findHit();
    gFade = smoothstep(0.0, 0.03, AGE) * (1.0 - smoothstep(0.45, 1.0, AGE));
    vec3 out_ = -gDir;
    vec3 side = normalize(cross(out_, vec3(0.0, 1.0, 0.0)) + 1e-5);
    float t = AGE * 0.6;
    gN = 0; gSpan = NOHIT;
    for (int k = 0; k < 10; k++) {
        float fk = float(k);
        float a = (hash11(fk * 3.7 + SEED * 17.0) - 0.5) * 2.4, e = hash11(fk * 9.1 + SEED * 5.0) * 1.1 - 0.2;
        vec3 dir = normalize(out_ + side * a + vec3(0.0, e, 0.0));
        float sp = 2.2 + 2.8 * hash11(fk * 1.3 + SEED);
        float drag = 3.0;
        float s0 = (1.0 - exp(-drag * t)) / drag, t1 = max(t - 0.08, 0.0), s1 = (1.0 - exp(-drag * t1)) / drag;
        vec3 a0 = gHit + dir * sp * s0 - vec3(0.0, 4.0 * t * t, 0.0);
        vec3 a1 = gHit + dir * sp * s1 - vec3(0.0, 4.0 * t1 * t1, 0.0);
        gA[k] = a0; gB[k] = a1;
        vec2 hit = raySphere(ro, rd, (a0 + a1) * 0.5, length(a0 - a1) * 0.5 + 0.2);
        if (hit.x < hit.y && gFade > 0.0) { gAct[gN] = k; gN++; gSpan = hull(gSpan, hit); }
    }
    if (AGE < 0.2) gSpan = hull(gSpan, raySphere(ro, rd, gHit, 0.5));
}
vec2 bound(vec3 ro, vec3 rd) { return gSpan; }
void fx(vec3 p, inout vec3 emit, inout float smoke) {
    vec3 hot = mix(vec3(1.0, 0.95, 0.8), mix(uC2, uC1, smoothstep(0.2, 0.8, AGE)), smoothstep(0.0, 0.5, AGE));
    for (int j = 0; j < 10; j++) {
        if (j >= gN) break;
        int k = gAct[j];
        float d = sdSeg(p, gA[k], gB[k]);
        core(d + (1.0 - gFade) * 0.2, hot, 0.012);
        emit += hot * glowFall(d, 0.03, 0.22) * gFade * 5.0;
    }
    emit += mix(uC1, vec3(1.0), 0.7) * glowFall(length(p - gHit), 0.05, 0.5) * 4.0 * (1.0 - smoothstep(0.0, 0.2, AGE));
}

#else
#define STEPS 30
vec3 gU, gV, gC;
float gR, gHead;
const float LIM = 0.8;
void setup(vec3 ro, vec3 rd) {
    findHit();
    gFade = 1.0 - smoothstep(0.35, 1.0, AGE);
    vec3 side = normalize(cross(gDir, vec3(0.0, 1.0, 0.0)) + 1e-5);
    vec3 up = cross(side, gDir);
    float tilt = (hash11(SEED * 7.0) - 0.5) * 1.3 + (hash11(SEED * 3.1) > 0.5 ? 0.6 : -0.6);
    gU = side * cos(tilt) + up * sin(tilt);
    gV = -side * sin(tilt) + up * cos(tilt);
    gR = 0.75 * BH / 1.8 + 0.2;
    gC = gHit - gDir * 0.1 - gV * gR;
    gHead = -LIM + 2.0 * LIM * ease(AGE * 3.2);
}
vec2 bound(vec3 ro, vec3 rd) { return gFade > 0.0 ? raySphere(ro, rd, gC, gR + 0.3) : NOHIT; }
void fx(vec3 p, inout vec3 emit, inout float smoke) {
    vec3 q = p - gC;
    float x = dot(q, gU), y = dot(q, gV), z = dot(q, gDir);
    float ang = atan(x, y);
    if (abs(ang) > LIM + 0.05 || y < 0.0) return;
    float taper = sat(1.0 - (ang / LIM) * (ang / LIM));
    float drawn = smoothstep(gHead + 0.04, gHead - 0.04, ang);
    float w = taper * drawn * gFade;
    float d = length(vec2(length(vec2(x, y)) - gR, z));
    vec3 c = mix(mix(uC1, vec3(1.0), 0.55), uC2, 1.0 - taper);
    core(d + (1.0 - w) * 0.25, c, 0.006 + 0.02 * taper);
    emit += c * glowFall(d, 0.035, 0.24) * w * 3.2;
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
