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

float headCap(vec3 p, float grow, float domeH) {
    float box = sdRoundBox(p - vec3(0.0, -0.2, 0.0), vec3(0.24 + grow, 0.3, 0.24 + grow), 0.05);
    float dome = sdEllipsoid(p - vec3(0.0, -0.1, 0.0), vec3(0.42 + grow, 0.16 + domeH, 0.42 + grow));
    return smax(box, dome, 0.07);
}

float sdTri2(vec2 p, vec2 p0, vec2 p1, vec2 p2) {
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
float hash13(vec3 p3) { p3 = fract(p3 * 0.1031); p3 += dot(p3, p3.zyx + 31.32); return fract((p3.x + p3.y) * p3.z); }
float vnoise3(vec3 p) {
    vec3 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    float a = mix(mix(hash13(i), hash13(i + vec3(1, 0, 0)), f.x), mix(hash13(i + vec3(0, 1, 0)), hash13(i + vec3(1, 1, 0)), f.x), f.y);
    float b = mix(mix(hash13(i + vec3(0, 0, 1)), hash13(i + vec3(1, 0, 1)), f.x), mix(hash13(i + vec3(0, 1, 1)), hash13(i + vec3(1, 1, 1)), f.x), f.y);
    return mix(a, b, f.z);
}
vec2 segT(vec3 p, vec3 a, vec3 b) { vec3 pa = p - a, ba = b - a; float h = clamp(dot(pa, ba) / dot(ba, ba), 0.0, 1.0); return vec2(length(pa - ba * h), h); }
#define GLOW_GAIN mix(1.5, 1.0, uDay)
mat3 rotY3(float a) { float c = cos(a), s = sin(a); return mat3(c, 0, -s, 0, 1, 0, s, 0, c); }
mat3 rotX3(float a) { float c = cos(a), s = sin(a); return mat3(1, 0, 0, 0, c, s, 0, -s, c); }
mat3 rotZ3(float a) { float c = cos(a), s = sin(a); return mat3(c, s, 0, -s, c, 0, 0, 0, 1); }

float gPx = 0.001;

#if VARIANT == 2 || VARIANT == 3
#define HAS_PX
#define STEPK 0.8
#define MAX_STEPS 90
uniform sampler2D uLogo;
float gather(vec3 p) { return smoothstep(0.12, -0.27, p.z); }
float fold(float x) { float k = abs(fract(x) - 0.5) * 2.0; return k * k * (3.0 - 2.0 * k) * k; }
float wrap(vec3 p, float y, float h, float half_, float crease) {
    float r = sdBox2(p.xz, vec2(half_ - 0.006 + uP.x)) - 0.006 + crease;
    vec2 d = vec2(r + 0.0012, abs(y) - h + 0.0012);
    return min(max(d.x, d.y), 0.0) + length(max(d, 0.0)) - 0.0012;
}
float knot(vec3 q) {
    vec3 k = q; k.xy = rot(0.30) * k.xy;
    float kw = 0.024 + 0.10 * k.y * k.y / 0.036;
    float d = sdRoundBox(k, vec3(kw, 0.034, 0.017), 0.006) * 0.9;
    d += 0.0030 * fold(k.x * 42.0 + k.y * 9.0) * smoothstep(0.040, 0.015, abs(k.y));
    vec3 t = vec3(abs(q.x), q.yz);
    vec2 st = segT(t, vec3(0.008, -0.018, -0.002), vec3(0.022, -0.052, -0.010));
    vec3 tc = t - mix(vec3(0.008, -0.018, -0.002), vec3(0.022, -0.052, -0.010), st.y);
    float root = (length(tc * vec3(1.0, 1.0, 1.7)) - 0.0165) * 0.62;
    return smin(d, root, 0.003);
}
float weave(vec3 p) { float k = smoothstep(0.0026, 0.0007, gPx); return 1.0 + 0.06 * k * sin((p.x + p.z) * 1500.0) * sin(p.y * 1500.0); }
float logoAt(vec2 uv, float aa, float size, out float under) {
    under = 0.0;
    if (abs(uv.x - 0.5) >= 0.5 || abs(uv.y - 0.5) >= 0.5) return 0.0;
    float w = clamp(aa / size * 5.0, 0.018, 0.5);
    float f = textureLod(uLogo, uv, 0.0).r;
    float logo = smoothstep(0.5 - w, 0.5 + w, f);
    under = smoothstep(0.28, 0.5, f) * (1.0 - logo);
    return logo;
}
#endif

#if VARIANT == 1
#define HAS_GLOW
#define STEPK 0.7
#define MAX_STEPS 96
const int NC = 7;
vec3 cpos(int i) {
    float a = float(i) / float(NC) * TAU + 0.35;
    vec2 d = vec2(cos(a), sin(a));
    float k = 0.205 / max(abs(d.x), abs(d.y));
    vec2 q = d * mix(k, 0.24, 0.30);
    return vec3(q.x, 0.0, q.y);
}
float cheight(int i) { return 0.095 + 0.10 * hash11(float(i) * 7.13 + 1.0); }
vec3 flamePos(int i) {
    vec3 c = cpos(i);
    float h = cheight(i);
    float fl = uP.y * (0.006 * sin(uTime * 13.0 + float(i) * 3.0) + 0.004 * sin(uTime * 23.0 + float(i)));
    return vec3(c.x + fl - uQ.x * 0.12, h + 0.045, c.z + fl * 0.7 - uQ.z * 0.12);
}
float flameD(vec3 p, int i) {
    vec3 f = flamePos(i);
    vec3 c = cpos(i);
    vec3 q = p - f;
    q.xz += vec2(uQ.x, uQ.z) * 0.12 * smoothstep(-0.03, 0.05, q.y);
    float flick = 1.0 + 0.12 * sin(uTime * 17.0 + float(i) * 5.0) * uP.y;
    return sdRoundCone(q, vec3(0.0, -0.018, 0.0), vec3(0.0, 0.035 * flick, 0.0), 0.012, 0.002);
}
vec2 map(vec3 p) {
    vec2 sq = p.xz;
    float rs = sdBox2(sq, vec2(0.222)) - 0.036;
    float ang = atan(p.z, p.x);
    float tine = pow(abs(cos(ang * 3.5 - 0.35 * 3.5)), 6.0);
    float top = 0.028 + 0.05 * tine;
    float bandD = max(abs(rs) - 0.008, max(p.y - top, -p.y - 0.07));
    float rope = length(vec2(rs, p.y + 0.07)) - 0.010 - 0.0025 * sin(ang * 40.0 + p.y * 30.0);
    float rope2 = length(vec2(rs, p.y - 0.02)) - 0.008 - 0.002 * sin(ang * 40.0 - p.y * 30.0);
    vec2 res = vec2(min(smin(bandD, rope, 0.004), rope2), 1.0);
    float wax = 1e3, wick = 1e3;
    for (int i = 0; i < NC; i++) {
        vec3 c = cpos(i);
        float h = cheight(i);
        vec3 q = p - c;
        float r = 0.023 + 0.005 * hash11(float(i) * 3.7);
        float body = sdCylY(q - vec3(0.0, h * 0.5 + 0.02, 0.0), h * 0.5, r) - 0.003;
        body = smax(body, -(length(q - vec3(0.0, h + 0.028, 0.0)) - r * 0.85), 0.006);
        for (int k = 0; k < 3; k++) {
            float a = hash11(float(i * 3 + k) * 1.91) * TAU;
            float len = 0.03 + 0.07 * hash11(float(i * 3 + k) * 5.3);
            vec3 top = vec3(cos(a) * r, h + 0.02, sin(a) * r);
            vec3 bot = top - vec3(0.0, len, 0.0) + vec3(cos(a), 0.0, sin(a)) * 0.004;
            body = smin(body, sdRoundCone(q, top, bot, 0.006, 0.0085), 0.008);
        }
        body = smin(body, sdEllipsoid(q - vec3(0.0, 0.02, 0.0), vec3(r * 1.8, 0.012, r * 1.8)), 0.012);
        wax = min(wax, body);
        wick = min(wick, sdCapsule(q, vec3(0.0, h + 0.015, 0.0), vec3(0.0, h + 0.035, 0.0), 0.0022));
    }
    res = U2(res, vec2(wax, 2.0));
    res = U2(res, vec2(wick, 3.0));
    return res;
}
Mat surf(float id, vec3 p, vec3 n) {
    if (id < 1.5) {
        float pit = vnoise3(p * 90.0);
        float ang = atan(p.z, p.x);
        float rivet = smoothstep(0.75, 0.9, abs(cos(ang * 14.0))) * smoothstep(0.02, 0.0, abs(p.y + 0.025));
        Mat m = metal(mix(vec3(0.20, 0.18, 0.17), vec3(0.42, 0.36, 0.30), pit * 0.6 + rivet), mix(0.5, 0.3, rivet));
        return m;
    }
    if (id < 2.5) {
        float near = 0.0;
        for (int i = 0; i < NC; i++) near = max(near, exp(-length(p - flamePos(i)) * 22.0));
        Mat m = mat(uC1 * (0.92 + 0.08 * vnoise3(p * 60.0)), 0.45);
        m.sheen = 0.6;
        m.emit = mix(uC2, vec3(1.0, 0.75, 0.4), 0.5) * near * 0.9;
        return m;
    }
    return mat(vec3(0.04, 0.03, 0.03), 0.9);
}
vec4 glow(vec3 p) {
    float g = 0.0, core = 0.0;
    for (int i = 0; i < NC; i++) {
        float d = flameD(p, i);
        g += glowFall(d, 0.006, 0.06);
        core += smoothstep(0.004, -0.004, d) * smoothstep(0.03, -0.01, p.y - flamePos(i).y);
    }
    vec3 c = mix(uC2, vec3(1.0, 0.95, 0.75), clamp(core, 0.0, 1.0));
    float halo = 0.0;
    for (int i = 0; i < NC; i++) halo += glowFall(length(p - flamePos(i)), 0.02, 0.10);
    return vec4(c, g * 9.0 + core * 30.0 + halo * 2.6);
}

#elif VARIANT == 2
float bandY(vec3 p) { return p.y + 0.106 - 0.045 * p.z; }
float sideX(vec3 p) { return max(0.0, abs(p.x) - 0.075); }
float mainY(vec3 p) { return bandY(p) - 0.022 * p.x * gather(p); }
float bandH(vec3 p) { return mix(0.050, 0.030, gather(p)) - 0.030 * sideX(p) * (1.0 - gather(p)); }
float crossY(vec3 p, float s) { return bandY(p) + s * p.x * mix(0.098, 0.062, gather(p)); }
float crease(vec3 p, float v, float seed) {
    float g = gather(p), along = abs(p.x) > abs(p.z) ? -p.z : p.z > 0.0 ? abs(p.x) - 0.54 : 0.54 - abs(p.x);
    float wob = vnoise3(vec3(along * 4.5, seed * 7.0, sign(p.x) * 2.0)) - 0.5;
    float c = fold(v * 0.62 + along * 0.9 + wob * 0.7 + seed) + 0.30 * fold(v * 1.05 - along * 2.2 + wob * 0.5 + seed * 1.7);
    float front = smoothstep(0.085, 0.20, abs(p.x)) * 0.35;
    return 0.0034 * c * max(g, front);
}
vec2 map(vec3 p) {
    float y = mainY(p), h = bandH(p);
    float yA = crossY(p, 1.0), yB = crossY(p, -1.0), hu = h * 0.88;
    vec2 res = vec2(wrap(p, y, h, 0.2722, crease(p, y / h, 0.13)), 1.0);
    res = U2(res, vec2(wrap(p, yA, hu, 0.2690, crease(p, yA / hu, 0.47)), 3.0));
    res = U2(res, vec2(wrap(p, yB, hu, 0.2660, crease(p, yB / hu, 0.81)), 4.0));
    vec3 q = p - vec3(0.0, -0.119, -0.284 - uP.x);
    if (dot(q, q) < 0.02) res = U2(res, vec2(knot(q), 2.0));
    return res;
}
Mat surf(float id, vec3 p, vec3 n) {
    vec3 col = uC1 * weave(p) * (0.94 + 0.10 * vnoise3(p * 34.0));
    float y = mainY(p), h = bandH(p), aa = max(gPx, 0.0004);
    float print = 0.0, inner = 0.0, under = 0.0;
    if (id < 1.5 || id > 2.5) {
        float top = id < 1.5 ? 0.2722 : id < 3.5 ? 0.2690 : 0.2660;
        float deep = top + uP.x - max(abs(p.x), abs(p.z));
        inner = smoothstep(0.003, 0.014, deep) * smoothstep(0.3, 0.8, abs(n.y));
        col *= mix(1.0, 0.25, inner);
        if (id > 2.5) col *= id < 3.5 ? 0.86 : 0.76;
    }
    if (id < 1.5) {
        if (p.z > 0.2) {
            print = logoAt(vec2(0.5 - p.x / 0.110, 0.5 - y / 0.110), aa, 0.110, under);
            col *= 1.0 - 0.30 * under;
        }
    }
    float thread = 1.0 - 0.07 * smoothstep(0.0020, 0.0006, gPx) * (0.5 + 0.5 * sin((p.x * 0.8 + p.y) * 2100.0));
    Mat m = cloth(mix(col, uC2 * thread, print));
    m.rough = mix(0.85, 0.6, print);
    m.sheen = 0.4 * (1.0 - inner);
    m.emit = (uC1 - 1.0) * 0.22 * inner;
    return m;
}

#elif VARIANT == 3
vec3 satin(vec3 c, vec3 n, vec3 v, vec3 L, vec3 up) {
    vec3 sun = mix(vec3(0.34, 0.40, 0.62), vec3(1.0, 0.95, 0.86), uDay), sky = mix(vec3(0.20, 0.23, 0.36), vec3(0.50, 0.60, 0.78), uDay);
    float ndh = sat(dot(n, normalize(L + v))), ndv = sat(dot(n, v)), r = sat(dot(reflect(-v, n), up));
    vec3 g = sun * (0.22 * pow(ndh, 26.0) + 0.07 * pow(ndh, 6.0)) + sky * (0.20 * r * r + 0.20 * pow(ndv, 14.0));
    return g * mix(vec3(1.0), c / max(max(c.r, c.g), max(c.b, 0.05)), 0.55);
}
float hemY(vec3 p) { return mix(-0.116, -0.203, smoothstep(0.25, -0.16, p.z)) - 0.048 * smoothstep(0.12, -0.10, p.z) * smoothstep(-0.27, -0.12, p.z); }
float strapY(vec3 p, float s) { return p.y - mix(-0.086, -0.198, smoothstep(0.27, -0.27, p.z)) + s * p.x * 0.060 * (1.0 - gather(p)); }
float strapH(vec3 p) { return mix(0.018, 0.014, gather(p)); }
float round_(vec3 p) { return abs(p.x) > abs(p.z) ? 0.27 - p.z : p.z > 0.0 ? abs(p.x) - 0.27 : 0.81 - abs(p.x); }
float pulls(vec3 p) {
    float s = 0.81 - round_(p), dy = p.y + 0.198, side = sign(p.x);
    float wob = vnoise3(vec3(s * 6.0, dy * 6.0, side * 3.0)) - 0.5;
    float fan = atan(dy, s + 0.05);
    float low = fold(fan * 2.6 + wob * 0.55) * smoothstep(0.02, 0.10, s) * smoothstep(0.60, 0.15, s);
    float top = smoothstep(-0.05, 0.03, p.y);
    float over = fold(p.z * 5.0 + abs(p.x) * 1.8 + 0.8 * (vnoise3(vec3(p.xz * 7.0, side)) - 0.5));
    float drape = fold(s * 3.4 + dy * 1.6 + wob * 1.1) * smoothstep(0.62, 0.35, s) * smoothstep(-0.03, 0.05, dy) * smoothstep(0.03, 0.10, abs(p.x));
    return (0.0062 * low + 0.0030 * drape) * (1.0 - top) + 0.0034 * over * top * smoothstep(0.01, 0.06, abs(p.x));
}
vec2 map(vec3 p) {
    float g = uP.x, top = 0.038 + g, h = strapH(p), hem = hemY(p);
    float ax = abs(p.x);
    float cap = sdRoundBox(p - vec3(0.0, (top - 0.44) * 0.5, 0.0), vec3(0.2715 + g, (top + 0.44) * 0.5, 0.2715 + g), 0.017);
    cap += pulls(p);
    float over = top - 0.0060;
    cap = smin(cap, sdRoundBox(p - vec3(0.0, (over - 0.44) * 0.5, 0.0), vec3(0.2655 + g, (over + 0.44) * 0.5, 0.2655 + g), 0.004), 0.003);
    cap -= 0.0024 * smoothstep(0.0110, 0.0060, ax) - 0.0014 * smoothstep(0.0032, 0.0002, ax);
    cap -= 0.0018 * smoothstep(0.0150, 0.0135, p.y - hem);
    vec2 res = vec2(smax(cap, (hem - p.y) * 0.85, 0.003), 1.0);
    float s = round_(p);
    float yA = strapY(p, 1.0), yB = strapY(p, -1.0), pull = 0.0026 * mix(0.45, 1.0, gather(p));
    res = U2(res, vec2(wrap(p, yA, h, 0.2790, pull * fold(yA / h * 0.8 + s * 1.1 + 0.3)), 3.0));
    res = U2(res, vec2(wrap(p, yB, h, 0.2762, pull * fold(yB / h * 0.8 - s * 0.9 + 0.7)), 4.0));
    vec3 q = p - vec3(0.0, -0.198, -0.286 - g);
    if (dot(q, q) < 0.02) res = U2(res, vec2(knot(q), 2.0));
    return res;
}
Mat surf(float id, vec3 p, vec3 n) {
    float aa = max(gPx, 0.0004), print = 0.0, inner = 0.0, under = 0.0;
    vec3 col = uC1 * (0.95 + 0.08 * vnoise3(p * 30.0));
    if (id < 1.5) {
        float deep = 0.2715 + uP.x - max(abs(p.x), abs(p.z));
        inner = smoothstep(0.004, 0.014, deep) * smoothstep(0.3, 0.8, -n.y);
        if (uP.y > 0.5 && inner > 0.5) discard;
        float st = smoothstep(aa, -aa, abs(abs(p.x) - 0.0125) - 0.0008) * step(0.35, fract((p.y + p.z) * 70.0));
        float hs = smoothstep(aa, -aa, abs(p.y - hemY(p) - 0.0180) - 0.0008) * step(0.35, fract(round_(p) * 70.0));
        col *= 1.0 + 0.9 * max(st, hs) * min(1.0, 0.0012 / aa);
        if (abs(p.x) > 0.2) {
            vec2 uv = vec2(0.5 + sign(p.x) * (p.z - 0.085) / 0.092, 0.5 - (p.y + 0.030) / 0.092);
            print = logoAt(uv, aa, 0.092, under);
        }
    }
    col *= mix(1.0, 0.25, inner);
    if (id > 3.5) col *= 0.85;
    Mat m = mat(mix(col, uC2, print), 0.6);
    m.sheen = 0.5 * (1.0 - inner);
    vec3 L = vec3(dot(uSun, uR), dot(uSun, uU), dot(uSun, uF)), wUp = vec3(uR.y, uU.y, uF.y);
    m.emit = satin(uC1, n, -gRd, L, wUp) * (1.0 - inner) * (1.0 - 0.7 * print) + (uC1 - 1.0) * 0.10 * inner;
    return m;
}

#else
#define HAS_GLOW
#define STEPK 0.8
#define MAX_STEPS 90
float tA() { return uTime * mix(0.0, 1.0, uP.y); }
vec3 toRing(vec3 p) {
    vec3 c = vec3(uQ.x * 0.25, 0.175 + 0.012 * sin(tA() * 1.7), -0.03 + uQ.z * 0.25);
    vec3 q = p - c;
    q = rotX3(-0.22 - uQ.z * 0.8) * rotZ3(uQ.x * 0.8) * q;
    return rotY3(tA() * 0.35) * q;
}
float ringD(vec3 p) {
    vec3 q = toRing(p);
    vec2 d = vec2(length(q.xz) - 0.205, q.y);
    return length(d * vec2(1.0, 1.45)) - 0.016;
}
vec2 map(vec3 p) { return vec2(ringD(p), 1.0); }
Mat surf(float id, vec3 p, vec3 n) {
    vec3 q = toRing(p);
    float a = atan(q.z, q.x);
    float rip = 0.85 + 0.15 * sin(a * 6.0 - tA() * 2.3) * sin(a * 3.0 + tA() * 1.1);
    return glowing(mix(uC1, vec3(1.0, 0.98, 0.92), 0.3) * 2.0 * rip);
}
vec4 glow(vec3 p) {
    float d = ringD(p);
    vec3 q = toRing(p);
    float a = atan(q.z, q.x);
    float g = glowFall(d, 0.016, 0.17) * 6.5 + glowFall(d, 0.005, 0.045) * 10.0 + glowFall(d, 0.05, 0.22) * 1.2;
    float outer = length(vec2(length(q.xz) - 0.245, q.y));
    g += glowFall(outer, 0.004, 0.03) * (0.9 + 0.6 * sin(a * 5.0 + tA() * 1.5)) * 1.4;
    for (int i = 0; i < 4; i++) {
        float ma = tA() * 0.9 + float(i) * 1.5708;
        vec3 mp = vec3(cos(ma) * 0.205, 0.012 * sin(tA() * 2.0 + float(i)), sin(ma) * 0.205);
        g += glowFall(length(q - mp), 0.006, 0.05) * 5.0;
    }
    return vec4(mix(uC1, uC2, 0.45), g);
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
