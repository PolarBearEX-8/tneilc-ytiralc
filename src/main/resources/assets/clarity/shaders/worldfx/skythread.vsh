#version 330 core
// SPRAY: sparks of light dragged out of a Light Cut. One instance is one short thread.
uniform mat4  uViewProj;
uniform vec3  uRight, uUp, uFwd;
uniform float uT, uSeed, uSize, uFocal, uOpacity;
uniform vec3  uColor1, uColor2;        // linear
uniform vec3  uOrigin, uDir;           // relative to camera; uDir is where the hit was going

out vec2 vLocal;
flat out vec3 vCol;
flat out float vA;

vec3 hash33(vec3 p3) { p3 = fract(p3 * vec3(0.1031, 0.1030, 0.0973)); p3 += dot(p3, p3.yxz + 33.33); return fract((p3.xxy + p3.yxx) * p3.zyx); }
vec3 curl(vec3 p) {
    return vec3(cos(p.y * 1.7 + p.z) - sin(p.z * 1.3 - p.x * 0.6), cos(p.z * 1.5 + p.x) - sin(p.x * 1.2 - p.y * 0.7), cos(p.x * 1.6 + p.y) - sin(p.y * 1.4 - p.z * 0.8)) * 0.5;
}
vec3 gH, gH2;

vec3 path(float a) {
    vec3 d = normalize(uDir + 1e-4), s = normalize(cross(d, vec3(0.0, 1.0, 0.01))), u = cross(s, d);
    float th = gH.x * 6.2832, cone = 0.25 + 1.25 * gH.y;
    vec3 v = normalize(d * 0.55 + (s * cos(th) + u * sin(th)) * cone);
    float go = (0.45 + 1.15 * gH2.x * gH2.x) * (1.0 - exp(-a * 7.5));
    vec3 p = v * go + vec3(0.0, -1.7 * a * a, 0.0);
    p += curl(p * 2.6 + uSeed * 20.0 + a) * 0.17 * go;
    return uOrigin + p * uSize;
}

void cull() { gl_Position = vec4(2.0, 2.0, 2.0, 1.0); vLocal = vec2(0.0); vCol = vec3(0.0); vA = 0.0; }

void main() {
    gH = hash33(vec3(float(gl_InstanceID) * 0.618, uSeed * 97.0 + 3.0, float(gl_InstanceID) * 0.0137));
    gH2 = hash33(gH * 113.0 + 7.0);
    float a = uT;
    float life = 0.18 + 0.38 * gH2.z, u = a / life;
    if (a <= 0.0 || u > 1.0) { cull(); return; }
    float span = 0.035 + 0.045 * gH2.y;
    vec3 head = path(a), tail = path(max(a - span, 0.0)), along = head - tail, mid = (head + tail) * 0.5;
    float dd = length(mid), size = (0.0035 + 0.0080 * gH2.z * gH.z) * uSize, sz = max(size, 0.95 * dd / uFocal);
    vec3 vd = mid / max(dd, 1e-3), f = along - vd * dot(along, vd);
    float len = length(f);
    vec3 ax = len > 1e-4 ? f / len : uRight, side = normalize(cross(ax, vd));
    vec2 q = vec2((gl_VertexID & 1) == 1 ? 1.0 : -1.0, gl_VertexID >= 2 ? 1.0 : -1.0);
    vec3 hot = mix(uColor1, vec3(1.0), 0.65);
    vLocal = q;
    vCol = mix(mix(uColor2, uColor1, 0.75 - 0.5 * u), hot, 0.15 + 0.8 * exp(-a * 9.0)) * 0.42;
    vA = smoothstep(0.0, 0.01, a) * pow(1.0 - u, 1.4) * uOpacity * min(1.0, size / sz);
    gl_Position = uViewProj * vec4(mid + ax * q.x * (len * 0.5 + sz) + side * q.y * sz, 1.0);
}
