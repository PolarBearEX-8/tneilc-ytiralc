#version 330 core
in vec3 vPos, vN;
in vec2 vUV, vAux;
out vec4 fragColor;
uniform int   uStyle;                  // 0 = Mirror Path, 1 = Glass Echo
uniform samplerCube uSky;
uniform sampler2D   uProbe, uScene;    // uScene: the frame so far, for the glass to bend
uniform int   uSkyOn;
uniform float uTime, uSeed, uOpacity;
uniform vec2  uTexel;
uniform vec3  uColor1, uColor2;        // linear
uniform vec3  uCamMod;                 // camera position mod 64, so the pattern stays put in the world
uniform vec3  uRight, uUp;

vec3 lin(vec3 c) { return pow(max(c, vec3(0.0)), vec3(2.2)); }
vec3 srgb(vec3 c) { return pow(max(c, vec3(0.0)), vec3(1.0 / 2.2)); }
float luma(vec3 c) { return dot(c, vec3(0.2126, 0.7152, 0.0722)); }
float hash13(vec3 p3) { p3 = fract(p3 * 0.1031); p3 += dot(p3, p3.zyx + 31.32); return fract((p3.x + p3.y) * p3.z); }
float vnoise3(vec3 p) {
    vec3 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    float a = mix(mix(hash13(i), hash13(i + vec3(1, 0, 0)), f.x), mix(hash13(i + vec3(0, 1, 0)), hash13(i + vec3(1, 1, 0)), f.x), f.y);
    float b = mix(mix(hash13(i + vec3(0, 0, 1)), hash13(i + vec3(1, 0, 1)), f.x), mix(hash13(i + vec3(0, 1, 1)), hash13(i + vec3(1, 1, 1)), f.x), f.y);
    return mix(a, b, f.z);
}
vec2 octUV(vec3 r) {
    vec3 d = r / (abs(r.x) + abs(r.y) + abs(r.z));
    vec2 p = d.xz;
    if (d.y < 0.0) p = (1.0 - abs(p.yx)) * vec2(p.x >= 0.0 ? 1.0 : -1.0, p.y >= 0.0 ? 1.0 : -1.0);
    return p * 0.5 + 0.5;
}
vec3 env(vec3 d, float lod) {
    if (uSkyOn == 1) return lin(textureLod(uSky, d, lod).rgb);
    vec4 a = textureLod(uProbe, octUV(d), lod + 1.0), c = textureLod(uProbe, octUV(d), 9.0);
    vec3 fall = srgb(mix(uColor2 * 0.10, mix(uColor2, uColor1, 0.6) * 0.45, smoothstep(-0.2, 0.9, d.y)));
    return lin(mix(fall, a.rgb + (1.0 - a.a) * c.rgb / max(c.a, 1e-4), smoothstep(0.0, 0.04, c.a)));
}
vec3 shoulder(vec3 c) { vec3 x = max(c - 0.6, 0.0); return min(c, vec3(0.6)) + x / (1.0 + x * 2.5); }

vec4 mirrorPath() {
    vec3 W = vPos + uCamMod;
    float age = vAux.x;
    float n = vnoise3(vec3(W.xz * 2.4, uSeed * 7.0)) * 0.6 + vnoise3(vec3(W.xz * 6.5, uSeed * 3.0)) * 0.4;
    float wide = mix(0.42, 1.0, smoothstep(0.0, 0.10, age)) * (0.45 + 0.85 * n);                 // spreads out just behind the feet
    float in_ = min(wide - abs(vUV.y), 1.0) - smoothstep(0.40, 1.0, age) * (0.45 + 0.9 * vnoise3(vec3(W.xz * 9.0, 2.0)));
    float cov = smoothstep(0.0, 0.10 + fwidth(in_), in_) * smoothstep(0.5, 0.9, vAux.y);
    if (cov < 0.004) discard;
    vec3 rd = normalize(vPos);
    float bev = 1.0 - smoothstep(0.0, 0.26, in_), run = exp(-age * 7.0);
    vec2 side = normalize(vN.xz + 1e-5);
    vec3 m = normalize(vec3(0.0, 1.0, 0.0) + vec3(side.x, 0.0, side.y) * (sign(vUV.y) * bev * 0.7 + sin(vUV.y * 9.0) * 0.16 * run)
           + vec3(-side.y, 0.0, side.x) * sin(vUV.x * 11.0 + uTime * 7.0) * 0.13 * run
           + 0.045 * vec3(vnoise3(vec3(W.xz * 3.0, uTime * 0.7)) - 0.5, 0.0, vnoise3(vec3(W.xz * 3.0 + 9.0, uTime * 0.7)) - 0.5) * 2.0);
    vec3 R = reflect(rd, m); R.y = abs(R.y) + 0.01;
    float fr = 0.35 + 0.65 * pow(1.0 - max(dot(m, -rd), 0.0), 3.0);
    vec3 c = env(R, 0.5) * fr * 2.0 + uColor2 * 0.012 + mix(uColor1, vec3(1.0), 0.5) * (bev * 0.10 + run * 0.16) * (0.4 + 3.0 * min(luma(env(vec3(0.0, 1.0, 0.0), 6.0)), 0.3));
    float al = cov * 0.95 * uOpacity;
    return vec4(srgb(shoulder(c)) * al, al);
}

// A glass copy of the runner, left standing where they were. UV runs 0..1 over each face of each limb.
vec4 glassEcho() {
    vec3 W = vPos + uCamMod, N = normalize(vN), rd = normalize(vPos);
    if (dot(N, rd) > 0.0) discard;                                                 // near sides only
    float age = vAux.x, s = pow(1.0 - age, 1.3) * smoothstep(0.0, 0.10, age);
    vec2 e2 = min(vUV, 1.0 - vUV) * vAux.y, sg = sign(vUV - 0.5);                  // distance to the edge of the face, in blocks
    float ed = min(e2.x, e2.y), bev = 1.0 - smoothstep(0.0, 0.055, ed);
    vec3 up = abs(N.y) > 0.8 ? vec3(0.0, 0.0, 1.0) : vec3(0.0, 1.0, 0.0), tang = normalize(cross(up, N)), bit = cross(N, tang);
    vec3 q = W * 5.0 + vec3(0.0, -uTime * 0.35, 0.0) + age * 2.0;
    vec2 g = vec2(vnoise3(q) - 0.5, vnoise3(q + 17.0) - 0.5) * (0.55 + 0.9 * age);
    vec3 n = normalize(N + (tang * g.x + bit * g.y) + (e2.x < e2.y ? tang * sg.x : bit * sg.y) * bev * 0.8);
    float gone = vnoise3(W * 4.0 + uSeed) * 0.7 + vnoise3(W * 11.0) * 0.3 - (1.15 - 1.3 * age);         // crumbles away from inside at the end
    if (gone > 0.0) discard;
    vec2 off = vec2(dot(n, uRight), dot(n, uUp)) * 0.13 * s / clamp(length(vPos) * 0.18, 0.6, 5.0);
    vec2 uv = gl_FragCoord.xy * uTexel;
    vec3 bg = vec3(lin(textureLod(uScene, clamp(uv + off * 0.95, uTexel, 1.0 - uTexel), 0.0).rgb).r, lin(textureLod(uScene, clamp(uv + off, uTexel, 1.0 - uTexel), 0.0).rgb).g,
                   lin(textureLod(uScene, clamp(uv + off * 1.05, uTexel, 1.0 - uTexel), 0.0).rgb).b);
    vec3 R = reflect(rd, n), hot = mix(uColor1, vec3(1.0), 0.5), front = env(R, 1.0);
    float fr = pow(1.0 - max(dot(n, -rd), 0.0), 3.0), avg = max(luma(env(vec3(0.0, 1.0, 0.0), 6.0)), 0.01);
    float glint = smoothstep(avg * 1.3, avg * 3.5, luma(front));
    vec3 c = bg * mix(vec3(1.0), mix(uColor2, uColor1, 0.6) * 0.75 + 0.30, 0.75 * s);
    c = mix(c, front * 1.1, clamp((0.16 + 0.75 * fr + 0.35 * glint) * s, 0.0, 1.0));
    c += hot * bev * bev * s * (0.05 + 0.55 * min(avg * 3.0, 0.5));
    c += hot * exp(gone * 26.0) * 0.55 * smoothstep(0.25, 0.6, age);
    return vec4(srgb(shoulder(c)), 1.0) * uOpacity;
}

void main() { fragColor = uStyle == 0 ? mirrorPath() : glassEcho(); }
