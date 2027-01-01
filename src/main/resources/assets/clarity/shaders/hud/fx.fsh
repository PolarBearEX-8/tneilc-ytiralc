#version 330 core

in vec2 uv;
out vec4 fragColor;

uniform int   uStyle;
uniform float uTime;
uniform vec2  uRes;
uniform vec3  uAccent;
uniform vec3  uAccent2;

float hash(vec2 p) { return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453); }
float vnoise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1, 0)), u.x), mix(hash(i + vec2(0, 1)), hash(i + vec2(1, 1)), u.x), u.y);
}
float fbm(vec2 p) { float s = 0.0, a = 0.5; for (int i = 0; i < 4; i++) { s += a * vnoise(p); p = p * 2.03 + 7.1; a *= 0.5; } return s; }

void main() {
    float t = uTime;
    float aspect = uRes.x / max(uRes.y, 1.0);
    vec2 p = vec2(uv.x * aspect, 1.0 - uv.y);
    vec3 col = uAccent;
    float a = 0.0;

    if (uStyle == 1) {
        float v = sin(p.x * 3.2 + p.y * 2.1 - t * 0.5 + sin(p.y * 4.0 + t * 0.3) * 0.8);
        col = mix(uAccent, uAccent2, 0.5 + 0.5 * v);
        a = 0.75 + 0.25 * v;
    } else if (uStyle == 2) {
        float n = fbm(vec2(p.x * 1.4 - t * 0.06, p.y * 0.6 + t * 0.04));
        float centre = 0.5 + 0.25 * sin(p.x * 1.7 + t * 0.25) + (n - 0.5) * 0.5;
        float band = exp(-pow((p.y - centre) / 0.22, 2.0));
        col = mix(uAccent, uAccent2, smoothstep(0.3, 0.7, n));
        a = 0.2 + 0.8 * band * smoothstep(0.25, 0.7, n);
    } else if (uStyle == 3) {
        float g = 0.0;
        for (int k = 0; k < 2; k++) {
            float fk = float(k);
            float wave = 0.06 * sin(p.x * (3.0 + fk * 1.3) + t * (0.6 + fk * 0.25) + fk * 2.0)
                       + 0.03 * sin(p.x * 7.0 - t * 0.9 + fk);
            float q = (p.y + wave + fk * 0.09) * 5.5;
            float d = abs(fract(q) - 0.5) / 5.5;
            g += exp(-d * d / 0.00012) + 0.3 * exp(-d * d / 0.0025);
        }
        col = mix(uAccent, uAccent2, 0.5 + 0.5 * sin(p.x * 1.3 + p.y * 2.0 + t * 0.2));
        a = clamp(0.12 + g * 0.75, 0.0, 1.0);
    } else if (uStyle == 4) {
        float period = 4.5, ph = mod(t, period) / period;
        float pos = mix(-0.6, aspect + 0.6, smoothstep(0.0, 0.5, ph));
        float d = p.x - pos + (p.y - 0.5) * 0.6;
        float sheen = exp(-d * d / 0.006) * step(ph, 0.5);
        col = mix(uAccent, vec3(1.0), 0.6 * sheen);
        a = 0.25 + 0.75 * sheen;
    } else if (uStyle == 5) {
        float v = sin(p.x * 5.0 + t * 0.7) + sin((p.y * 4.0 + t * 0.5)) + sin((p.x + p.y) * 3.5 + t * 0.6)
                + sin(length(p - vec2(aspect * 0.5 + 0.3 * sin(t * 0.3), 0.5)) * 7.0 - t);
        col = mix(uAccent, uAccent2, 0.5 + 0.5 * sin(v * 1.2));
        a = 0.85;
    } else if (uStyle == 6) {
        vec2 q = p * 46.0;
        vec2 c = floor(q);
        float h = hash(c);
        vec2 o = vec2(hash(c + 3.1), hash(c + 7.7)) * 0.7 + 0.15;
        float d = length(fract(q) - o);
        float tw = 0.5 + 0.5 * sin(t * (1.0 + 2.0 * h) + h * 40.0);
        float star = step(0.82, h) * smoothstep(0.12, 0.0, d) * tw;
        col = mix(mix(uAccent, uAccent2, p.y), vec3(1.0), star);
        a = 0.25 + 0.75 * star;
    }
    fragColor = vec4(col, a);
}
