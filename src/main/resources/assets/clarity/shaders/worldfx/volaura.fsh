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

#define BODY_IF (uP.z > 0.5)
#define FLOOR
#define BH uP.x
#define TM uTime

#if VARIANT == 0
#define BOUND_R (0.95 * uP.y)
#define STEPS 32
void fx(vec3 p, inout vec3 emit, inout float smoke) {
    float h = p.y / BH;
    float r = length(p.xz) / uP.y;
    float body = mix(0.40, 0.56, sin(sat(h) * PI));
    float tip = 1.0 - smoothstep(0.95, 1.7, h);
    vec3 q = vec3(p.x * 2.4, p.y * 1.05 - TM * 3.4, p.z * 2.4);
    float n = fbm(q);
    float n2 = vnoise(q * 2.3 + 11.0);
    float shellR = body * tip * (0.72 + 0.62 * n) + 0.06 * (1.0 - tip);
    float e = r - shellR;
    float fade = smoothstep(1.95, 1.2 + 0.5 * n2, h) * smoothstep(-0.02, 0.12, h);
    float shell = exp(-abs(e) * 15.0) * (0.45 + 1.0 * n2);
    float fill = smoothstep(0.08, -0.35, e) * 0.035;
    float d = (shell + fill) * fade * (1.0 + 0.6 * uP.w);
    vec3 c = mix(uC1, uC2, sat(h * 0.55 + n * 0.5 - 0.1));
    emit += (c * d + vec3(1.0) * d * d * 0.3) * 1.5;
}

#elif VARIANT == 1
#define BOUND_R (1.0 * uP.y)
#define STEPS 34
void fx(vec3 p, inout vec3 emit, inout float smoke) {
    float r = length(p.xz) / uP.y;
    vec3 q = vec3(p.x * 3.1, p.y * 1.7 - TM * 2.9, p.z * 3.1);
    float n = fbm(q);
    float n2 = vnoise(vec3(p.x * 1.6, TM * 0.7, p.z * 1.6));
    float ring = smoothstep(0.98, 0.45, r) * (0.25 + 0.75 * smoothstep(0.05, 0.45, r));
    float top = (0.3 + 1.0 * n) * (0.55 + 0.75 * n2) * ring * BH * 0.8 * (1.0 + 0.3 * uP.w);
    float d = smoothstep(top, top * 0.1, p.y) * ring * smoothstep(0.34, 0.62, n + ring * 0.12);
    float heat = d * (1.0 - sat(p.y / max(top, 0.01)) * 0.75);
    vec3 c = mix(uC2 * 0.7, uC1, smoothstep(0.15, 0.8, heat)) + vec3(1.0, 0.92, 0.7) * pow(heat, 4.0) * 0.5;
    emit += c * d * 2.1;
    vec3 g = vec3(p.x * 4.0, p.y * 2.2 - TM * 1.6, p.z * 4.0);
    vec3 id = floor(g), f = fract(g) - 0.5;
    vec3 o = hash33(id) - 0.5;
    float sp = step(0.86, hash13(id + 3.7)) * smoothstep(0.9, 0.2, r) * smoothstep(BH * 1.1, BH * 0.3, p.y);
    emit += uC1 * sp * glowFall(length(f - o * 0.6), 0.035, 0.3) * 14.0;
}

#elif VARIANT == 2
#define BOUND_R (1.25 * uP.y)
#define STEPS 30
void fx(vec3 p, inout vec3 emit, inout float smoke) {
    float r = length(p.xz) / uP.y;
    vec3 q = vec3(p.x * 1.5 + TM * 0.12, p.y * 2.6 - TM * 0.05, p.z * 1.5 - TM * 0.09);
    q.xz = rot(TM * 0.07 + r * 0.8) * q.xz;
    float n = fbm(q);
    float low = exp(-p.y * (3.2 - 1.3 * n)) * smoothstep(1.25, 0.25, r);
    float d = low * smoothstep(0.28, 0.75, n + low * 0.35);
    emit += mix(uC2, uC1, n) * d * 1.25;
    smoke += d * 0.55;
    vec3 g = vec3(p.x * 3.2, p.y * 3.2 + TM * 0.22, p.z * 3.2);
    g.xz = rot(TM * 0.16) * g.xz;
    vec3 id = floor(g), f = fract(g) - 0.5;
    vec3 o = hash33(id) - 0.5;
    float tw = 0.5 + 0.5 * sin(TM * (2.0 + 5.0 * o.x) + o.y * 40.0);
    float sp = step(0.72, hash13(id + 1.3)) * smoothstep(1.2, 0.5, r) * smoothstep(BH * 1.25, BH * 0.5, p.y) * tw * tw;
    emit += mix(uC1, vec3(1.0), 0.6) * sp * glowFall(length(f - o * 0.7), 0.022, 0.26) * 22.0;
}

#elif VARIANT == 3
#define BOUND_R (0.9 * uP.y)
#define STEPS 34
#define HAS_SETUP
vec4 gArc[5];
float gTw[5];
int gLive[5];
float gFrame;
void setup(vec3 ro, vec3 rd) {
    gFrame = floor(TM * 11.0);
    for (int k = 0; k < 5; k++) {
        float fk = float(k);
        float seed = fk * 17.3 + floor((TM + fk * 0.37) * (5.0 + fk * 1.7));
        gLive[k] = hash11(seed + 2.0) >= 0.22 ? 1 : 0;
        gArc[k] = vec4(seed, hash11(seed) * BH * 0.6, (0.55 + 0.45 * hash11(seed + 5.0)) * BH * 0.95, hash11(seed + 9.0) * 2.0 + fk * 1.2566);
        gTw[k] = (hash11(seed + 4.0) - 0.5) * 5.0;
    }
}
void fx(vec3 p, inout vec3 emit, inout float smoke) {
    float r = length(p.xz), th = atan(p.z, p.x);
    float frame = gFrame;
    for (int k = 0; k < 5; k++) {
        if (gLive[k] == 0) continue;
        float seed = gArc[k].x;
        float u = (p.y - gArc[k].y) / gArc[k].z;
        if (u <= 0.0 || u >= 1.0) continue;
        float inY = smoothstep(0.0, 0.08, u) * smoothstep(1.0, 0.92, u);
        if (inY <= 0.01) continue;
        float jag = (noise1(p.y * 9.0 + seed * 3.1 + frame * 1.9) - 0.5) * 1.5 + (noise1(p.y * 26.0 + seed + frame * 3.3) - 0.5) * 0.5;
        float a0 = gArc[k].w + u * gTw[k] + jag;
        float rr = (0.42 + 0.2 * noise1(p.y * 6.0 + seed) ) * uP.y * mix(1.0, 0.75, smoothstep(0.75, 1.0, p.y / BH));
        float da = th - a0; da -= TAU * floor(da / TAU + 0.5);
        float d = length(vec2(r - rr, r * da));
        float on = inY;
        core(d + (1.0 - on) * 0.2, uC1, 0.014);
        emit += mix(uC1, uC2, 0.5) * glowFall(d, 0.035, 0.45) * on * 4.5;
    }
    float hz = smoothstep(0.75, 0.3, r / uP.y) * smoothstep(BH * 1.15, BH * 0.6, p.y);
    emit += uC2 * hz * 0.10 * (0.6 + 0.4 * hash11(frame));
}

#elif VARIANT == 4
#define BOUND_R (0.95 * uP.y)
#define STEPS 34
void fx(vec3 p, inout vec3 emit, inout float smoke) {
    float h = p.y / BH;
    float r = length(p.xz) / uP.y;
    vec3 q = p;
    q.xz = rot(p.y * 1.7 - TM * 0.9) * q.xz;
    q = vec3(q.x * 2.3, q.y * 1.5 - TM * 1.1, q.z * 2.3);
    float n = fbm(q);
    float col = smoothstep(0.92, 0.25, r) * smoothstep(0.1, 0.34, r);
    float fade = smoothstep(1.55, 0.7, h) * smoothstep(-0.02, 0.1, h);
    float d = col * fade * smoothstep(0.48, 0.74, n + 0.18 * (1.0 - h));
    smoke += d * 3.4;
    float edge = smoothstep(0.44, 0.54, n + 0.18 * (1.0 - h)) * (1.0 - smoothstep(0.54, 0.7, n + 0.18 * (1.0 - h)));
    emit += mix(uC1, uC2, sat(h * 0.8)) * edge * col * fade * 2.3;
}

#elif VARIANT == 5
#define BOUND_R (0.9 * uP.y)
#define STEPS 30
void fx(vec3 p, inout vec3 emit, inout float smoke) {
    float h = p.y / BH;
    float r = length(p.xz) / uP.y, th = atan(p.z, p.x);
    float shaft = 0.5 + 0.5 * sin(th * 5.0 + TM * 0.5 + sin(th * 2.0 - TM * 0.3));
    shaft = pow(shaft, 3.0);
    float colm = smoothstep(0.9, 0.2, r) * smoothstep(1.75, 0.5, h);
    emit += mix(uC1, uC2, sat(h * 0.7)) * colm * (0.12 + 0.9 * shaft * smoothstep(0.15, 0.6, r));
    vec3 g = vec3(p.x * 3.4, p.y * 2.4 - TM * 0.8, p.z * 3.4);
    vec3 id = floor(g), f = fract(g) - 0.5;
    vec3 o = hash33(id) - 0.5;
    float sp = step(0.74, hash13(id + 8.1)) * smoothstep(0.9, 0.3, r) * smoothstep(1.7, 0.9, h) * smoothstep(0.0, 0.25, h);
    emit += mix(uC1, vec3(1.0), 0.5) * sp * glowFall(length(f - o * 0.7), 0.026, 0.3) * 16.0;
    float gr = sdRing(p - vec3(0.0, 0.02, 0.0), 0.62 * uP.y);
    core(gr, uC1, 0.012);
    emit += uC1 * glowFall(gr, 0.05, 0.4) * 1.6;
}

#elif VARIANT == 6
#undef BODY_IF
#define HAS_SURFACE
#define STEPS 1
void fx(vec3 p, inout vec3 emit, inout float smoke) {}
float hexEdge(vec2 p) {
    p.x *= 1.1547; p.y += mod(floor(p.x), 2.0) * 0.5;
    p = abs(fract(p) - 0.5);
    return abs(max(p.x * 1.5 + p.y, p.y * 2.0) - 1.0);
}
vec4 shell(vec3 p, vec3 rd, vec3 c, float R, float front) {
    vec3 n = normalize(p - c);
    float fres = pow(1.0 - abs(dot(n, rd)), 2.2);
    vec2 uv = vec2(atan(n.z, n.x) * 3.0, asin(clamp(n.y, -1.0, 1.0)) * 3.6) * 2.2;
    float e = hexEdge(uv + vec2(TM * 0.05, 0.0));
    float lines = smoothstep(0.09, 0.0, e) * smoothstep(1.0, 0.75, abs(n.y));
    float sweep = pow(0.5 + 0.5 * sin(n.y * 5.0 - TM * 1.6), 6.0);
    float rip = 0.0;
    if (uQ.x < 1.2) {
        float ang = acos(clamp(dot(n, normalize(uQ.yzw + vec3(0.0, 1e-4, 0.0))), -1.0, 1.0));
        float w = ang - uQ.x * 3.2;
        rip = exp(-w * w * 26.0) * (1.0 - uQ.x / 1.2);
    }
    float a = (fres * 0.85 + lines * (0.14 + 0.5 * fres + 0.45 * sweep) + rip * 1.4) * front;
    vec3 col = mix(uC1, uC2, sat(n.y * 0.5 + 0.5)) * a + vec3(1.0) * (pow(fres, 3.0) * 0.35 + rip * rip * 0.6) * front;
    return vec4(col, 0.0);
}
vec4 surface(vec3 ro, vec3 rd, float tn, float tf) {
    float R = 1.15 * uP.y * BH / 1.8;
    vec3 c = vec3(0.0, BH * 0.5, 0.0);
    vec3 oc = ro - c;
    float b = dot(oc, rd), cc = dot(oc, oc) - R * R, disc = b * b - cc;
    if (disc <= 0.0) return vec4(0.0);
    float sq = sqrt(disc), t0 = -b - sq, t1 = -b + sq;
    float tb = bodyHit(ro, rd, BH);
    vec4 o = vec4(0.0);
    if (t1 > 0.0 && t1 < tb && (ro + rd * t1).y > 0.0) o += shell(ro + rd * t1, rd, c, R, 0.45);
    if (t0 > 0.0 && (ro + rd * t0).y > 0.0) o += shell(ro + rd * t0, rd, c, R, 1.0);
    return o;
}

#else
#define BOUND_R (1.05 * uP.y)
#define STEPS 32
void fx(vec3 p, inout vec3 emit, inout float smoke) {
    float r = length(p.xz), th = atan(p.z, p.x);
    for (int k = 0; k < 3; k++) {
        float fk = float(k);
        float R = (0.62 + 0.1 * fk) * uP.y;
        float w = (1.5 + 0.35 * fk) * (mod(fk, 2.0) < 0.5 ? 1.0 : -1.0);
        float head = TM * w + fk * 2.1;
        float da = (th - head) * sign(w); da = mod(-da, TAU);
        float tail = 2.6;
        float u = da / tail;
        float yk = BH * (0.5 + 0.34 * sin(head * 0.7 + fk * 1.3 - da * sign(w) * 0.7 * 0.0));
        float yAt = BH * (0.5 + 0.34 * sin((head - da * sign(w)) * 0.7 + fk * 1.3));
        float d = length(vec2(r - R, p.y - yAt));
        vec3 c = mix(uC1, uC2, fk * 0.5);
        if (u < 1.0) {
            float fall = (1.0 - u) * (1.0 - u);
            core(d + u * 0.03, c, 0.016 * (1.0 - u * 0.8));
            emit += c * glowFall(d, 0.03 + 0.03 * u, 0.34) * fall * 3.2;
        }
        vec3 hp = vec3(cos(head) * R, yk, sin(head) * R);
        emit += mix(c, vec3(1.0), 0.6) * glowFall(length(p - hp), 0.045, 0.4) * 9.0;
    }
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
