#version 330 core
in vec3 vPos;
in vec2 vUV;
in vec4 vNormal;
in vec2 vAux;
out vec4 fragColor;

uniform vec3 uC1, uC2;
uniform vec3 uSun;
uniform float uDay;
uniform float uOpacity;
uniform float uSatin;

float hash12(vec2 p) { vec3 q = fract(vec3(p.xyx) * 0.1031); q += dot(q, q.yzx + 33.33); return fract((q.x + q.y) * q.z); }
float vnoise(vec2 p) {
    vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash12(i), hash12(i + vec2(1, 0)), f.x), mix(hash12(i + vec2(0, 1)), hash12(i + vec2(1, 1)), f.x), f.y);
}
vec3 shoulder(vec3 c) { return mix(c, 0.75 + 0.25 * (1.0 - exp(-(c - 0.75) * 4.0)), step(0.75, c)); }

void main() {
    float w = max(vNormal.w, 1e-4);
    vec2 cloth = vec2(vUV.x * w, vUV.y);
    float side = min(cloth.x, w - cloth.x), edge = min(side, vAux.x);
    float px = max(length(vec2(fwidth(vPos.x), length(fwidth(vPos.yz)))), 1e-5);
    float fe = max(fwidth(edge), 1e-6);
    float cover = clamp(edge / fe + 0.35, 0.0, 1.0);
    if (cover < 0.02) discard;

    vec3 v = normalize(-vPos), n = normalize(vNormal.xyz);
    if (dot(n, v) < 0.0) n = -n;
    vec3 L = normalize(uSun);

    float fine = smoothstep(0.0026, 0.0007, px);
    vec3 base = uC1 * (1.0 + 0.06 * fine * sin(cloth.x * 1500.0) * sin(cloth.y * 1500.0));
    base *= 0.94 + 0.10 * vnoise(cloth * 34.0 + vAux.y * 9.0);
    base *= mix(1.0, 0.80, smoothstep(0.0036, 0.0022, edge) * fine);
    base *= mix(0.72, 1.0, smoothstep(0.0, 0.07, vUV.y));
    float line = smoothstep(fe, -fe, abs(edge - 0.0085) - 0.0012) * min(1.0, 0.0020 / fe) * smoothstep(0.022, 0.050, w) * smoothstep(0.02, 0.05, vUV.y);
    base *= 1.0 - 0.35 * uSatin * line;
    line *= 1.0 - uSatin;
    vec3 alb = mix(base, uC2, line);
    float rough = mix(0.85, 0.6, line);

    vec3 sunCol = mix(vec3(0.34, 0.40, 0.62), vec3(1.0, 0.95, 0.86), uDay);
    vec3 skyCol = mix(vec3(0.20, 0.23, 0.36), vec3(0.50, 0.60, 0.78), uDay);
    vec3 gndCol = mix(vec3(0.10, 0.11, 0.14), vec3(0.34, 0.31, 0.26), uDay);
    float ndl = dot(n, L), ndv = clamp(dot(n, v), 1e-3, 1.0);
    vec3 direct = sunCol * clamp((ndl + 0.25) / 1.25, 0.0, 1.0);
    direct += sunCol * alb * 0.30 * clamp(-ndl, 0.0, 1.0);
    vec3 amb = mix(gndCol, skyCol, n.y * 0.5 + 0.5);
    vec3 c = alb * (direct * 0.85 + amb * 0.75);
    float fr = pow(1.0 - ndv, 5.0);
    vec3 F = vec3(0.04) + 0.96 * fr * (1.0 - rough * 0.6);
    vec3 dif = mix(mix(vec3(0.05, 0.055, 0.07), vec3(0.30, 0.30, 0.26), uDay), mix(vec3(0.10, 0.12, 0.2), vec3(0.62, 0.72, 0.9), uDay), n.y * 0.5 + 0.5);
    c += dif * F * 0.45;
    c += alb * 0.4 * pow(1.0 - ndv, 2.5) * (skyCol + sunCol * 0.4) * 0.6;
    vec3 K = normalize(vec3(-v.x, 0.0, -v.z) * 0.8 + vec3(0.0, 0.6, 0.0) + L * 0.25);
    c += mix(vec3(0.35, 0.45, 0.85), vec3(0.85, 0.92, 1.0), uDay) * clamp(dot(n, K), 0.0, 1.0) * pow(1.0 - ndv, 2.0) * 0.22;
    vec3 h = normalize(L + v);
    float ndh = clamp(dot(n, h), 0.0, 1.0), up = clamp(dot(reflect(-v, n), vec3(0.0, 1.0, 0.0)), 0.0, 1.0);
    vec3 gloss = sunCol * (0.22 * pow(ndh, 26.0) + 0.07 * pow(ndh, 6.0)) + skyCol * (0.20 * up * up + 0.20 * pow(ndv, 14.0));
    c += uSatin * gloss * mix(vec3(1.0), uC1 / max(max(uC1.r, uC1.g), max(uC1.b, 0.05)), 0.55);
    float a = cover * uOpacity;
    fragColor = vec4(shoulder(c) * a, a);
}
