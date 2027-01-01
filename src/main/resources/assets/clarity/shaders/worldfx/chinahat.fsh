#version 330 core
#ifndef VARIANT
#define VARIANT 1
#endif
in vec2 vUV;
in vec4 vColor;
in vec2 vAux;
in vec3 vPos;
out vec4 fragColor;

uniform float uTime;
uniform vec3 uC1, uC2;
uniform float uOpacity;
uniform vec3 uSun;
uniform vec3 uApex;
uniform vec3 uUp;
uniform float uH, uR;
uniform float uSpin;

const float PI = 3.14159265, TAU = 6.2831853;
float hash12(vec2 p) { vec3 p3 = fract(vec3(p.xyx) * 0.1031); p3 += dot(p3, p3.yzx + 33.33); return fract((p3.x + p3.y) * p3.z); }
float vnoise(vec2 p) { vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash12(i), hash12(i + vec2(1, 0)), f.x), mix(hash12(i + vec2(0, 1)), hash12(i + vec2(1, 1)), f.x), f.y); }
float pnoise(vec2 p, float per) { vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    vec2 i1 = vec2(mod(i.x + 1.0, per), i.y); i.x = mod(i.x, per);
    return mix(mix(hash12(i), hash12(vec2(i1.x, i.y)), f.x), mix(hash12(i + vec2(0, 1)), hash12(vec2(i1.x, i.y + 1.0)), f.x), f.y); }
float pfbm(vec2 p, float per) { return pnoise(p, per) * 0.55 + pnoise(p * 2.0 + vec2(0.0, 3.1), per * 2.0) * 0.3 + pnoise(p * 4.0 + vec2(0.0, 7.7), per * 4.0) * 0.15; }
vec3 hue(float h) { return clamp(abs(fract(h + vec3(0.0, 2.0, 1.0) / 3.0) * 6.0 - 3.0) - 1.0, 0.0, 1.0); }

void main() {
    int part = int(vAux.x + 0.5);
    vec3 V = normalize(-vPos);
    vec3 d = vPos - uApex;
    vec3 radial = d - uUp * dot(d, uUp);
    float rl = length(radial);
    radial = rl > 1e-5 ? radial / rl : vec3(1.0, 0.0, 0.0);
    vec3 N = normalize(radial * uH + uUp * uR);
    float facing = dot(N, V);
    bool under = facing < 0.0;
    if (under) N = -N;
    float ndv = abs(facing);
    float fres = pow(1.0 - ndv, 3.0);
    vec3 L = normalize(uSun);
    float diff = max(dot(N, L), 0.0);
    vec3 Hh = normalize(L + V);
    float spec = pow(max(dot(N, Hh), 0.0), 60.0);

    float a = vUV.x, t = vUV.y;
    float ang = a + uTime * uSpin;

    if (part == 1) {
        float y = vUV.y;
        float core = exp(-y * y * 6.0);
        vec3 c = mix(uC1, uC2, 0.5 + 0.5 * sin(ang * TAU));
        #if VARIANT == 7
        c = hue(ang + 0.1);
        #elif VARIANT == 2
        c = mix(vec3(1.0), c, 0.35);
        #endif
        float I = core * 1.2;
        fragColor = vec4(mix(c, vec3(1.0), 0.35 * core) * I, clamp(I * 0.9, 0.0, 1.0)) * uOpacity;
        return;
    }

    vec3 col; float alpha;
#if VARIANT == 1
    float g = 0.5 + 0.5 * sin(ang * TAU);
    col = mix(uC1, uC2, g);
    col *= 0.78 + 0.32 * diff;
    col += spec * 0.35 + fres * mix(uC1, uC2, 1.0 - g) * 0.5;
    alpha = mix(0.9, 0.5, t) + fres * 0.3;
#elif VARIANT == 2
    vec3 tint = mix(uC1, uC2, t);
    col = tint * 0.25 + vec3(1.0) * spec * 1.4 + fres * (mix(vec3(1.0), hue(a * 2.0 + fres), 0.25)) * 0.9;
    alpha = 0.16 + fres * 0.75 + spec * 0.5;
#elif VARIANT == 3
    float scan = smoothstep(0.85, 1.0, fract(t * 11.0 - uTime * 1.6));
    float grid = max(smoothstep(0.93, 1.0, fract(a * 24.0)), smoothstep(0.9, 1.0, fract(t * 6.0)));
    float flick = 0.88 + 0.12 * sin(uTime * 37.0) * sin(uTime * 13.0);
    col = uC1 * (0.35 + grid * 0.9 + scan * 1.2) + uC2 * fres * 1.2;
    alpha = (0.22 + grid * 0.5 + scan * 0.6 + fres * 0.6) * flick;
#elif VARIANT == 4
    float n = pfbm(vec2(a * 8.0 + uTime * 0.25, t * 2.5 - uTime * 0.35), 8.0);
    float band = smoothstep(0.35, 0.75, n);
    col = mix(uC1, uC2, smoothstep(0.2, 0.9, pnoise(vec2(a * 4.0 - uTime * 0.2, t * 1.5), 4.0)));
    col = col * (0.3 + 0.95 * band) + vec3(1.0) * pow(band, 4.0) * 0.18 + spec * 0.25;
    alpha = 0.35 + 0.55 * band + fres * 0.25;
#elif VARIANT == 5
    vec2 q = vec2(a * 10.0, t * 3.0);
    float neb = pfbm(q + vec2(uTime * 0.05 * 10.0, 0.0), 10.0);
    col = mix(vec3(0.02, 0.015, 0.05), mix(uC1, uC2, pnoise(q * 0.5 + 3.0, 5.0)), smoothstep(0.35, 0.85, neb) * 0.85);
    vec2 sc = floor(vec2(a * 70.0, t * 22.0));
    float s = hash12(sc);
    float star = step(0.93, s) * (0.6 + 0.4 * sin(uTime * (2.0 + s * 6.0) + s * 40.0));
    vec2 sf = fract(vec2(a * 70.0, t * 22.0)) - 0.5;
    col += vec3(1.0) * star * exp(-dot(sf, sf) * 30.0) * 1.6;
    col += spec * 0.3 + fres * uC2 * 0.6;
    alpha = 0.88;
#elif VARIANT == 6
    float n1 = pfbm(vec2(a * 9.0, t * 3.0 + uTime * 0.6), 9.0);
    float n2 = pfbm(vec2(a * 9.0 + 2.0, t * 3.0 - uTime * 0.5), 9.0);
    float arc = exp(-abs(n1 - 0.5) * 40.0) + exp(-abs(n2 - 0.5) * 50.0) * 0.7;
    col = mix(uC1, uC2, n2) * 0.18 + mix(uC1, vec3(1.0), 0.4) * arc * 1.6 + uC2 * fres * 0.8;
    alpha = 0.3 + arc * 0.8 + fres * 0.4;
#elif VARIANT == 7
    col = hue(ang) * (0.8 + 0.3 * diff) + spec * 0.35 + fres * 0.3;
    alpha = mix(0.88, 0.5, t) + fres * 0.3;
#else
    float rib = exp(-pow((fract(a * 12.0) - 0.5) * 2.0 / 0.07, 2.0) * 0.5);
    float ring = exp(-pow((fract(t * 4.0 + 0.5) - 0.5) / 0.06, 2.0));
    vec3 neon = mix(uC1, uC2, 0.5 + 0.5 * sin(ang * TAU));
    col = vec3(0.03, 0.03, 0.05) + neon * (rib * 1.5 + ring * 0.9) + neon * fres * 0.9 + spec * 0.3;
    alpha = 0.55 + rib * 0.4 + ring * 0.3 + fres * 0.3;
#endif
    if (under) { col *= 0.72; }
    alpha = clamp(alpha, 0.0, 1.0) * uOpacity;
    fragColor = vec4(col * alpha, alpha);
}
