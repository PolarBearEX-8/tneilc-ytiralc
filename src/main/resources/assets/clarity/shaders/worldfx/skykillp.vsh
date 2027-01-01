#version 330 core
uniform mat4 uViewProj;
uniform vec3 uRight, uUp, uFwd;
uniform sampler2D uTex;
uniform int   uStyle;
uniform float uT, uLife, uSeed, uTime, uScale, uOpacity;
uniform vec3  uColor1, uColor2;        // linear
uniform vec3  uOrigin;
uniform float uHeight;
uniform vec4  uBC[6];
uniform vec4  uBX[6];
uniform vec4  uBY[6];
uniform vec4  uBZ[6];
uniform vec4  uBT[6];
uniform float uBD[6];
uniform vec4  uPush;
uniform float uTexSize, uPx;
uniform vec4  uArmO[6];
uniform vec4  uArmI[6];

out vec2 vLocal;
flat out vec3 vCol;
flat out float vA;
uniform float uFocal;                  // screen pixels per radian

float hash13(vec3 p3) { p3 = fract(p3 * 0.1031); p3 += dot(p3, p3.zyx + 31.32); return fract((p3.x + p3.y) * p3.z); }
vec3 hash33(vec3 p3) { p3 = fract(p3 * vec3(0.1031, 0.1030, 0.0973)); p3 += dot(p3, p3.yxz + 33.33); return fract((p3.xxy + p3.yxx) * p3.zyx); }
float vnoise3(vec3 p) {
    vec3 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    float a = mix(mix(hash13(i), hash13(i + vec3(1, 0, 0)), f.x), mix(hash13(i + vec3(0, 1, 0)), hash13(i + vec3(1, 1, 0)), f.x), f.y);
    float b = mix(mix(hash13(i + vec3(0, 0, 1)), hash13(i + vec3(1, 0, 1)), f.x), mix(hash13(i + vec3(0, 1, 1)), hash13(i + vec3(1, 1, 1)), f.x), f.y);
    return mix(a, b, f.z);
}
// Same function as in skykill.fsh, so specks leave exactly where the body lets go.
float release(vec3 l) {
    vec3 hit = vec3(-uPush.x, 0.0, -uPush.z) * 0.35 + vec3(0.0, uHeight * 0.66, 0.0);
    float n = vnoise3(l * 5.5 + uSeed * 31.0) * 0.55 + vnoise3(l * 13.0 + 5.3) * 0.30 + vnoise3(l * 31.0) * 0.15;
    return 0.35 + length((l - hit) * vec3(1.15, 1.0, 1.15)) * 1.35 + (n - 0.5) * 0.62;
}
float release3(vec3 l) { return uStyle == 0 ? release(l) : uStyle == 1 ? 0.35 + 1.2 * clamp(l.y / max(uHeight, 0.5), 0.0, 1.0) : 0.10 + 0.34 * vnoise3(l * 3.2 + uSeed * 9.0) + 0.10 * vnoise3(l * 11.0); }
vec3 curl(vec3 p) {                    // cheap divergence-free drift
    return vec3(cos(p.y * 1.7 + p.z) - sin(p.z * 1.3 - p.x * 0.6), cos(p.z * 1.5 + p.x) - sin(p.x * 1.2 - p.y * 0.7), cos(p.x * 1.6 + p.y) - sin(p.y * 1.4 - p.z * 0.8)) * 0.5;
}

vec2 armPx(int fi, float s, float t, vec2 o, float dx, float dy, float dz, bool mirror) {
    if (mirror) { s = 1.0 - s; if (fi == 2) fi = 3; else if (fi == 3) fi = 2; }
    if (fi == 0) return vec2(o.x + dz + s * dx, o.y + dz + t * dy);
    if (fi == 1) return vec2(o.x + 2.0 * dz + dx + s * dx, o.y + dz + t * dy);
    if (fi == 2) return vec2(o.x + s * dz, o.y + dz + t * dy);
    if (fi == 3) return vec2(o.x + dz + dx + s * dz, o.y + dz + t * dy);
    if (fi == 4) return vec2(o.x + dz + s * dx, o.y + t * dz);
    return vec2(o.x + dz + dx + s * dx, o.y + t * dz);
}

float gRel;
vec3 gP0, gN, gH, gH2;                  // the thread being drawn, for path()

// Where a thread's head is, a seconds after it left the body. Neighbours share the same air, so they flow together.
vec3 path(float a) {
    vec3 l0 = gP0 - uOrigin;
    if (uStyle == 0) {
        vec3 q = l0 * vec3(1.5, 1.1, 1.5) + uSeed * 20.0, p = gP0 + gN * 0.03 * smoothstep(0.0, 0.3, a);
        float go = a * a / (0.45 + a);                                               // eases off the body, then runs
        vec3 wind = vec3(uPush.x, 0.0, uPush.z) * 1.35 + vec3(0.0, 0.95, 0.0);
        p += wind * go * (0.75 + 0.5 * gH.x);
        p += curl(q * 0.9 + wind * go * 0.8 + vec3(0.0, -a * 0.5, 0.0)) * 0.62 * go;
        p += curl(q * 2.3 + wind * go * 1.7 + a * 0.4) * 0.17 * go;
        return p;
    }
    if (uStyle == 1) {
        return uOrigin + vec3(l0.x * 1.3, l0.y * 0.30, l0.z * 1.3) + vec3(0.0, 0.32 * a + 0.12 * a * a, 0.0)
             + curl(gP0 * 1.6 + vec3(0.0, -a * 0.9, 0.0)) * 0.20 * a;
    }
    // Singularity: drawn off the body and wound into the point it collapses to
    vec3 c = uOrigin + vec3(0.0, uHeight * 0.58, 0.0), q = gP0 - c;
    float k = clamp(a / max(1.03 - gRel, 0.05), 0.0, 1.0), kk = k * k * (1.6 - 0.6 * k);
    float an = (3.4 * k + 7.0 * kk * k) * (uSeed < 0.5 ? 1.0 : -1.0);
    q *= 1.0 + (0.25 + 1.5 * vnoise3((gP0 - uOrigin) * 2.6 + 40.0)) * sin(k * 3.14159) * (1.0 - 0.4 * k);   // swings wide first
    q.y *= 1.0 - 0.75 * kk;                                                              // flattens into a disc
    q.xz = mat2(cos(an), -sin(an), sin(an), cos(an)) * q.xz;
    return c + q * (1.0 - kk);
}

void cull() { gl_Position = vec4(2.0, 2.0, 2.0, 1.0); vLocal = vec2(0.0); vCol = vec3(0.0); vA = 0.0; }

void main() {
    vec3 h = hash33(vec3(float(gl_InstanceID) * 0.618, uSeed * 97.0 + 3.0, float(gl_InstanceID) * 0.0137));
    vec3 h2 = hash33(h * 113.0 + 7.0);
    int b = 5;
    for (int i = 0; i < 6; i++) if (h.x <= uBZ[i].w) { b = i; break; }
    vec3 C = uBC[b].xyz, X = uBX[b].xyz, Y = uBY[b].xyz, Z = uBZ[b].xyz;
    vec3 hs = vec3(uBC[b].w, uBX[b].w, uBY[b].w);
    float dx = uBT[b].z, dy = uBT[b].w, dz = uBD[b];
    float aFB = dx * dy, aSide = dz * dy, aTB = dx * dz, tot = 2.0 * (aFB + aSide + aTB);
    float pick = h.y * tot;
    float s = h2.x, t = h2.y;
    vec3 f; vec2 px; vec3 N; int fi;
    float U = uBT[b].x, V = uBT[b].y;
    if (pick < aFB)                       { f = vec3(-1.0 + 2.0 * s, -1.0 + 2.0 * t, -1.0); px = vec2(U + dz + s * dx, V + dz + t * dy); N = -Z; fi = 0; }
    else if (pick < 2.0 * aFB)            { f = vec3(1.0 - 2.0 * s, -1.0 + 2.0 * t, 1.0);   px = vec2(U + 2.0 * dz + dx + s * dx, V + dz + t * dy); N = Z; fi = 1; }
    else if (pick < 2.0 * aFB + aSide)    { f = vec3(-1.0, -1.0 + 2.0 * t, 1.0 - 2.0 * s);  px = vec2(U + s * dz, V + dz + t * dy); N = -X; fi = 2; }
    else if (pick < 2.0 * (aFB + aSide))  { f = vec3(1.0, -1.0 + 2.0 * t, -1.0 + 2.0 * s);  px = vec2(U + dz + dx + s * dz, V + dz + t * dy); N = X; fi = 3; }
    else if (pick < 2.0 * (aFB + aSide) + aTB) { f = vec3(-1.0 + 2.0 * s, -1.0, 1.0 - 2.0 * t); px = vec2(U + dz + s * dx, V + t * dz); N = -Y; fi = 4; }
    else                                  { f = vec3(-1.0 + 2.0 * s, 1.0, -1.0 + 2.0 * t);  px = vec2(U + dz + dx + s * dx, V + t * dz); N = Y; fi = 5; }
    vec3 P0 = C + X * hs.x * f.x + Y * hs.y * f.y + Z * hs.z * f.z;
    vec3 l0 = P0 - uOrigin;
    float rel = release3(l0);
    if (uT < rel) { cull(); return; }
    float a = uT - rel;
    float ts = uTexSize > 0.0 ? uTexSize : 64.0;
    vec4 tx = textureLod(uTex, (floor(px) + 0.5) / ts, 0.0);
    float adx = (b == 2 || b == 3) ? 4.0 : dx;
    for (int k = 0; k < 2; k++) {
        vec4 A = k == 0 ? uArmO[b] : uArmI[b];
        if (A.x < 0.0) continue;
        vec4 at = textureLod(uTex, (floor(armPx(fi, s, t, A.xy, adx, dy, dz, A.w > 0.5)) + 0.5) / ts, 0.0);
        if (at.a > 0.5) { tx = at; P0 += N * A.z * uPx; break; }
    }
    if (tx.a < 0.1) { cull(); return; }
    vec3 base = pow(tx.rgb, vec3(2.2));
    vec3 hot = mix(uColor1, vec3(1.0), 0.6);
    gRel = rel; gP0 = P0; gN = N; gH = h; gH2 = h2;
    float life, span, size, big = h2.z * h2.z, alpha;
    vec3 tint;
    if (uStyle == 0) {
        life = 1.1 + 2.0 * h2.y * h2.y;
        span = 0.10 + 0.22 * h.y;
        size = 0.0035 + 0.0085 * big;
        tint = mix(mix(base, uColor1, 0.80), hot, 0.10 + 0.75 * exp(-a * 5.0)) * (0.55 + 0.9 * exp(-a * 4.0));
        alpha = smoothstep(0.0, 0.10, a);
    } else if (uStyle == 1) {
        cull(); return;                // the melt is all surface, nothing floats off it
        life = 1.6 + 1.4 * h.z; span = 0.35; size = 0.004 + 0.007 * big;
        tint = mix(uColor1, hot, 0.2);
        alpha = smoothstep(0.0, 0.4, a) * 0.42;
    } else {
        life = 1.05 - rel; if (h.x > 0.40) { cull(); return; }
        span = 0.10 + 0.10 * h.y; size = 0.0030 + 0.0060 * big;
        tint = mix(uColor1, hot, 0.15 + 0.6 * pow(clamp(a / life, 0.0, 1.0), 3.0));
        alpha = smoothstep(0.0, 0.22, a) * (1.0 - 0.80 * smoothstep(0.35, 0.95, a / life));
    }
    float u = a / life;
    if (u > 1.0) { cull(); return; }
    alpha *= uStyle == 2 ? smoothstep(1.0, 0.92, u) : pow(1.0 - u, 1.5);

    vec3 head = path(a), tail = path(max(a - span, 0.0));
    vec3 along = head - tail, mid = (head + tail) * 0.5;
    float dd = length(mid), real = size * uScale, sz = max(real, 0.95 * dd / uFocal);
    vec3 vd = mid / max(dd, 1e-3), flat_ = along - vd * dot(along, vd);
    float len = length(flat_);
    vec3 ax = len > 1e-4 ? flat_ / len : uRight, side = normalize(cross(ax, vd));
    vec2 q2 = vec2((gl_VertexID & 1) == 1 ? 1.0 : -1.0, gl_VertexID >= 2 ? 1.0 : -1.0);
    vLocal = q2;
    vCol = tint * (uStyle == 2 ? 0.010 : 0.075);          // thousands overlap, so each one is faint
    vA = alpha * uOpacity * min(1.0, real / sz) * mix(1.0, 0.55, clamp(len / 0.5, 0.0, 1.0));
    gl_Position = uViewProj * vec4(mid + ax * q2.x * (len * 0.5 + sz) + side * q2.y * sz, 1.0);
}
