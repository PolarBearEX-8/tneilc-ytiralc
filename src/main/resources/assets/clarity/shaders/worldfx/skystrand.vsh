#version 330 core
// LIGHT STRANDS: a long exposure of someone running. Each strand is SEG quads along the path they took.
uniform mat4  uViewProj;
uniform int   uN;                      // points in uPath, newest first
uniform vec4  uPath[48];               // xyz relative to camera, w = age 0..1
uniform float uTime, uSeed, uFocal, uOpacity, uWidth, uHeight;
uniform vec3  uColor1, uColor2;        // linear
const int SEG = 40;

out float vS;
out vec3 vCol;

float hash11(float p) { p = fract(p * 0.1031); p *= p + 33.33; p *= p + p; return fract(p); }
vec3 curl(vec3 p) {
    return vec3(cos(p.y * 1.7 + p.z) - sin(p.z * 1.3 - p.x * 0.6), cos(p.z * 1.5 + p.x) - sin(p.x * 1.2 - p.y * 0.7), cos(p.x * 1.6 + p.y) - sin(p.y * 1.4 - p.z * 0.8)) * 0.5;
}
vec4 onPath(float u) {                 // Catmull-Rom, so corners stay round
    float x = clamp(u, 0.0, 1.0) * float(uN - 1); int i = min(int(x), uN - 2); float f = x - float(i);
    vec4 a = uPath[max(i - 1, 0)], b = uPath[i], c = uPath[i + 1], d = uPath[min(i + 2, uN - 1)];
    return b + 0.5 * f * (c - a + f * (2.0 * a - 5.0 * b + 4.0 * c - d + f * (3.0 * (b - c) + d - a)));
}
vec4 strand(float u, vec3 h, float id) {
    vec4 p = onPath(u), q = onPath(u + 0.02), o = onPath(u - 0.02);
    vec3 t = o.xyz - q.xyz; t.y *= 0.3;
    vec3 s = normalize(cross(vec3(0.0, 1.0, 0.0), t) + vec3(1e-5, 0.0, 0.0));
    float a = max(p.w, 0.0);
    vec3 r = p.xyz + s * (h.x - 0.5) * uWidth + vec3(0.0, uHeight * (0.06 + 0.90 * h.y), 0.0);
    vec3 k = vec3(u * 5.0, h.x * 1.6, h.y * 2.2) + uSeed * 20.0;
    r += (s * sin(u * 11.0 + h.z * 6.3 + uTime * 0.9) * 0.05 + curl(k + uTime * 0.35) * 0.24) * smoothstep(0.0, 0.7, a);     // calm at the runner, loose behind
    r.y += 0.10 * a;
    return vec4(r, a);
}

void main() {
    int s = gl_InstanceID / SEG, j = gl_InstanceID - s * SEG;
    float id = float(s);
    vec3 h = vec3(hash11(id * 3.1 + 1.0 + uSeed * 50.0), hash11(id * 7.7 + 2.0), hash11(id * 5.3 + 3.0));
    float u = (float(j) + ((gl_VertexID & 1) == 1 ? 1.0 : 0.0)) / float(SEG), side = gl_VertexID >= 2 ? 1.0 : -1.0;
    vec4 p = strand(u, h, id);
    vec3 a = strand(max(u - 0.012, 0.0), h, id).xyz, b = strand(min(u + 0.012, 1.0), h, id).xyz;
    float dd = max(length(p.xyz), 1e-3), size = 0.004 + 0.012 * h.z * h.z * h.z, sz = max(size, 1.0 * dd / uFocal);
    vec3 vd = p.xyz / dd, n = normalize(cross(b - a + vec3(0.0, 1e-5, 0.0), vd));
    float end = 0.35 + 0.65 * hash11(id * 9.1 + 4.0), fade = pow(max(1.0 - p.w / end, 0.0), 1.3) * smoothstep(0.0, 0.05, p.w);
    float pulse = 0.55 + 1.6 * pow(0.5 + 0.5 * sin(u * 16.0 * (0.5 + h.y) + uTime * (3.0 + 4.0 * h.x) + h.z * 30.0), 6.0);
    vec3 hot = mix(uColor1, vec3(1.0), 0.65);
    vCol = mix(mix(uColor2, uColor1, 1.0 - p.w * 0.9), hot, 0.75 * exp(-p.w * 7.0) + 0.15 * pulse) * fade * pulse * (0.35 + 0.9 * h.z) * 0.62 * min(1.0, size / sz) * uOpacity * smoothstep(0.4, 1.4, dd);
    vS = side;
    gl_Position = uViewProj * vec4(p.xyz + n * side * sz * 1.6, 1.0);
}
