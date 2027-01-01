#version 330 core
in vec3 vPos, vL, vN;
in vec2 vUV, vAux;
out vec4 fragColor;

uniform sampler2D   uTex;
uniform samplerCube uSky;
uniform sampler2D   uProbe;
uniform int   uSkyOn, uStyle;
uniform float uT, uLife, uSeed, uTime, uHeight, uLight, uOpacity;
uniform vec3  uColor1, uColor2;        // linear
uniform vec3  uOrigin;
uniform vec4  uPush;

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

// When each point of the body lets go. The same function is in skykillp.vsh.
float release(vec3 l) {
    vec3 hit = vec3(-uPush.x, 0.0, -uPush.z) * 0.35 + vec3(0.0, uHeight * 0.66, 0.0);
    float n = vnoise3(l * 5.5 + uSeed * 31.0) * 0.55 + vnoise3(l * 13.0 + 5.3) * 0.30 + vnoise3(l * 31.0) * 0.15;
    return 0.35 + length((l - hit) * vec3(1.15, 1.0, 1.15)) * 1.35 + (n - 0.5) * 0.62;
}

vec4 body() {
    vec4 tex = texture(uTex, vUV);
    if (tex.a < 0.1) discard;
    vec3 rd = normalize(vPos), N = normalize(vN);
    if (dot(N, rd) > 0.0) N = -N;
    float shade = 0.62 + 0.38 * max(N.y, 0.0) + 0.10 * abs(N.x);
    vec3 skin = lin(tex.rgb) * shade * (0.25 + 0.75 * uLight) * (0.06 + env(vec3(N.x, abs(N.y) + 0.3, N.z), 5.0) * 3.4);
    vec3 hot = mix(uColor1, vec3(1.0), 0.6);
    vec3 col = skin;

    if (uStyle == 0) {
        float e = release(vL) - uT;                       // > 0 still here
        if (e < 0.0) discard;
        float turn = smoothstep(0.55, 0.04, e);           // skin gives way to sky just ahead of the edge
        vec3 w = vL * 7.0 + vec3(0.0, -uTime * 0.6, 0.0);
        vec3 n = normalize(N + 0.30 * turn * (vec3(vnoise3(w), vnoise3(w + 9.0), vnoise3(w + 17.0)) - 0.5));
        float fr = pow(1.0 - max(dot(n, -rd), 0.0), 3.0);
        vec3 glass = env(reflect(rd, n), 0.8) * (0.35 + 0.6 * fr) + env(normalize(rd * vec3(1.0, 0.0, 1.0) + vec3(0.0, 0.75, 0.0) + n * 0.6), 1.0) * 0.50;
        col = mix(skin, glass + skin * 0.12, turn);
        col += mix(uColor1, hot, 0.5) * (exp(-e * 14.0) * 0.30) + hot * exp(-e * 60.0) * 0.75;
    } else if (uStyle == 1) {
        if (vPos.y - uOrigin.y < 0.012 && uT > 0.9) discard;
        float m = smoothstep(0.05, 0.75, uT);
        vec3 w = (vPos - uOrigin) * vec3(5.0, 2.6, 5.0) + vec3(0.0, uTime * 1.6, 0.0);
        vec3 n = normalize(N + 0.22 * m * (vec3(vnoise3(w), 0.5, vnoise3(w + 9.0)) - 0.5));
        float fr = pow(1.0 - max(dot(n, -rd), 0.0), 3.0);
        vec3 R = reflect(rd, n); R.y = abs(R.y);
        vec3 liquid = env(R, 0.6) * (0.75 + 0.5 * fr) * mix(vec3(1.0), uColor1 + 0.35, 0.25) + uColor2 * 0.02;
        col = mix(skin, liquid, m);
    } else {
        float k = smoothstep(0.08, 0.55, uT), late = smoothstep(0.80, 1.02, uT);
        float fr = pow(1.0 - max(dot(N, -rd), 0.0), 2.5);
        col = mix(skin, env(reflect(rd, N), 1.5) * (0.05 + 1.1 * fr) + uColor2 * 0.006, k);       // light stops coming back out of it
        col += hot * late * late * 1.4;
    }
    return vec4(srgb(shoulder(col)), 1.0) * uOpacity;
}

vec4 puddle() {
    if (uStyle != 1) discard;
    float r = length(vUV), a = atan(vUV.y, vUV.x);
    float grow = smoothstep(0.35, 2.1, uT), dry = smoothstep(uLife - 1.7, uLife, uT);
    vec3 np = vec3(vUV * 2.6, uSeed * 9.0);
    float shape = (vnoise3(np) - 0.5) * 0.42 + (vnoise3(np * 2.3 + 4.0) - 0.5) * 0.16;
    float R = (0.72 + shape) * sqrt(grow);
    float in_ = R - r - dry * (0.35 + 0.9 * vnoise3(vec3(vUV * 6.0, 3.0)));
    float cov = smoothstep(0.0, 0.03 + fwidth(in_), in_);
    if (cov < 0.004) discard;
    vec3 rd = normalize(vPos);
    float bev = 1.0 - smoothstep(0.0, 0.10, in_);                                  // the raised lip of the liquid
    float wob = 0.05 * exp(-max(uT - 2.0, 0.0) * 0.8);
    vec2 rip = (vUV / max(r, 1e-3)) * sin(r * 26.0 - uT * 9.0) * wob;
    vec3 n = normalize(vec3(rip.x, 1.0, rip.y) + vec3(cos(a), 0.0, sin(a)) * bev * 0.9
                       + 0.05 * vec3(sin(vUV.y * 7.0 + uTime * 1.1), 0.0, sin(vUV.x * 6.0 - uTime * 0.9)));
    vec3 Rf = reflect(rd, n); Rf.y = abs(Rf.y) + 0.01;
    float fr = 0.35 + 0.65 * pow(1.0 - max(dot(n, -rd), 0.0), 3.0);
    vec3 col = env(Rf, 0.5) * fr * 1.35 + uColor2 * 0.012;
    col += mix(uColor1, vec3(1.0), 0.4) * bev * 0.10 * luma(env(vec3(0.0, 1.0, 0.0), 5.0)) * 4.0;
    float al = cov * 0.96 * uOpacity;
    return vec4(srgb(shoulder(col)) * al, al);
}

void main() { fragColor = vAux.x > 0.5 ? puddle() : body(); }
