#version 330 core

uniform mat4 uViewProj;
uniform sampler2D uInst;
uniform sampler2D uIndex;
uniform int   uIndexBase;
uniform int   uBlades;
uniform vec3  uOrigin;
uniform vec3  uCamW;
uniform vec4  uWind;
uniform float uTime;
uniform vec2  uFade;
uniform float uHeightK;
uniform float uPixK;
uniform int   uPushN;
uniform vec4  uPushA[24];
uniform vec4  uPushB[24];

out vec3 vN;
out vec3 vPos;
out float vS;
out vec3 vCol;
out vec2 vLight;
out float vVar;

const int   ROW[15]  = int[15](0, 0, 1,  0, 1, 1,  1, 1, 2,  1, 2, 2,  2, 2, 3);
const float SIDE[15] = float[15](-1.0, 1.0, -1.0,  1.0, 1.0, -1.0,  -1.0, 1.0, -1.0,  1.0, 1.0, -1.0,  -1.0, 1.0, 0.0);
const float ROWS[4]  = float[4](0.0, 0.42, 0.76, 1.0);

uint pcg(uint v) { uint s = v * 747796405u + 2891336453u; uint w = ((s >> ((s >> 28u) + 4u)) ^ s) * 277803737u; return (w >> 22u) ^ w; }
float rnd(inout uint s) { s = pcg(s); return float(s) * (1.0 / 4294967296.0); }

void cull() { gl_Position = vec4(2.0, 2.0, 2.0, 1.0); vN = vec3(0.0, 1.0, 0.0); vPos = vec3(0.0); vS = 0.0; vCol = vec3(0.0); vLight = vec2(0.0); vVar = 0.0; }

void main() {
    int ii = uIndexBase + gl_InstanceID;
    int iid = int(texelFetch(uIndex, ivec2(ii % 1024, ii / 1024), 0).r + 0.5);
    vec4 a = texelFetch(uInst, ivec2((iid % 256) * 2, iid / 256), 0);
    vec4 b = texelFetch(uInst, ivec2((iid % 256) * 2 + 1, iid / 256), 0);
    int flags = int(a.w + 0.5);
    int kind = flags & 3;
    int walls = (flags >> 2) & 15;
    float skyL = float((flags >> 6) & 15) / 15.0, blkL = float((flags >> 10) & 15) / 15.0;
    bool free2 = ((flags >> 14) & 1) == 1;

    int blade = gl_VertexID / 15, v = gl_VertexID - blade * 15;
    vec3 base = a.xyz + uOrigin;
    float dist = length(base + vec3(0.5, 0.0, 0.5));
    float lod = clamp(1.0 - (dist - 8.0) / max(uFade.y - 8.0, 1.0), 0.0, 1.0);
    float keep = mix(0.35, 1.0, lod);
    int count = int(ceil(float(uBlades) * keep));
    if (blade >= count) { cull(); return; }
    float grow = 1.0 - smoothstep(uFade.x, uFade.y, dist);
    if (grow <= 0.001) { cull(); return; }

    uint s = pcg(floatBitsToUint(b.w) ^ uint(blade) * 2654435761u);
    vec2 lo = vec2((walls & 2) != 0 ? 0.14 : 0.03, (walls & 8) != 0 ? 0.14 : 0.03);
    vec2 hi = vec2((walls & 1) != 0 ? 0.86 : 0.97, (walls & 4) != 0 ? 0.86 : 0.97);
    vec2 rxz = mix(lo, hi, vec2(rnd(s), rnd(s)));
    float hr = rnd(s);
    float h = kind == 0 ? mix(0.07, 0.19, hr) : kind == 1 ? mix(0.32, 0.66, hr) : mix(0.80, 1.45, hr);
    h *= uHeightK * mix(0.78, 1.0, rnd(s));
    h = min(h, kind == 2 ? 1.92 : (free2 ? 1.85 : 0.95));
    h *= grow;
    float facing = rnd(s) * 6.2831853;
    float lean = mix(0.04, 0.20, rnd(s)), leanA = rnd(s) * 6.2831853;
    float r4 = rnd(s), r5 = rnd(s), w0r = rnd(s);
    vVar = rnd(s);

    vec3 P0 = base + vec3(rxz.x, 0.0, rxz.y);
    vec3 wp = P0 + uCamW;
    float T = uTime, ws = uWind.z;
    vec2 wd = uWind.xy;
    float along = dot(wp.xz, wd), across = dot(wp.xz, vec2(-wd.y, wd.x));
    float gust = 0.5 + 0.5 * sin(along * 0.11 - T * (0.9 + 0.6 * ws) + sin(across * 0.07 + T * 0.13) * 2.3);
    gust = mix(1.0, gust * gust * 1.6 + 0.2, uWind.w);
    float sheet = 0.5 + 0.5 * sin(along * 0.9 - T * (2.2 + 1.2 * ws) + sin(across * 0.5 + T * 0.4) * 1.5);
    float ph = dot(wp.xz, vec2(1.37, 0.91)) + r4 * 6.28;
    vec2 O = wd * ws * (0.12 + 0.32 * gust + 0.12 * sheet * gust) * 0.42 * h;
    O += vec2(sin(T * (2.0 + r4 * 1.2) + ph), sin(T * (1.7 + r5 * 1.0) + ph * 1.3 + 1.7)) * (0.012 + 0.03 * ws) * h * (0.4 + 0.6 * gust);
    O += vec2(cos(leanA), sin(leanA)) * lean * h;
    for (int i = 0; i < uPushN; i++) {
        vec3 pa = uPushA[i].xyz;
        float dy = P0.y - pa.y;
        if (dy < -0.6 || dy > 1.4) continue;
        vec2 dv = P0.xz - pa.xz;
        float dd = length(dv), r = uPushA[i].w;
        float k = (1.0 - smoothstep(r * 0.35, r + 0.42, dd)) * uPushB[i].x;
        if (k <= 0.0) continue;
        vec2 dir = dd > 1e-3 ? dv / dd : vec2(cos(facing), sin(facing));
        O += dir * k * h * 1.15;
    }
    float ol = length(O);
    if (ol > 0.93 * h) O *= 0.93 * h / ol;
    float tipY = sqrt(max(h * h - dot(O, O), 0.0144 * h * h));
    vec3 P2 = P0 + vec3(O.x, tipY, O.y);
    vec3 P1 = P0 + vec3(O.x * 0.12, tipY * 0.86, O.y * 0.12);
    vec2 wlo = base.xz + 0.05, whi = base.xz + 0.95;
    if ((walls & 1) != 0) { P2.x = min(P2.x, whi.x); P1.x = min(P1.x, whi.x); }
    if ((walls & 2) != 0) { P2.x = max(P2.x, wlo.x); P1.x = max(P1.x, wlo.x); }
    if ((walls & 4) != 0) { P2.z = min(P2.z, whi.y); P1.z = min(P1.z, whi.y); }
    if ((walls & 8) != 0) { P2.z = max(P2.z, wlo.y); P1.z = max(P1.z, wlo.y); }

    float t = ROWS[ROW[v]];
    vec3 B = (1.0 - t) * (1.0 - t) * P0 + 2.0 * t * (1.0 - t) * P1 + t * t * P2;
    vec3 Tg = 2.0 * (1.0 - t) * (P1 - P0) + 2.0 * t * (P2 - P1);
    vec3 W = vec3(cos(facing), 0.0, sin(facing));
    W = normalize(W - Tg * dot(W, Tg) / max(dot(Tg, Tg), 1e-6) + vec3(1e-4, 0.0, 0.0));
    float w0 = mix(0.022, 0.042, w0r) * (kind == 2 ? 1.25 : 1.0) / sqrt(keep);
    w0 = max(w0, dist * uPixK * 0.75);
    float w = w0 * (1.0 - 0.82 * pow(t, 1.4));
    float sd = SIDE[v];
    vec3 pos = B + W * sd * w * 0.5;
    vec3 N = normalize(cross(W, Tg) + vec3(0.0, 1e-4, 0.0));
    N = normalize(N + W * sd * 0.45);

    vN = N;
    vPos = pos;
    vS = t;
    vCol = b.rgb;
    vLight = vec2(skyL, blkL);
    gl_Position = uViewProj * vec4(pos, 1.0);
}
