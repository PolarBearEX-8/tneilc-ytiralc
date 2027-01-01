#version 330 core
uniform mat4  uViewProj;
uniform vec3  uRight, uUp, uFwd;
uniform float uRainTime;
uniform float uRainSpeed;
uniform float uRainDensity;
uniform vec2  uCamCell;
uniform vec2  uCamFrac;
uniform int   uCells;
uniform int   uLayers;
uniform float uArea;
uniform vec2  uWind;
uniform float uSize, uLen, uSplashSize, uSplashTime;
uniform int   uSplash;
uniform sampler2D uHeight;
uniform vec2  uHmOff;
uniform float uHmCamY;
uniform int   uUseHeight;
uniform int   uHmSize;

out vec2 vUV;
out vec4 vData;

const float RAIN_CELL = 0.5;
const float RAIN_H = 30.0;
uint rpcg(uint v) { uint s = v * 747796405u + 2891336453u; uint w = ((s >> ((s >> 28u) + 4u)) ^ s) * 277803737u; return (w >> 22u) ^ w; }
vec4 rainStream(ivec2 c, int layer, out float speedK) {
    uint v = rpcg(uint(c.x & 0xFFFF) | (uint(c.y & 0xFFFF) << 16u));
    v = rpcg(v + uint(layer) * 2654435769u);
    uint a = rpcg(v), b = rpcg(a), d = rpcg(b), e = rpcg(d);
    const float K = 1.0 / 4294967296.0;
    speedK = 0.9 + 0.2 * float(e) * K;
    return vec4(0.12 + 0.76 * float(a) * K, 0.12 + 0.76 * float(b) * K, float(d) * K, float(v) * K);
}
float rainCycle(float phase, float speedK, out float period) {
    period = RAIN_H / (uRainSpeed * speedK);
    return fract(uRainTime / period + phase);
}

void hide() { gl_Position = vec4(2.0, 2.0, 2.0, 1.0); vUV = vec2(0.0); vData = vec4(0.0); }

vec2 column(vec2 rel) {
    if (uUseHeight == 0) return vec2(-1.62, 0.0);
    ivec2 hp = ivec2(floor(uHmOff + rel));
    if (hp.x < 0 || hp.y < 0 || hp.x >= uHmSize || hp.y >= uHmSize) return vec2(-1.62, 0.0);
    vec2 t = texelFetch(uHeight, hp, 0).rg;
    return vec2(t.r - uHmCamY, t.g);
}

void main() {
    int id = gl_InstanceID;
    int kind = id & 1;
    int rest = id >> 1;
    int layer = rest % uLayers;
    int cellIdx = rest / uLayers;
    int ci = cellIdx % uCells, cj = cellIdx / uCells;
    ivec2 off = ivec2(ci - uCells / 2, cj - uCells / 2);
    ivec2 cell = ivec2(uCamCell) + off;
    float speedK;
    vec4 st = rainStream(cell, layer, speedK);
    if (st.w >= uRainDensity - float(layer)) { hide(); return; }
    vec2 land = (vec2(off) + st.xy) * RAIN_CELL - uCamFrac;
    float dist = length(land);
    float edge = 1.0 - smoothstep(uArea * 0.82, uArea, dist);
    if (edge < 0.004) { hide(); return; }
    float T;
    float u = rainCycle(st.z, speedK, T);
    float V = RAIN_H / T;
    vec2 col = column(land);
    bool water = col.y > 0.5;
    float G = water ? col.x - 0.11 : col.x;
    vec2 c = vec2((gl_VertexID & 1) == 0 ? -1.0 : 1.0, (gl_VertexID & 2) == 0 ? -1.0 : 1.0);

    if (kind == 0) {
        float above = RAIN_H * (1.0 - u);
        float y = G + above;
        if (y > 40.0 || y < -40.0) { hide(); return; }
        vec2 xz = land - uWind * (above / V);
        vec3 p = vec3(xz.x, y, xz.y);
        vec3 vel = vec3(uWind.x, -V, uWind.y);
        vec3 axis = normalize(vel);
        float near = smoothstep(0.5, 1.8, length(p));
        vec3 side = normalize(cross(axis, p + vec3(1e-4)));
        float len = uLen * length(vel) * 0.030 * (0.85 + 0.3 * st.w);
        float wid = uSize * 0.010 * (0.8 + 0.4 * st.z) * max(1.0, length(p) * 0.03);
        float room = max(0.0, above);
        len = min(len, room * 0.5 + 0.02);
        vec3 w = p + side * (c.x * wid) + axis * (c.y * len);
        gl_Position = uViewProj * vec4(w, 1.0);
        vUV = c;
        float fadeIn = smoothstep(0.0, 0.06, u);
        vData = vec4(0.0, 0.0, edge * near * fadeIn, st.z);
        return;
    }
    float since = u * T;
    float age = since / (water ? 0.45 : uSplashTime);
    if (uSplash == 0 || age >= 1.0) { hide(); return; }
    vec3 g = vec3(land.x, G + 0.015, land.y);
    if (water) {
        float hgt = 0.09 * uSplashSize * sin(3.14159 * age) * (0.7 + 0.6 * st.w);
        vec3 pc = g + vec3(0.0, hgt + 0.01, 0.0);
        float s = 0.013 * uSplashSize;
        vec3 w = pc + uRight * (c.x * s) + uUp * (c.y * s * 1.6);
        gl_Position = uViewProj * vec4(w, 1.0);
        vUV = c;
        vData = vec4(2.0, age, edge * smoothstep(0.5, 1.8, length(g)), st.z);
        return;
    }
    float s = uSplashSize * 0.30 * (0.8 + 0.4 * st.w);
    vec3 w = g + vec3(c.x * s, 0.0, c.y * s);
    gl_Position = uViewProj * vec4(w, 1.0);
    vUV = c;
    vData = vec4(1.0, age, edge * smoothstep(0.5, 1.8, length(g)), st.z);
}
