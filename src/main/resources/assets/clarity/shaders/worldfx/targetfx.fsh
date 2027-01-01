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

vec4 glow(vec3 c, float i) { i = max(i, 0.0); return vec4(c * i, min(1.0, i * 0.35)); }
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
        float core = exp(-y * y * 18.0), halo = exp(-y * y * 2.6) * 0.45;
        o = glow(hot(c, 0.35 + 0.5 * k) * core * 1.6 + c * halo, 1.0);
        o.a = min(1.0, core * 0.55 + halo * 0.25);
    } else if (part == 1) {
        float r = length(uv);
        float core = exp(-r * r * 14.0), halo = exp(-r * r * 3.0) * 0.5;
        vec2 a = abs(uv);
        float star = (exp(-a.x * 18.0) * exp(-a.y * 2.2) + exp(-a.y * 18.0) * exp(-a.x * 2.2)) * 0.35 * k;
        o = vec4(hot(c, 0.55) * core * 1.7 + c * (halo + star), min(1.0, core * 0.6 + halo * 0.2));
    } else if (part == 4) {
        float r = length(uv);
        if (r > 1.0) discard;
        float ang = atan(uv.y, uv.x);
        float swirl = ang * 2.0 + r * 9.0 - uTime * (2.0 + 9.0 * k);
        float bands = fbm(vec2(swirl * 0.9, r * 6.0));
        float disk = smoothstep(1.0, 0.75, r) * smoothstep(0.24, 0.42, r);
        float photon = ring(r, 0.3, 0.035);
        float hole = smoothstep(0.3, 0.22, r);
        vec3 col = mix(c, hot(c, 0.7), smoothstep(0.8, 0.3, r)) * disk * (0.3 + 1.1 * bands) + hot(c, 0.9) * photon * 2.2;
        float I = (disk * (0.4 + bands) + photon) * (1.0 + 1.2 * k);
        o = vec4(col * (1.0 + k), max(min(1.0, I * 0.4), hole * 0.95));
        o.rgb *= 1.0 - hole;
    } else if (part == 8) {
        float r = length(uv);
        float I = exp(-r * r * 4.5) * 1.2 + exp(-r * r * 30.0) * 1.5;
        o = vec4(hot(c, 0.6) * I, min(1.0, I * 0.3));
    } else if (part == 11) {
        vec2 p = uv * vec2(1.0, 0.55 / 0.55);
        vec2 q = vec2(max(abs(p.x) - 0.45, 0.0), p.y);
        float d = abs(length(q) - 0.42) - 0.11;
        float body = aa(d);
        float halo = exp(-max(d, 0.0) * 14.0) * 0.5;
        float sheen = 0.6 + 0.4 * sin(p.x * 3.0 + uTime * 2.0);
        o = vec4(hot(c, 0.25) * (body * sheen * 1.3) + c * halo, body * 0.75 + halo * 0.15);
    } else if (part == 12) {
        float r = length(uv);
        float core = smoothstep(0.42, 0.38, r);
        float ringI = ring(r, 0.46, 0.05) * (0.8 + 0.4 * fbm(vec2(atan(uv.y, uv.x) * 3.0 - uTime * 3.0, r * 4.0)));
        float halo = exp(-max(r - 0.45, 0.0) * 6.0) * 0.35 * step(0.4, r);
        o = vec4(hot(c, 0.6) * (ringI * 1.8 + halo) * (1.0 - core), max(core * 0.97, min(1.0, ringI * 0.4)));
    }
    fragColor = o * A;
}
