#version 330 core
// UPDRAFT: silk strands of light that lift off the ground and wind up around whoever jumped. SEG quads per strand.
uniform mat4  uViewProj;
uniform vec3  uOrigin;
uniform float uT, uSeed, uSize, uFocal, uOpacity;
uniform vec3  uColor1, uColor2;        // linear
const int SEG = 26;
out float vS;
out vec3 vCol;

float hash11(float p) { p = fract(p * 0.1031); p *= p + 33.33; p *= p + p; return fract(p); }
vec3 curl(vec3 p) {
    return vec3(cos(p.y * 1.7 + p.z) - sin(p.z * 1.3 - p.x * 0.6), cos(p.z * 1.5 + p.x) - sin(p.x * 1.2 - p.y * 0.7), cos(p.x * 1.6 + p.y) - sin(p.y * 1.4 - p.z * 0.8)) * 0.5;
}
vec3 at(float s, vec3 h) {             // s: how far along its climb
    float dir = uSeed < 0.5 ? 1.0 : -1.0, y = 0.02 + s * s * (1.25 + 0.95 * h.y);
    float r = (0.62 + 0.40 * h.z) * (1.0 + 0.30 * s) * (1.0 - 0.55 * s * s) + 0.35 * (1.0 - s) * (1.0 - s);       // sweeps in along the floor first
    float th = h.x * 6.2832 + dir * (3.6 + 1.2 * h.z) * s;
    vec3 p = vec3(cos(th) * r, y, sin(th) * r);
    return p + curl(p * 1.3 + uSeed * 20.0) * 0.13 * s;
}
void main() {
    int k = gl_InstanceID / SEG, j = gl_InstanceID - k * SEG;
    float id = float(k);
    vec3 h = vec3(hash11(id * 3.1 + 1.0 + uSeed * 50.0), hash11(id * 7.7 + 2.0), hash11(id * 5.3 + 3.0));
    float t = uT - 0.22 * hash11(id * 9.1 + 5.0), head = 1.25 * (1.0 - exp(-max(t, 0.0) * 2.7)), len = 0.42 + 0.30 * h.y;
    float u = (float(j) + ((gl_VertexID & 1) == 1 ? 1.0 : 0.0)) / float(SEG), side = gl_VertexID >= 2 ? 1.0 : -1.0;
    float s = clamp(head - u * len, 0.0, 1.0);
    if (t <= 0.0) { gl_Position = vec4(2.0, 2.0, 2.0, 1.0); vS = 0.0; vCol = vec3(0.0); return; }
    vec3 p = uOrigin + at(s, h) * uSize, a = at(min(s + 0.012, 1.0), h), b = at(max(s - 0.012, 0.0), h);
    float dd = max(length(p), 1e-3), size = (0.005 + 0.016 * h.z * h.z) * uSize, sz = max(size, dd / uFocal);
    vec3 n = normalize(cross(a - b, p / dd));
    float fade = smoothstep(0.0, 0.10, u) * pow(1.0 - u, 1.2) * smoothstep(1.0, 0.72, s) * smoothstep(0.0, 0.10, s) * (1.0 - smoothstep(0.75, 1.45, uT));
    vec3 hot = mix(uColor1, vec3(1.0), 0.65);
    vCol = mix(mix(uColor2, uColor1, 1.0 - u), hot, 0.70 * exp(-u * 5.0)) * fade * (0.45 + 0.9 * h.y) * 0.95 * min(1.0, size / sz) * uOpacity;
    vS = side;
    gl_Position = uViewProj * vec4(p + n * side * sz * 1.6, 1.0);
}
