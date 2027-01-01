#version 330 core
#ifndef VARIANT
#define VARIANT 0
#endif

in vec3 vPos;
out vec4 fragColor;

uniform mat4  uViewProj;
uniform vec3  uO, uR, uU, uF, uEye;
uniform float uS;
uniform vec3  uBoxC, uBoxH;
uniform float uTime;
uniform vec3  uC1, uC2;
uniform vec4  uP;
uniform vec4  uQ;
uniform vec3  uSun;
uniform float uDay;
uniform float uOpacity;

const float PI = 3.14159265, TAU = 6.2831853;

mat2 rot(float a) { float c = cos(a), s = sin(a); return mat2(c, -s, s, c); }
float sat(float x) { return clamp(x, 0.0, 1.0); }
float hash11(float p) { p = fract(p * 0.1031); p *= p + 33.33; p *= p + p; return fract(p); }

float sdSphere(vec3 p, float r) { return length(p) - r; }
float sdBox(vec3 p, vec3 b) { vec3 q = abs(p) - b; return length(max(q, 0.0)) + min(max(q.x, max(q.y, q.z)), 0.0); }
float sdRoundBox(vec3 p, vec3 b, float r) { return sdBox(p, b - r) - r; }
float sdBox2(vec2 p, vec2 b) { vec2 q = abs(p) - b; return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0); }
float sdTorusXZ(vec3 p, float R, float r) { return length(vec2(length(p.xz) - R, p.y)) - r; }
float sdTorusXY(vec3 p, float R, float r) { return length(vec2(length(p.xy) - R, p.z)) - r; }
float sdTorusYZ(vec3 p, float R, float r) { return length(vec2(length(p.yz) - R, p.x)) - r; }
float sdCylY(vec3 p, float h, float r) { vec2 d = abs(vec2(length(p.xz), p.y)) - vec2(r, h); return min(max(d.x, d.y), 0.0) + length(max(d, 0.0)); }
float sdCylX(vec3 p, float h, float r) { vec2 d = abs(vec2(length(p.yz), p.x)) - vec2(r, h); return min(max(d.x, d.y), 0.0) + length(max(d, 0.0)); }
float sdCylZ(vec3 p, float h, float r) { vec2 d = abs(vec2(length(p.xy), p.z)) - vec2(r, h); return min(max(d.x, d.y), 0.0) + length(max(d, 0.0)); }
float sdCapsule(vec3 p, vec3 a, vec3 b, float r) { vec3 pa = p - a, ba = b - a; float h = clamp(dot(pa, ba) / dot(ba, ba), 0.0, 1.0); return length(pa - ba * h) - r; }
float sdEllipsoid(vec3 p, vec3 r) { float k0 = length(p / r); float k1 = length(p / (r * r)); return k0 * (k0 - 1.0) / max(k1, 1e-5); }
float sdOcta(vec3 p, float s) { p = abs(p); return (p.x + p.y + p.z - s) * 0.57735027; }
float sdRoundCone(vec3 p, vec3 a, vec3 b, float r1, float r2) {
    vec3 ba = b - a; float l2 = dot(ba, ba); float rr = r1 - r2; float a2 = l2 - rr * rr; float il2 = 1.0 / l2;
    vec3 pa = p - a; float y = dot(pa, ba); float z = y - l2; vec3 xv = pa * l2 - ba * y; float x2 = dot(xv, xv);
    float y2 = y * y * l2; float z2 = z * z * l2; float k = sign(rr) * rr * rr * x2;
    if (sign(z) * a2 * z2 > k) return sqrt(x2 + z2) * il2 - r2;
    if (sign(y) * a2 * y2 < k) return sqrt(x2 + y2) * il2 - r1;
    return (sqrt(x2 * a2 * il2) + y * rr) * il2 - r1;
}
float sdConeY(vec3 p, float h, float r1, float r2) {
    vec2 q = vec2(length(p.xz), p.y);
    vec2 k1 = vec2(r2, h), k2 = vec2(r2 - r1, h);
    vec2 ca = vec2(q.x - min(q.x, q.y < 0.0 ? r1 : r2), abs(q.y - h * 0.5) - h * 0.5);
    vec2 qq = vec2(q.x, q.y) - vec2(r1, 0.0);
    vec2 cb = qq - vec2(k2.x, k2.y) * clamp(dot(qq, k2) / dot(k2, k2), 0.0, 1.0);
    float s = (cb.x < 0.0 && ca.y < 0.0) ? -1.0 : 1.0;
    return s * sqrt(min(dot(ca, ca), dot(cb, cb)));
}
float smin(float a, float b, float k) { float h = clamp(0.5 + 0.5 * (b - a) / k, 0.0, 1.0); return mix(b, a, h) - k * h * (1.0 - h); }
float smax(float a, float b, float k) { return -smin(-a, -b, k); }
vec2 U2(vec2 a, vec2 b) { return a.x < b.x ? a : b; }
vec3 spokes(vec3 p, float n, out float idx) {
    float a = atan(p.z, p.x), s = TAU / n;
    idx = floor(a / s + 0.5);
    float aa = a - idx * s, r = length(p.xz);
    return vec3(r * cos(aa), p.y, r * sin(aa));
}

vec3 gRd = vec3(0.0, 0.0, 1.0);

struct Mat { vec3 alb; float rough; float metal; vec3 emit; float sheen; float clear; float glass; };
Mat mat(vec3 alb, float rough) { return Mat(alb, rough, 0.0, vec3(0.0), 0.0, 0.0, 0.0); }
Mat metal(vec3 alb, float rough) { return Mat(alb, rough, 1.0, vec3(0.0), 0.0, 0.0, 0.0); }
Mat cloth(vec3 alb) { return Mat(alb, 0.9, 0.0, vec3(0.0), 0.5, 0.0, 0.0); }
Mat glowing(vec3 c) { return Mat(vec3(0.0), 1.0, 0.0, c, 0.0, 0.0, 0.0); }
Mat lacquer(vec3 alb, float rough) { return Mat(alb, rough, 0.0, vec3(0.0), 0.0, 1.0, 0.0); }
Mat glass(vec3 tint, float rough) { return Mat(tint, rough, 0.0, vec3(0.0), 0.0, 0.0, 1.0); }

float glowFall(float d, float core, float R) {
    float x = max(d, 0.0);
    float w = max(1.0 - x / R, 0.0);
    return w * w * w / (1.0 + (x * x) / (core * core));
}

float hash13(vec3 p3) { p3 = fract(p3 * 0.1031); p3 += dot(p3, p3.zyx + 31.32); return fract((p3.x + p3.y) * p3.z); }
float vnoise3(vec3 p) {
    vec3 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    float a = mix(mix(hash13(i), hash13(i + vec3(1, 0, 0)), f.x), mix(hash13(i + vec3(0, 1, 0)), hash13(i + vec3(1, 1, 0)), f.x), f.y);
    float b = mix(mix(hash13(i + vec3(0, 0, 1)), hash13(i + vec3(1, 0, 1)), f.x), mix(hash13(i + vec3(0, 1, 1)), hash13(i + vec3(1, 1, 1)), f.x), f.y);
    return mix(a, b, f.z);
}
float fbm3(vec3 p) { return vnoise3(p) * 0.5 + vnoise3(p * 2.03 + 3.1) * 0.3 + vnoise3(p * 4.07 + 7.7) * 0.2; }
mat3 rotY3(float a) { float c = cos(a), s = sin(a); return mat3(c, 0, -s, 0, 1, 0, s, 0, c); }
mat3 rotX3(float a) { float c = cos(a), s = sin(a); return mat3(1, 0, 0, 0, c, s, 0, -s, c); }
mat3 rotZ3(float a) { float c = cos(a), s = sin(a); return mat3(c, s, 0, -s, c, 0, 0, 0, 1); }
float tA() { return uTime * uP.y; }
#define GLOW_GAIN mix(1.7, 1.15, uDay)
float sdHexY(vec3 p, vec2 h) {
    const vec3 k = vec3(-0.8660254, 0.5, 0.57735);
    p = abs(p.xzy);
    p.xy -= 2.0 * min(dot(k.xy, p.xy), 0.0) * k.xy;
    vec2 d = vec2(length(p.xy - vec2(clamp(p.x, -k.z * h.x, k.z * h.x), h.x)) * sign(p.y - h.x), p.z - h.y);
    return min(max(d.x, d.y), 0.0) + length(max(d, 0.0));
}
float sdCrystal(vec3 p, float r, float h, float tip) {
    float hex = sdHexY(p, vec2(r, tip));
    vec3 q = p;
    float a = atan(q.z, q.x), s = TAU / 6.0;
    float aa = mod(a + s * 0.5, s) - s * 0.5;
    float rr = length(q.xz) * cos(aa);
    float slope = r / (tip - h);
    float pyr = (rr + (abs(q.y) - h) * slope - r) / sqrt(1.0 + slope * slope);
    return max(hex, pyr);
}

#define HAS_OCC
float bodyD(vec3 p) {
    float torso = sdBox(p - vec3(0.0, -0.385, 0.14), vec3(0.234, 0.355, 0.117));
    float head = sdBox(p - vec3(0.0, 0.204, 0.14), vec3(0.234));
    float arms = sdBox(vec3(abs(p.x) - 0.351, p.y + 0.385, p.z - 0.14), vec3(0.117, 0.355, 0.117));
    return min(min(torso, head), arms);
}
#if VARIANT == 11 || VARIANT == 12
#define OCC_MIN 0.72
#else
#define OCC_MIN 0.4
#endif
float occ(vec3 p, vec3 n) {
    float d = bodyD(p + n * 0.03);
    return mix(OCC_MIN, 1.0, smoothstep(0.0, 0.16, d));
}
float occShadow(vec3 p, vec3 L) {
    if (L.z < 0.05) return 1.0;
    float res = 1.0, t = 0.02;
    for (int i = 0; i < 6; i++) {
        float h = bodyD(p + L * t);
        res = min(res, 6.0 * h / t);
        t += max(h, 0.03);
        if (res < 0.05 || t > 0.9) break;
    }
    return clamp(res, 0.0, 1.0);
}

#if VARIANT == 10
#define HAS_GLOW
#define STEPK 0.75
#define MAX_STEPS 110
#define SHADOW_REACH 0.45
const float KY = -0.29;
const float KA = 0.60;
vec3 kFrame(vec3 p, float side) {
    vec3 q = p - vec3(0.0, KY, side > 0.0 ? -0.030 : -0.066);
    q.xy = rot(side * KA) * q.xy;
    float t = clamp((q.y + 0.60) / 0.82, 0.0, 1.0);
    q.z += 0.016 * (1.0 - (2.0 * t - 1.0) * (2.0 * t - 1.0));
    return vec3(q.x / 1.3, q.y, q.z / 1.3);
}
vec2 sayaWD(float y) { float t = clamp((y + 0.60) / 0.80, 0.0, 1.0); return vec2(mix(0.0168, 0.0192, t), mix(0.0112, 0.0128, t)); }
vec2 katana(vec3 q) {
    vec2 wd = sayaWD(q.y);
    float sec = sdBox2(q.xz, wd - 0.0075) - 0.0075;
    float saya = max(sec, abs(q.y + 0.20) - 0.40);
    saya = smin(saya, sdRoundBox(q - vec3(wd.x + 0.003, 0.07, 0.0), vec3(0.006, 0.016, 0.0055), 0.004), 0.004);
    float inl = max(length(vec2(q.x, q.z + wd.y + 0.0004)) - 0.0024, abs(q.y + 0.20) - 0.30);
    saya = max(saya, -(inl - 0.0006));
    vec2 res = vec2(saya, 1.0);
    res = U2(res, vec2(inl, 6.0));
    float fit = max(sdBox2(q.xz, wd - 0.0075) - 0.0090, abs(q.y - 0.188) - 0.013);
    float koj = max(sdBox2(q.xz, wd - 0.0075) - 0.0090, abs(q.y + 0.585) - 0.022);
    koj = smax(koj, length(q - vec3(0.0, -0.555, 0.0)) - 0.058, 0.01);
    float bands = max(sec - 0.0013, min(abs(q.y + 0.05), abs(q.y - 0.13)) - 0.0045);
    res = U2(res, vec2(min(min(fit, koj), bands), 2.0));
    vec3 tq = q - vec3(0.0, 0.214, 0.0);
    float rr = length(tq.xz), ang = atan(tq.z, tq.x);
    float tsR = 0.039 + 0.0035 * cos(ang * 4.0);
    float ts = max(rr - tsR, abs(tq.y) - 0.0042 - 0.0012 * smoothstep(tsR - 0.006, tsR - 0.002, rr));
    float a4 = mod(ang + PI * 0.25, PI * 0.5) - PI * 0.25;
    vec2 hp = vec2(cos(a4), sin(a4)) * rr - vec2(0.027, 0.0);
    float hole = (length(hp * vec2(1.7, 1.0)) - 0.0085) / 1.7;
    ts = max(ts, -hole) - 0.0008;
    res = U2(res, vec2(ts, 3.0));
    float fuchi = max(sdBox2(q.xz, vec2(0.0115, 0.0065)) - 0.0062, abs(q.y - 0.231) - 0.011);
    float gt = clamp((q.y - 0.24) / 0.24, 0.0, 1.0);
    float gw = 0.0158 - 0.0014 * sin(gt * PI);
    float grip = max(sdBox2(q.xz, vec2(gw - 0.0062, 0.0102 - 0.0062)) - 0.0062, abs(q.y - 0.36) - 0.118);
    float u = q.y * 52.0, s = q.x / gw;
    float rib = min(abs(fract(u + s * 0.55) - 0.5), abs(fract(u - s * 0.55) - 0.5));
    grip -= 0.0024 * smoothstep(0.30, 0.16, rib);
    res = U2(res, vec2(grip, 4.0));
    float kash = max(sdBox2(q.xz, vec2(0.0108, 0.0062)) - 0.0064, abs(q.y - 0.487) - 0.011);
    kash = smax(kash, length(q - vec3(0.0, 0.44, 0.0)) - 0.06, 0.008);
    res = U2(res, vec2(min(fuchi, kash), 2.0));
    return res;
}
const vec3 MED = vec3(0.0, KY, -0.098);
vec2 map(vec3 p) {
    vec2 res = U2(katana(kFrame(p, 1.0)), katana(kFrame(p, -1.0)));
    vec3 m = p - MED;
    float rm = length(m.xy), am = atan(m.y, m.x);
    float disc = sdCylZ(m, 0.008, 0.048 + 0.003 * cos(am * 8.0)) - 0.003;
    disc = smin(disc, sdTorusXY(m - vec3(0.0, 0.0, -0.008), 0.041, 0.005), 0.003);
    res = U2(res, vec2(disc, 8.0));
    float gem = sdEllipsoid(m - vec3(0.0, 0.0, -0.010), vec3(0.026, 0.026, 0.016));
    res = U2(res, vec2(gem, 9.0));
    float cord = min(sdCapsule(m, vec3(-0.06, -0.06, 0.035), vec3(0.06, 0.06, 0.035), 0.0065),
                     sdCapsule(m, vec3(0.06, -0.06, 0.035), vec3(-0.06, 0.06, 0.035), 0.0065));
    cord += 0.0012 * sin((m.x + m.y) * 260.0);
    res = U2(res, vec2(cord, 7.0));
    return res;
}
float pulseK(float y) { return 0.75 + 0.25 * sin(y * 9.0 - tA() * 2.2); }
Mat surf(float id, vec3 p, vec3 n) {
    if (id > 8.5) {
        Mat m = glass(mix(uC2, vec3(1.0), 0.15), 0.04);
        vec3 c = MED + vec3(0.0, 0.0, -0.004);
        vec3 w = p - c;
        float b = dot(w, gRd);
        float miss = length(w - gRd * b);
        m.emit = uC2 * (0.35 + 2.2 * exp(-miss * 140.0)) * (0.85 + 0.15 * sin(tA() * 2.0));
        return m;
    }
    if (id > 7.5) {
        vec3 m = p - MED;
        float r = length(m.xy), a = atan(m.y, m.x);
        float eng = smoothstep(0.0025, 0.0, abs(r - 0.034 - 0.002 * sin(a * 12.0))) * step(m.z, -0.004);
        return metal(vec3(1.0, 0.77, 0.38) * (1.0 - 0.45 * eng), 0.22);
    }
    if (id > 6.5) { Mat c = cloth(mix(uC2, vec3(0.05), 0.35)); c.sheen = 0.8; return c; }
    if (id > 5.5) {
        float side = p.x * (p.y - KY) > 0.0 ? 1.0 : -1.0;
        vec3 q = kFrame(p, side);
        return glowing(mix(uC2, vec3(1.0, 0.92, 0.85), 0.35) * 2.0 * pulseK(q.y));
    }
    vec3 qa = kFrame(p, 1.0), qb = kFrame(p, -1.0);
    vec3 q = length(qa.xz) < length(qb.xz) ? qa : qb;
    if (id > 3.5) {
        float u = q.y * 52.0;
        vec2 wd = vec2(0.0158, 0.0102);
        float s = q.x / wd.x;
        float rib = min(abs(fract(u + s * 0.55) - 0.5), abs(fract(u - s * 0.55) - 0.5));
        float silk = 1.0 - smoothstep(0.17, 0.24, rib);
        vec3 skin = vec3(0.86, 0.83, 0.74) * (0.8 + 0.2 * vnoise3(p * 900.0));
        vec3 thread = uC2 * (0.75 + 0.25 * sin(q.y * 1400.0 + q.x * 400.0));
        Mat m = mat(mix(skin, thread, silk), mix(0.55, 0.5, silk));
        m.sheen = silk * 0.8;
        return m;
    }
    if (id > 2.5) {
        vec3 tq = q - vec3(0.0, 0.214, 0.0);
        float rr = length(tq.xz), ang = atan(tq.z, tq.x);
        float rim = smoothstep(0.031, 0.036, rr - 0.0035 * cos(ang * 4.0));
        float pit = vnoise3(p * 700.0);
        Mat m = metal(mix(vec3(0.11, 0.10, 0.10) * (0.8 + 0.4 * pit), vec3(1.0, 0.77, 0.38), rim), mix(0.5, 0.25, rim));
        return m;
    }
    if (id > 1.5) {
        float eng = smoothstep(0.75, 0.85, vnoise3(p * 420.0));
        return metal(vec3(1.0, 0.76, 0.36) * (1.0 - 0.3 * eng), 0.24 + 0.1 * eng);
    }
    float dust = smoothstep(0.62, 0.76, fbm3(p * 38.0)) * smoothstep(-0.05, -0.45, q.y);
    float fleck = step(0.985, hash13(floor(p * 1400.0))) * smoothstep(0.0, -0.3, q.y);
    vec3 base = uC1 * 0.85 + vec3(0.012);
    Mat m = lacquer(mix(base, vec3(0.95, 0.72, 0.34), clamp(dust * 0.85 + fleck, 0.0, 1.0)), 0.3);
    m.metal = clamp(dust + fleck, 0.0, 1.0) * 0.9;
    return m;
}
vec4 glow(vec3 p) {
    float g = 0.0;
    for (int k = 0; k < 2; k++) {
        float side = k == 0 ? 1.0 : -1.0;
        vec3 q = kFrame(p, side);
        vec2 wd = sayaWD(q.y);
        float inl = max(length(vec2(q.x, q.z + wd.y)) - 0.0024, abs(q.y + 0.20) - 0.30);
        g += glowFall(inl, 0.004, 0.05) * 1.4 * pulseK(q.y);
    }
    float gd = length(p - MED - vec3(0.0, 0.0, -0.010)) - 0.022;
    g += glowFall(gd, 0.010, 0.08) * 4.5;
    return vec4(mix(uC2, vec3(1.0, 0.9, 0.85), 0.2), g);
}

#elif VARIANT == 11 || VARIANT == 12
#define HAS_PX
#define STEPK 0.85
#define MAX_STEPS 90
uniform sampler2D uLogo;
const vec3 TC = vec3(0.0, -0.385, 0.14), TH = vec3(0.234, 0.355, 0.117);
#if VARIANT == 11
const vec2 ST = vec2(0.135, -0.03), E1 = vec2(0.6175, 0.7865), E2 = vec2(-0.7865, 0.6175);
const vec2 PIV = vec2(0.0565, -0.130), BC = vec2(-0.105, -0.134);
#else
const vec2 E1 = vec2(1.0, 0.0), E2 = vec2(0.0, 1.0);
const vec2 PIV = vec2(0.0, -0.070), BC = vec2(0.0, -0.248);
#endif
float gPx = 0.001;
float skin() { return 0.0165 + uP.x; }
vec3 toBag(vec3 p) {
    vec3 q = p - vec3(PIV.x, PIV.y + uQ.z, TC.z - TH.z - skin() + 0.001);
    float c = cos(uQ.y), s = sin(uQ.y);
    q.yz = vec2(q.y * c + q.z * s, q.z * c - q.y * s);
    c = cos(uQ.x); s = sin(uQ.x);
    q.xy = vec2(q.x * c + q.y * s, q.y * c - q.x * s);
    vec2 d = q.xy - BC;
    return vec3(dot(d, E1), dot(d, E2), -q.z);
}
vec2 unBag(vec2 b) { return E1 * b.x + E2 * b.y; }
float slab(float d2, float o, float lo, float hi, float r) {
    vec2 d = vec2(d2 + r, abs(o - (lo + hi) * 0.5) - (hi - lo) * 0.5 + r);
    return min(max(d.x, d.y), 0.0) + length(max(d, 0.0)) - r;
}
float ribs(float x, float w) { return smoothstep(0.0030, 0.0008, gPx) * sin(x * w); }
#if VARIANT == 11
float outline(vec2 b) {
    float t = smoothstep(0.03, 0.165, abs(b.x));
    vec2 h = vec2(0.162, 0.097 - 0.030 * t * t);
    return sdBox2(b, h - 0.036) - 0.036;
}
float pocketO(vec2 b) { return sdBox2(b - vec2(-0.010, -0.022), vec2(0.108, 0.058) - 0.020) - 0.020; }
float strapD(vec3 p) {
    vec3 q = p - TC, h = TH + skin();
    float shell = sdRoundBox(q, h + 0.0058, 0.009);
    shell = max(shell, -(sdBox(q, h - 0.006)));
    float side = dot(p.xy - ST, vec2(E1.y, -E1.x));
    return max(shell, abs(side) - 0.0235) * 0.9;
}
vec2 map(vec3 p) {
    vec2 res = vec2(strapD(p), 1.0);
    float zf = TC.z + TH.z + skin() + 0.0058;
    vec3 g = vec3(dot(p.xy - ST, E1) + 0.235, dot(p.xy - ST, vec2(E1.y, -E1.x)), p.z - zf);
    if (dot(g, g) < 0.01) {
        float fr = sdRoundBox(g, vec3(0.020, 0.031, 0.0050), 0.003);
        fr = max(fr, -sdBox(vec3(abs(g.x) - 0.0085, g.yz), vec3(0.0048, 0.0245, 0.02)));
        res = U2(res, vec2(fr, 6.0));
        res = U2(res, vec2(sdRoundBox(g - vec3(0.0, 0.0, -0.001), vec3(0.030, 0.0235, 0.0030), 0.002), 1.0));
    }
    vec3 b = toBag(p);
    float bound = sdBox(b - vec3(0.0, 0.0, 0.05), vec3(0.245, 0.125, 0.065));
    if (bound > 0.03) return U2(res, vec2(bound, 2.0));
    float ol = outline(b.xy);
    float fill = (1.0 - b.x * b.x * 36.0) * (1.0 - min(b.y * b.y * 90.0, 1.0));
    float puff = 0.010 * max(fill, 0.0) + 0.0040 * (vnoise3(vec3(b.xy * 17.0, 2.0)) - 0.5) + 0.0022 * (vnoise3(vec3(b.xy * 42.0, 7.0)) - 0.5);
    float body = slab(ol, b.z, 0.002, 0.070 + puff, 0.017);
    body = min(body, slab(ol + 0.010, b.z, -0.006, 0.02, 0.006));
    float zy = b.y - 0.056 + 0.9 * b.x * b.x;
    float zipIn = max(abs(zy) - 0.0085, abs(b.x) - 0.122);
    body = max(body, -max(zipIn, 0.066 + puff - b.z)) * 0.85;
    float pipe = length(vec2(ol + 0.0025, b.z - 0.056)) - 0.0036;
    res = U2(res, vec2(min(body, pipe), 2.0));
    float po = pocketO(b.xy);
    float pf = 0.007 * max(1.0 - 60.0 * dot(b.xy - vec2(-0.010, -0.022), b.xy - vec2(-0.010, -0.022)), 0.0);
    float pocket = slab(po, b.z, 0.05, 0.087 + pf + 0.0030 * (vnoise3(vec3(b.xy * 21.0, 12.0)) - 0.5), 0.011);
    pocket = min(pocket, length(vec2(po + 0.001, b.z - 0.0775)) - 0.0030);
    res = U2(res, vec2(pocket * 0.9, 3.0));
    float teeth = slab(max(abs(zy) - 0.0042, abs(b.x) - 0.120), b.z, 0.05, 0.0705 + puff + 0.0007 * ribs(b.x, 1500.0), 0.001);
    res = U2(res, vec2(teeth * 0.85, 4.0));
    vec3 sl = b - vec3(0.088, 0.056 - 0.9 * 0.088 * 0.088, 0.0755);
    float slider = sdRoundBox(sl, vec3(0.0115, 0.0070, 0.0042), 0.003);
    vec2 dn = vec2(dot(vec2(sin(uQ.w), -cos(uQ.w)), E1), dot(vec2(sin(uQ.w), -cos(uQ.w)), E2));
    vec3 e = vec3(dn * 0.030, 0.012);
    vec3 e2 = vec3(dn * 0.060, 0.013);
    res = U2(res, vec2(min(slider, sdTorusXY(sl - vec3(dn * 0.007, 0.0060), 0.0058, 0.0014)), 6.0));
    res = U2(res, vec2(sdCapsule(sl, vec3(dn * 0.012, 0.007), e, 0.0026), 1.0));
    res = U2(res, vec2(sdCapsule(sl, e, e2, 0.0052), 7.0));
    float ax = abs(b.x);
    float tab = slab(max(abs(b.y) - 0.0235, abs(ax - 0.182) - 0.034), b.z, 0.004, 0.0105, 0.002);
    res = U2(res, vec2(tab, 1.0));
    vec3 k = vec3(b.x - 0.196, b.y, b.z - 0.0115);
    float bk = sdRoundBox(k, vec3(0.0235, 0.0285 - 0.004 * smoothstep(0.0, 0.02, k.x), 0.0075), 0.005);
    bk = max(bk, -sdRoundBox(vec3(k.x - 0.002, abs(k.y) - 0.0275, k.z), vec3(0.0100, 0.0050, 0.02), 0.002));
    bk = max(bk, -(slab(abs(k.x + 0.0105) - 0.0008, k.z, 0.006, 0.02, 0.0004)));
    res = U2(res, vec2(bk, 5.0));
    vec3 lg = vec3(b.x + 0.194, b.y, b.z - 0.0115);
    float lad = sdRoundBox(lg, vec3(0.0125, 0.0290, 0.0060), 0.003);
    lad = max(lad, -sdBox(vec3(abs(lg.x) - 0.0050, lg.yz), vec3(0.0026, 0.0230, 0.02)));
    res = U2(res, vec2(lad, 6.0));
    return res;
}
vec2 webUV(vec3 p, vec3 b) {
    vec2 s = vec2(dot(p.xy - ST, E1) + (abs(p.x) > 0.24 ? p.z : 0.0), dot(p.xy - ST, vec2(E1.y, -E1.x)));
    if (p.z < TC.z - TH.z - skin() - 0.008) s = b.xy;
    return vec2(s.x, 0.0235 - abs(s.y));
}
const vec3 LOGO = vec3(-0.010, -0.022, 0.094);
#define LOGO_ID 3.0
#define LOGO_O 0.075
float seam(float id, vec3 b) { return id < 2.5 ? (b.z > 0.058 ? outline(b.xy) + 0.0105 : 1.0) : pocketO(b.xy) + 0.0085; }
float zipS(vec3 b) { return b.x; }
float seg_(vec3 p) { return 1.0; }
float base_(vec3 b) { return 0.0; }
#else
float outline(vec2 b) {
    float r = b.y > 0.0 ? 0.085 : 0.045;
    return sdBox2(b, vec2(0.174 - 0.012 * smoothstep(0.0, 0.23, b.y), 0.232) - r) - r;
}
float pocketO(vec2 b) { return sdBox2(b - vec2(0.0, -0.118), vec2(0.136, 0.092) - 0.028) - 0.028; }
float depth_(float y) { return 0.108 + 0.034 * smoothstep(0.21, -0.12, y); }
vec2 seg2(vec2 p, vec2 a, vec2 b) { vec2 d = b - a; float h = clamp(dot(p - a, d) / dot(d, d), 0.0, 1.0); return vec2(length(p - a - d * h), h); }
float shellD(vec3 p, float thick) {
    vec3 q = p - TC, h = TH + skin();
    return max(sdRoundBox(q, h + thick, 0.009), -sdBox(q, h - 0.006));
}
const vec2 SA = vec2(0.128, 0.05), SB = vec2(0.140, -0.300), SC = vec2(0.262, -0.447);
float sideY(float z) { return -0.440 - 0.16 * (TC.z + TH.z - z); }
float strapsD(vec3 p, out float pad) {
    vec2 s = vec2(abs(p.x), p.y);
    float w = 0.030 - 0.007 * smoothstep(-0.20, -0.30, p.y);
    float up = max(seg2(s, SA, SB).x, -0.292 - p.y) - w;
    pad = max(shellD(p, 0.0125), up) * 0.9;
    float lo = seg2(s, SB, SC).x - 0.0145;
    float front = max(shellD(p, 0.0050), max(lo, TC.z - p.z));
    float wrap_ = max(shellD(p, 0.0050), max(abs(p.y - sideY(p.z)) - 0.0145, (p.z < TC.z ? 0.140 : 0.225) - s.x));
    float chest = max(shellD(p, 0.0050), max(max(abs(p.y + 0.170) - 0.0105, s.x - 0.125), TC.z - p.z));
    return min(min(front, wrap_), chest) * 0.9;
}
vec2 map(vec3 p) {
    float pad;
    float webb = strapsD(p, pad);
    vec2 res = U2(vec2(webb, 1.0), vec2(pad, 8.0));
    float zf = TC.z + TH.z + skin();
    if (p.z > zf - 0.05) {
        vec3 l = vec3(abs(p.x) - 0.1405, p.y + 0.303, p.z - zf - 0.0085);
        float lad = sdRoundBox(l, vec3(0.0225, 0.0135, 0.0060), 0.003);
        lad = max(lad, -sdBox(vec3(l.x, abs(l.y) - 0.0052, l.z), vec3(0.0165, 0.0026, 0.02)));
        res = U2(res, vec2(lad, 5.0));
        vec3 c = p - vec3(0.0, -0.170, zf + 0.0075);
        float bk = sdRoundBox(c, vec3(0.0225, 0.0155, 0.0060), 0.004);
        bk = max(bk, -sdRoundBox(vec3(c.x, abs(c.y) - 0.0150, c.z), vec3(0.0080, 0.0035, 0.02), 0.0015));
        bk = max(bk, -slab(abs(c.x + 0.0110) - 0.0007, c.z, 0.0048, 0.02, 0.0003));
        res = U2(res, vec2(bk, 5.0));
    }
    vec3 b = toBag(p);
    float bound = sdBox(b - vec3(0.0, 0.015, 0.085), vec3(0.185, 0.265, 0.100));
    if (bound > 0.03) return U2(res, vec2(bound, 2.0));
    float ol = outline(b.xy), dep = depth_(b.y);
    float fill = max(1.0 - b.x * b.x * 40.0, 0.0) * max(1.0 - b.y * b.y * 19.0, 0.0);
    float puff = 0.012 * fill + 0.0055 * (vnoise3(vec3(b.xy * 12.0, 3.0)) - 0.5) + 0.0024 * (vnoise3(vec3(b.xy * 34.0, 9.0)) - 0.5);
    float crease = 0.0030 * smoothstep(0.5, 0.0, abs(fract(b.y * 9.0 + 0.6 * vnoise3(vec3(b.y * 6.0, b.z * 9.0, 1.0))) - 0.5)) * smoothstep(-0.03, 0.0, ol);
    float body = slab(ol + crease, b.z, 0.0, dep + puff, 0.030);
    float zd = ol + 0.040;
    float zone = max(-0.035 - b.y, 0.03 - b.z);
    body = max(body, -max(max(abs(zd) - 0.0088, zone), dep + puff - 0.0050 - b.z)) * 0.8;
    float pipe = length(vec2(ol + 0.0060, b.z - dep + 0.0140)) - 0.0040;
    res = U2(res, vec2(min(body, pipe * 0.9), 2.0));
    float teeth = slab(max(abs(zd) - 0.0044, zone), b.z, 0.03, dep + puff + 0.0002 + 0.0007 * ribs(abs(b.x) > 0.10 ? b.y : b.x, 1500.0), 0.001);
    res = U2(res, vec2(teeth * 0.8, 4.0));
    float po = pocketO(b.xy), top = dep + 0.026;
    float pf = 0.010 * max(1.0 - dot(b.xy - vec2(0.0, -0.125), b.xy - vec2(0.0, -0.125)) * 70.0, 0.0) + 0.0040 * (vnoise3(vec3(b.xy * 16.0, 14.0)) - 0.5);
    float pocket = slab(po, b.z, 0.05, top + pf, 0.016);
    float py = b.y + 0.058 + 0.5 * b.x * b.x;
    float pz = max(abs(b.x) - 0.108, 0.0);
    pocket = max(pocket, -max(max(abs(py) - 0.0080, pz), top + pf - 0.0045 - b.z));
    pocket = min(pocket, length(vec2(po + 0.0025, b.z - top + 0.0085)) - 0.0034);
    res = U2(res, vec2(pocket * 0.8, 3.0));
    float t2 = slab(max(abs(py) - 0.0040, pz), b.z, 0.05, top + pf + 0.0002 + 0.0007 * ribs(b.x, 1500.0), 0.001);
    res = U2(res, vec2(t2 * 0.8, 4.0));
    vec2 dn = vec2(sin(uQ.w), -cos(uQ.w));
    for (int i = 0; i < 2; i++) {
        vec3 c = i == 0 ? vec3(0.1285, 0.030, depth_(0.03) + 0.0050) : vec3(-0.078, -0.0610, depth_(-0.06) + 0.0330);
        vec3 sl = b - c;
        vec3 sz = i == 0 ? vec3(0.0072, 0.0120, 0.0044) : vec3(0.0120, 0.0072, 0.0044);
        float slider = min(sdRoundBox(sl, sz, 0.003), sdTorusXY(sl - vec3(dn * 0.007, 0.0062), 0.0060, 0.0014));
        res = U2(res, vec2(slider, 6.0));
        vec3 e = vec3(dn * 0.034, 0.012), e2 = vec3(dn * 0.066, 0.013);
        res = U2(res, vec2(sdCapsule(sl, vec3(dn * 0.012, 0.007), e, 0.0027), 1.0));
        res = U2(res, vec2(sdCapsule(sl, e, e2, 0.0055), 7.0));
    }
    vec3 hl = b - vec3(0.0, 0.226, 0.040);
    float arc = length(vec2(length(hl.xy * vec2(0.72, 1.0)) - 0.034, max(abs(hl.z) - 0.0085, 0.0))) - 0.0042;
    res = U2(res, vec2(max(arc, -hl.y) * 0.72, 1.0));
    vec3 k = vec3(abs(b.x) - 0.150, b.y + 0.197, b.z - 0.020);
    res = U2(res, vec2(sdRoundBox(k, vec3(0.030, 0.0150, 0.0100), 0.004), 5.0));
    return res;
}
vec2 webUV(vec3 p, vec3 b) {
    float zb = TC.z - TH.z - skin() - 0.008;
    if (p.z < zb) return b.y > 0.19 ? vec2(b.x, 0.0085 - abs(b.z - 0.040)) : vec2(b.x + b.y, 0.01);
    if (abs(p.x) > 0.245) return vec2(p.z, 0.0145 - abs(p.y - sideY(p.z)));
    if (abs(p.x) < 0.108 && p.y > -0.2) return vec2(p.x, 0.0105 - abs(p.y + 0.170));
    vec2 q = seg2(vec2(abs(p.x), p.y), SB, SC);
    return vec2(q.y * 0.19, 0.0145 - q.x);
}
const vec3 LOGO = vec3(0.0, 0.078, 0.118);
#define LOGO_ID 2.0
#define LOGO_O 0.095
float seam(float id, vec3 b) { return id < 2.5 ? (b.z > 0.08 ? min(abs(outline(b.xy) + 0.0165), b.y > -0.035 ? abs(outline(b.xy) + 0.0530) : 1.0) : 1.0) : pocketO(b.xy) + 0.0125; }
float seg_(vec3 p) { return 0.030 - 0.007 * smoothstep(-0.20, -0.30, p.y) - seg2(vec2(abs(p.x), p.y), SA, SB).x; }
float zipS(vec3 b) { return abs(b.x) > 0.10 ? b.y : b.x; }
float base_(vec3 b) { return smoothstep(-0.1650, -0.1665, b.y); }
#endif
float logoAt(vec2 uv, float aa, float size) {
    if (abs(uv.x - 0.5) >= 0.5 || abs(uv.y - 0.5) >= 0.5) return 0.0;
    float w = clamp(aa / size * 5.0, 0.018, 0.5);
    return smoothstep(0.5 - w, 0.5 + w, textureLod(uLogo, uv, 0.0).r);
}
float stitch(float d, float along, float aa) { return smoothstep(aa, -aa, abs(d) - 0.0008) * step(0.32, fract(along * 95.0)) * min(1.0, 0.0011 / aa); }
Mat surf(float id, vec3 p, vec3 n) {
    float aa = max(gPx, 0.0003);
    vec3 b = toBag(p);
    vec3 L = vec3(dot(uSun, uR), dot(uSun, uU), dot(uSun, uF));
    float ndh = sat(dot(n, normalize(L - gRd))), ndv = sat(dot(n, -gRd));
    vec3 sheen = mix(vec3(0.22, 0.26, 0.40), vec3(0.72, 0.76, 0.84), uDay) * (0.10 * pow(ndh, 9.0) + 0.045 * pow(ndv, 10.0));
    if (id > 6.5 && id < 7.5) { Mat m = mat(uC2 * 0.85, 0.5); m.sheen = 0.2; return m; }
    if (id > 5.5 && id < 6.5) return metal(vec3(0.62, 0.64, 0.68), 0.30);
    if (id > 4.5 && id < 5.5) { Mat m = mat(uC1 * 0.55 + 0.012, 0.36); m.emit = sheen * 0.8; return m; }
    if (id > 3.5 && id < 4.5) return metal(mix(vec3(0.30), vec3(0.50, 0.52, 0.56), 0.5 + 0.5 * ribs(zipS(b), 1500.0)), 0.34);
    if (id < 1.5) {
        vec2 s = webUV(p, b);
        vec3 col = uC1 * 1.25 * (1.0 + 0.16 * ribs(s.x, 1250.0));
        float edge = s.y;
        col *= mix(1.0, 0.72, smoothstep(0.0055, 0.0035, edge));
        Mat m = cloth(col);
        m.rough = 0.7; m.emit = sheen * 0.7;
        return m;
    }
    float grid = smoothstep(0.0022, 0.0007, gPx);
    vec2 w = b.xy * 210.0;
    float rip = max(smoothstep(0.40, 0.48, abs(fract(w.x) - 0.5)), smoothstep(0.40, 0.48, abs(fract(w.y) - 0.5)));
    vec3 col = uC1 * (1.0 + 0.10 * grid * rip) * (0.93 + 0.12 * vnoise3(p * 26.0));
    float print = 0.0;
    float st = 0.0;
    if (id > 7.5) {
        float d = seg_(p);
        st = stitch(d - 0.0045, p.y, aa);
        col *= 0.92 + 0.10 * grid * step(0.5, fract((p.x + p.y) * 130.0)) * step(0.5, fract((p.x - p.y) * 130.0));
    } else {
        st = stitch(seam(id, b), b.x + b.y, aa);
        float low = base_(b);
        col *= mix(1.0, 0.62, low);
        if (abs(id - LOGO_ID) < 0.5) {
            vec2 u = unBag(b.xy - LOGO.xy);
            print = logoAt(vec2(0.5 + u.x / LOGO.z, 0.5 - u.y / LOGO.z), aa, LOGO.z) * smoothstep(LOGO_O, LOGO_O + 0.005, b.z);
        }
        if (id > 2.5) col *= 1.06;
    }
    col = mix(col, uC1 * 2.2 + 0.03, st * 0.6);
    Mat m = mat(mix(col, uC2, print), mix(0.62, 0.5, print));
    m.sheen = 0.35;
    m.emit = sheen * (1.0 - 0.6 * print) + uC2 * print * 0.08 * uDay;
    return m;
}

#endif

#ifndef STEPK
#define STEPK 1.0
#endif
#ifndef MAX_STEPS
#define MAX_STEPS 72
#endif

#ifndef GLOW_GAIN
#define GLOW_GAIN 1.0
#endif
#ifndef SHADOW_REACH
#define SHADOW_REACH 0.6
#endif
#ifndef AO_STEP
#define AO_STEP 0.018
#endif
#ifndef GLASS_STEPS
#define GLASS_STEPS 14
#endif
#ifndef GLASS_DENS
#define GLASS_DENS 9.0
#endif
#ifndef HAS_OCC
float occ(vec3 p, vec3 n) { return 1.0; }
float occShadow(vec3 p, vec3 L) { return 1.0; }
#endif

vec3 calcNormal(vec3 p) {
    const vec2 e = vec2(0.0012, -0.0012);
    return normalize(e.xyy * map(p + e.xyy).x + e.yyx * map(p + e.yyx).x + e.yxy * map(p + e.yxy).x + e.xxx * map(p + e.xxx).x);
}
float softShadow(vec3 p, vec3 L) {
    float res = 1.0, t = 0.012;
    for (int i = 0; i < 12; i++) {
        float h = map(p + L * t).x;
        res = min(res, 9.0 * h / t);
        t += clamp(h, 0.012, 0.07);
        if (res < 0.02 || t > SHADOW_REACH) break;
    }
    return clamp(res, 0.0, 1.0);
}
float calcAO(vec3 p, vec3 n) {
    float o = 0.0, s = 1.0;
    for (int i = 1; i <= 4; i++) {
        float h = AO_STEP * float(i) * float(i) * 0.6 + 0.004;
        o += (h - map(p + n * h).x) * s;
        s *= 0.62;
    }
    return clamp(1.0 - 7.0 * o, 0.0, 1.0);
}
vec3 skyEnv(vec3 r, vec3 L) {
    vec3 zen = mix(vec3(0.05, 0.07, 0.15), vec3(0.32, 0.52, 0.92), uDay);
    vec3 hor = mix(vec3(0.11, 0.12, 0.19), vec3(0.88, 0.92, 0.98), uDay);
    vec3 gnd = mix(vec3(0.025, 0.028, 0.035), vec3(0.20, 0.22, 0.15), uDay);
    float y = r.y;
    vec3 c = mix(hor, zen, smoothstep(0.0, 0.6, y));
    c = mix(c, mix(hor * 0.55, gnd, smoothstep(0.0, 0.35, -y)), smoothstep(0.02, -0.04, y));
    c += mix(vec3(0.35, 0.42, 0.6), vec3(1.0, 0.97, 0.92), uDay) * smoothstep(0.78, 0.95, y) * (0.35 + 0.45 * uDay);
    float sd = max(dot(r, L), 0.0);
    c += vec3(1.0, 0.93, 0.8) * (pow(sd, 48.0) * (0.25 + 1.6 * uDay) + pow(sd, 900.0) * (2.0 + 6.0 * uDay));
    return c;
}
vec3 envRough(vec3 r, vec3 n, float rough, vec3 L) {
    vec3 sharp = skyEnv(r, L);
    vec3 dif = mix(mix(vec3(0.05, 0.055, 0.07), vec3(0.30, 0.30, 0.26), uDay), mix(vec3(0.10, 0.12, 0.2), vec3(0.62, 0.72, 0.9), uDay), n.y * 0.5 + 0.5);
    return mix(sharp, dif, smoothstep(0.1, 0.8, rough));
}
float ggx(float ndh, float rough) {
    float a = max(rough * rough, 0.003);
    float d = ndh * ndh * (a * a - 1.0) + 1.0;
    return a * a / (PI * d * d);
}

vec4 shade(vec3 p, vec3 rd, float id, vec3 L) {
    vec3 n = calcNormal(p);
    vec3 v = -rd;
    gRd = rd;
    Mat m = surf(id, p, n);
    float ndl = dot(n, L), ndv = clamp(dot(n, v), 1e-3, 1.0);
    float sh = softShadow(p + n * 0.003, L) * occShadow(p + n * 0.003, L);
    float ao = calcAO(p, n) * occ(p, n);
    vec3 sunCol = mix(vec3(0.34, 0.40, 0.62), vec3(1.0, 0.95, 0.86), uDay);
    vec3 skyCol = mix(vec3(0.20, 0.23, 0.36), vec3(0.50, 0.60, 0.78), uDay);
    vec3 gndCol = mix(vec3(0.10, 0.11, 0.14), vec3(0.34, 0.31, 0.26), uDay);
    float wrap = sat((ndl + 0.25) / 1.25);
    vec3 direct = sunCol * wrap * mix(0.22, 1.0, sh);
    vec3 amb = mix(gndCol, skyCol, n.y * 0.5 + 0.5) * ao;
    vec3 h = normalize(L + v);
    float ndh = sat(dot(n, h));
    float fr = pow(1.0 - ndv, 5.0);
    vec3 r = reflect(rd, n);
    vec3 K = normalize(vec3(-v.x, 0.0, -v.z) * 0.8 + vec3(0.0, 0.6, 0.0) + L * 0.25);
    float kick = sat(dot(n, K)) * pow(1.0 - ndv, 2.0) * ao;
    vec3 kickCol = mix(vec3(0.35, 0.45, 0.85), vec3(0.85, 0.92, 1.0), uDay);

    vec3 c;
    float alpha = 1.0;
    if (m.glass > 0.5) {
        float F = 0.04 + 0.96 * fr;
        vec3 rdi = refract(rd, n, 0.66);
        float ti = 0.004;
        for (int i = 0; i < GLASS_STEPS; i++) {
            float d = -map(p + rdi * ti).x;
            if (d < 0.0008) break;
            ti += max(d, 0.003);
        }
        vec3 pe = p + rdi * ti;
        vec3 ne = calcNormal(pe);
        vec3 absorb = exp(-(1.0 - m.alb) * ti * GLASS_DENS);
        vec3 trans = vec3(0.0);
        for (int k = 0; k < 3; k++) {
            float eta = 1.47 + 0.035 * float(k);
            vec3 ro2 = refract(rdi, -ne, eta);
            if (dot(ro2, ro2) < 0.01) ro2 = reflect(rdi, -ne);
            vec3 e = envRough(ro2, ro2, m.rough, L);
            trans[k] = e[k];
        }
        trans *= absorb * mix(vec3(1.0), m.alb, 0.4);
        trans += sunCol * m.alb * pow(sat(dot(rdi, L)), 6.0) * 0.6 * absorb;
        c = trans * (1.0 - F) * 0.9 + envRough(r, n, m.rough, L) * F * 1.2;
        c += sunCol * 0.25 * min(ggx(ndh, max(m.rough, 0.04)), 40.0) * sat(ndl) * sh * (0.04 + 0.96 * pow(1.0 - sat(dot(h, v)), 5.0));
        c += kickCol * kick * 0.35;
        c += m.emit;
        alpha = 1.0 - 0.42 * (1.0 - F) * dot(absorb, vec3(0.333));
        return vec4(c, alpha);
    }
    c = m.alb * (1.0 - m.metal) * (direct * 0.85 + amb * 0.75);
    vec3 F0 = mix(vec3(0.04), m.alb, m.metal);
    vec3 F = F0 + (1.0 - F0) * fr * (1.0 - m.rough * 0.6);
    c += sunCol * F * min(ggx(ndh, m.rough), 30.0) * sat(ndl) * sh * 0.25;
    vec3 env = envRough(r, n, m.rough, L);
    float envOcc = mix(0.3, 1.0, ao) * mix(0.6, 1.0, sh * step(0.0, r.y) + step(r.y, 0.0));
    c += env * F * mix(0.45, 1.0, m.metal) * mix(1.0, 0.55, m.rough * (1.0 - m.metal)) * envOcc;
    c += m.alb * m.metal * (amb * 0.45 + direct * 0.15);
    if (m.clear > 0.0) {
        float Fc = (0.04 + 0.96 * fr) * m.clear;
        c = c * (1.0 - Fc * 0.5) + skyEnv(r, L) * Fc * envOcc + sunCol * Fc * min(ggx(ndh, 0.06), 60.0) * sat(ndl) * sh * 0.3;
    }
    c += m.alb * m.sheen * pow(1.0 - ndv, 2.5) * (skyCol + sunCol * 0.4) * ao * 0.6;
    c += kickCol * kick * mix(0.22, 0.4, m.metal) * mix(vec3(1.0), m.alb, m.metal * 0.6);
    c += skyCol * pow(1.0 - ndv, 4.0) * 0.08 * ao * (1.0 - m.metal);
    c += m.emit;
    return vec4(c, 1.0);
}

vec3 shoulder(vec3 c) {
    return mix(c, 0.75 + 0.25 * (1.0 - exp(-(c - 0.75) * 4.0)), step(0.75, c));
}

void main() {
    vec3 rdW = normalize(vPos - uEye), eye = uEye - uO;
    vec3 ro = vec3(dot(eye, uR), dot(eye, uU), dot(eye, uF)) / uS;
    vec3 rd = normalize(vec3(dot(rdW, uR), dot(rdW, uU), dot(rdW, uF)));
    vec3 inv = 1.0 / (rd + vec3(1e-6));
    vec3 t0 = (uBoxC - uBoxH - ro) * inv, t1 = (uBoxC + uBoxH - ro) * inv;
    vec3 tmn = min(t0, t1), tmx = max(t0, t1);
    float tn = max(max(tmn.x, tmn.y), max(tmn.z, 0.0));
    float tf = min(min(tmx.x, tmx.y), tmx.z);
    if (tf <= tn) discard;

    float pix = length(fwidth(rd)) * 0.75;
    float t = tn, id = 0.0, best = 1e9, bestT = tn, bestId = 0.0;
    bool hit = false;
    vec3 gl = vec3(0.0);
    for (int i = 0; i < MAX_STEPS; i++) {
        vec3 p = ro + rd * t;
        vec2 h = map(p);
        float eps = 0.0004 + pix * t * 0.5;
        if (h.x < eps) { hit = true; id = h.y; break; }
        float ratio = h.x / t;
        if (ratio < best) { best = ratio; bestT = t; bestId = h.y; }
        float st = h.x * STEPK;
#ifdef HAS_GLOW
        st = min(st, 0.03);
        vec4 g = glow(p);
        gl += g.rgb * g.a * st;
#endif
        t += st;
        if (t > tf) break;
    }

    vec3 L = normalize(vec3(dot(uSun, uR), dot(uSun, uU), dot(uSun, uF)));
    vec4 col = vec4(0.0);
    float depthT = -1.0;
#ifdef HAS_PX
    gPx = pix * (hit ? t : bestT);
#endif
    if (hit) {
        col = shade(ro + rd * t, rd, id, L);
        depthT = t;
    } else if (best < pix) {
        float cov = 1.0 - best / pix;
        col = shade(ro + rd * bestT, rd, bestId, L) * cov;
        depthT = bestT;
    }
#ifdef HAS_GLOW
    col.rgb += gl * GLOW_GAIN * (1.0 - col.a * 0.6);
#endif
    col.rgb = shoulder(col.rgb);
    col *= uOpacity;
    if (col.a < 0.004 && max(col.r, max(col.g, col.b)) < 0.003) discard;
    float dn = fract(sin(dot(gl_FragCoord.xy, vec2(12.9898, 78.233))) * 43758.5453) - 0.5;
    col.rgb = max(col.rgb + dn / 255.0 * (1.0 - col.a), 0.0);

    float tt = depthT >= 0.0 ? depthT : tn;
    vec4 clip = uViewProj * vec4(uEye + rdW * (tt * uS), 1.0);
    vec4 clipP = uViewProj * vec4(vPos, 1.0);
    float nd = clip.z / clip.w, ndP = clipP.z / clipP.w;
    float za = ndP * 0.5 + 0.5, zb = ndP;
    float z = abs(za - gl_FragCoord.z) <= abs(zb - gl_FragCoord.z) ? nd * 0.5 + 0.5 : nd;
    gl_FragDepth = clamp(z, 0.0, 1.0);
    fragColor = col;
}
