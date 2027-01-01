#version 330 core
in vec2 vUV;
in vec4 vColor;
in vec2 vAux;
out vec4 fragColor;

uniform float uTime;

const float PI = 3.14159265, TAU = 6.2831853;
float hash11(float p) { p = fract(p * 0.1031); p *= p + 33.33; p *= p + p; return fract(p); }
float hash12(vec2 p) { vec3 p3 = fract(vec3(p.xyx) * 0.1031); p3 += dot(p3, p3.yzx + 33.33); return fract((p3.x + p3.y) * p3.z); }
float vnoise(vec2 p) { vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash12(i), hash12(i + vec2(1, 0)), f.x), mix(hash12(i + vec2(0, 1)), hash12(i + vec2(1, 1)), f.x), f.y); }
float fbm(vec2 p) { return vnoise(p) * 0.5 + vnoise(p * 2.03 + 7.1) * 0.3 + vnoise(p * 4.1 + 3.3) * 0.2; }
float ring(float r, float R, float w) { float x = (r - R) / w; return exp(-x * x); }
float aa(float d) { float w = fwidth(d) * 0.8 + 1e-4; return smoothstep(w, -w, d); }
vec3 hot(vec3 c, float k) { return mix(c, vec3(1.0), clamp(k, 0.0, 1.0)); }

void main() {
    int part = int(vAux.x + 0.5);
    float k = vAux.y;
    vec2 uv = vUV;
    vec3 c = vColor.rgb;
    float A = vColor.a;
    vec4 o = vec4(0.0);

    if (part == 0) {
        float y = uv.y;
        float core = exp(-y * y * 10.0), halo = exp(-y * y * 2.2) * 0.5;
        o = vec4(hot(c, 0.45 * (1.0 - k)) * core * 1.5 + c * halo, core * 0.5 + halo * 0.15);
    } else if (part == 1) {
        float r = length(uv);
        float core = exp(-r * r * 22.0), halo = exp(-r * r * 3.5) * 0.55;
        float sw = k > 0.5 ? 0.25 * fbm(vec2(atan(uv.y, uv.x) * 2.0 + uTime * 2.0, r * 5.0 - uTime * 3.0)) * exp(-r * r * 6.0) : 0.0;
        o = vec4(hot(c, 0.7) * core * 1.8 + c * (halo + sw), min(1.0, core * 0.7 + halo * 0.2));
    } else if (part == 2) {
        bool topCap = uv.y > 1.0;
        vec2 p = topCap ? vec2(uv.x, uv.y - 1.05) : uv;
        float fibres = fbm(p * vec2(18.0, 26.0) + k * 3.1) * 0.25 + 0.75;
        float light = topCap ? 0.55 : mix(1.15, 0.5, p.y) * (0.75 + 0.25 * sin(p.x * PI));
        float rib = smoothstep(0.035, 0.0, min(p.x, 1.0 - p.x)) + (topCap ? 0.0 : smoothstep(0.02, 0.0, abs(p.y - 0.5)) * 0.6);
        float rim = smoothstep(0.05, 0.0, p.y) * (topCap ? 0.0 : 1.0);
        vec3 col = c * light * fibres + hot(c, 0.6) * rim * 0.6;
        col = mix(col, col * 0.35, rib * 0.7);
        float alpha = 0.82 + 0.12 * light;
        o = vec4(col * 1.25, alpha);
    } else if (part == 3) {
        float r = length(uv * vec2(1.6, 1.0) - vec2(0.0, -0.1));
        float n = vnoise(vec2(uv.x * 3.0 + k * 9.0, uv.y * 4.0 - uTime * 6.0));
        float I = exp(-r * r * 6.0) * (0.7 + 0.5 * n);
        o = vec4(hot(c, 0.65) * I * 2.0, min(1.0, I * 0.6));
    } else if (part == 4) {
        float r = length(uv);
        float I = exp(-r * r * 3.2) * 0.75 + exp(-r * r * 14.0) * 0.4;
        o = vec4(c * I, I * 0.12);
    } else if (part == 5) {
        float ribs = smoothstep(0.06, 0.0, abs(fract(uv.x * 12.0) - 0.5) - 0.44) * 0.5;
        float bands = smoothstep(0.03, 0.0, abs(uv.y - 0.12)) + smoothstep(0.03, 0.0, abs(uv.y - 0.88));
        float light = 0.55 + 0.6 * sin(uv.y * PI) * (0.85 + 0.15 * fbm(uv * vec2(30.0, 12.0)));
        vec2 g = vec2(fract(uv.x * 4.0), uv.y);
        float glyph = step(0.38, g.y) * step(g.y, 0.62) * step(0.3, g.x) * step(g.x, 0.7)
                    * step(0.5, hash12(floor(vec2(g.x * 6.0 + floor(uv.x * 4.0) * 7.0, g.y * 8.0))));
        vec3 col = c * light * 1.2;
        col = mix(col, col * 0.25, ribs * 0.8 + bands * 0.8 + glyph * 0.75);
        o = vec4(col, 0.9);
    } else if (part == 6) {
        o = vec4(c, 1.0);
    } else if (part == 8) {
        float v = uv.y;
        float rimGlow = smoothstep(0.7, 1.0, v);
        float canals = smoothstep(0.08, 0.0, abs(fract(uv.x * 8.0) - 0.5) - 0.42) * (1.0 - v) * 0.6;
        float gonads = smoothstep(0.25, 0.0, abs(v - 0.35)) * step(0.5, fract(uv.x * 4.0 + 0.25)) * 0.5;
        float spots = step(0.86, hash12(floor(vec2(uv.x * 40.0, v * 12.0)))) * 0.4;
        float I = 0.18 + rimGlow * (0.9 + 0.6 * k) + canals + gonads + spots;
        vec3 col = mix(c, hot(c, 0.5), rimGlow);
        o = vec4(col * I, 0.18 + rimGlow * 0.25);
    } else if (part == 9) {
        float frill = 0.75 + 0.25 * sin(uv.x * 40.0 + uTime * 2.0 + k * 3.0);
        float e = aa(abs(uv.y) - frill);
        o = vec4(c * (0.5 + 0.5 * (1.0 - abs(uv.y))) * e, 0.3 * e);
    } else if (part == 10) {
        float mode = floor(k * 0.5);
        float heat = k - mode * 2.0;
        float y = uv.y * 5.0;
        float edge = 1.0 - smoothstep(0.5, 1.0, abs(uv.y));
        float core = exp(-y * y * 1.6);
        float glow = exp(-y * y * 0.16) * edge;
        float I = 1.0;
        if (mode > 0.5) {
            float p = fract((uv.x - uTime * 4.6) / 2.6);
            float pulse = pow(p, 9.0) * smoothstep(1.0, 0.965, p);
            I = 0.42 + 2.4 * pulse;
            heat = max(heat, pulse * 0.8);
        }
        vec3 col = hot(c, 0.2 + 0.7 * heat) * core * (1.3 + 1.5 * heat) + c * glow * (0.7 + 0.7 * heat);
        o = vec4(col * I, (core * 0.6 + glow * 0.22) * min(I, 1.4));
    } else if (part == 11) {
        float r = length(uv);
        float w = fwidth(r) + 1e-4;
        float dotc = smoothstep(0.26 + w, 0.26 - w, r);
        float ringc = smoothstep(0.1 + w, 0.1 - w, abs(r - 0.58));
        float glow = exp(-r * r * 4.0) * (0.35 + 0.9 * k);
        float I = dotc * (1.3 + k) + ringc * 0.9 + glow;
        o = vec4(hot(c, 0.35 + 0.5 * k) * I, min(1.0, (dotc + ringc) * 0.65 + glow * 0.12));
    } else if (part == 12) {
        float r = length(uv);
        float core = exp(-r * r * 40.0), halo = exp(-r * r * 6.0) * 0.45;
        float sharp = k > 0.5 ? 1.6 : 1.0;
        float star = (exp(-abs(uv.y) * 38.0 * sharp) * exp(-uv.x * uv.x * 3.0) + exp(-abs(uv.x) * 38.0 * sharp) * exp(-uv.y * uv.y * 3.0)) * 0.55;
        float edge = 1.0 - smoothstep(0.75, 1.0, r);
        float I = (core * 2.2 + halo + star) * edge;
        o = vec4(hot(c, 0.8) * core * 2.2 * edge + c * (halo + star) * edge, min(1.0, (core * 0.8 + halo * 0.15 + star * 0.3) * edge));
    } else if (part == 13) {
        vec2 a = abs(uv);
        float d = abs(a.x + a.y - 0.78);
        float w = fwidth(a.x + a.y) * 1.2 + 0.03;
        float line = smoothstep(w, 0.0, d);
        o = vec4(hot(c, 0.3) * line * 1.4, line * 0.35);
    }
    fragColor = o * A;
}
