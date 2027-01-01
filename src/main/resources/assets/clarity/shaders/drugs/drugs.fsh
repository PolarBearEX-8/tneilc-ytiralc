#version 330 core

in vec2 uv;
out vec4 fragColor;

uniform sampler2D uScene;
uniform vec2  uSize;
uniform float uTime;
uniform float uAmt;
uniform int   uStyle;

vec3 rgb2hsv(vec3 c) {
    vec4 K = vec4(0.0, -1.0 / 3.0, 2.0 / 3.0, -1.0);
    vec4 p = mix(vec4(c.bg, K.wz), vec4(c.gb, K.xy), step(c.b, c.g));
    vec4 q = mix(vec4(p.xyw, c.r), vec4(c.r, p.yzx), step(p.x, c.r));
    float d = q.x - min(q.w, q.y);
    float e = 1.0e-10;
    return vec3(abs(q.z + (q.w - q.y) / (6.0 * d + e)), d / (q.x + e), q.x);
}

vec3 hsv2rgb(vec3 c) {
    vec3 p = abs(fract(c.xxx + vec3(1.0, 2.0 / 3.0, 1.0 / 3.0)) * 6.0 - 3.0);
    return c.z * mix(vec3(1.0), clamp(p - 1.0, 0.0, 1.0), c.y);
}

vec3 tex(vec2 p) { return texture(uScene, clamp(p, vec2(0.001), vec2(0.999))).rgb; }
float luma(vec3 c) { return dot(c, vec3(0.299, 0.587, 0.114)); }
vec3 hueShift(vec3 c, float h) { vec3 v = rgb2hsv(c); v.x = fract(v.x + h); return hsv2rgb(v); }
vec3 sat(vec3 c, float s) { return mix(vec3(luma(c)), c, s); }
float vignette(vec2 p, float k) { vec2 d = p - 0.5; return clamp(1.0 - k * dot(d, d) * 2.0, 0.0, 1.0); }
mat2 rot(float a) { float c = cos(a), s = sin(a); return mat2(c, -s, s, c); }

void main() {
    vec2  p   = uv;
    float t   = uTime;
    float a   = uAmt;
    float asp = uSize.x / max(uSize.y, 1.0);
    vec3  col;

    if (uStyle == 0) {
        vec2 w = vec2(sin(p.y * 12.0 + t * 1.3), cos(p.x * 10.0 + t * 1.1)) * 0.006 * a;
        float breathe = 1.0 + sin(t * 0.8) * 0.012 * a;
        vec2 q = (p - 0.5) / breathe + 0.5 + w;
        col = tex(q);
        col = hueShift(col, 0.08 * a * sin(t * 0.5 + (p.x + p.y) * 3.0));
        col = sat(col, 1.0 + 0.6 * a);
    } else if (uStyle == 1) {
        vec2 d = p - 0.5;
        float r = length(d * vec2(asp, 1.0));
        float ca = 0.012 * a * (0.4 + r);
        col = vec3(tex(p + d * ca).r, tex(p).g, tex(p - d * ca).b);
        float band = sin(luma(col) * 12.0 - t * 2.0 + r * 8.0) * 0.5 + 0.5;
        vec3 rainbow = hsv2rgb(vec3(fract(luma(col) * 1.5 + t * 0.15 + r), 0.8, 1.0));
        col = mix(col, col * rainbow * 1.6, 0.55 * a * band);
        col = sat(col, 1.0 + 0.8 * a);
    } else if (uStyle == 2) {
        vec2 q = p + vec2(sin(t * 0.6), cos(t * 0.45)) * 0.004 * a;
        vec3 c0 = tex(q);
        vec3 bl = vec3(0.0);
        for (int i = 0; i < 8; i++) {
            float an = 6.2832 * float(i) / 8.0;
            bl += tex(q + vec2(cos(an), sin(an)) * vec2(1.0 / asp, 1.0) * 0.007 * a);
        }
        bl /= 8.0;
        col = mix(c0, max(c0, bl), 0.6 * a);
        col = mix(col, col * vec3(0.92, 1.06, 0.9), 0.5 * a);
        col *= mix(1.0, vignette(p, 1.1), a);
        col = sat(col, 1.0 - 0.15 * a);
    } else if (uStyle == 3) {
        vec2 c = p - 0.5;
        c = rot(sin(t * 0.5) * 0.025 * a) * c;
        vec2 q = c + 0.5 + vec2(sin(t * 0.7) * 0.012 * a, 0.0);
        vec2 off = vec2(sin(t * 0.9), cos(t * 0.6)) * 0.014 * a;
        col = mix(tex(q), tex(q + off), 0.5 * a);
        vec3 bl = (tex(q + vec2(0.002, 0.0)) + tex(q - vec2(0.002, 0.0))
                 + tex(q + vec2(0.0, 0.002)) + tex(q - vec2(0.0, 0.002))) * 0.25;
        col = mix(col, bl, 0.4 * a);
        col *= mix(1.0, vignette(p, 1.3), a);
    } else if (uStyle == 4) {
        vec2 c = (p - 0.5) * vec2(asp, 1.0);
        float r  = length(c);
        float th = atan(c.y, c.x);
        float seg = 6.2832 / 8.0;
        float k = mod(th + t * 0.1, seg);
        k = abs(k - seg * 0.5);
        vec2 kc = vec2(cos(k), sin(k)) * r * (1.0 + 0.05 * sin(t * 1.5 - r * 10.0));
        vec3 kal = tex(kc / vec2(asp, 1.0) + 0.5);
        col = mix(tex(p), kal, 0.85 * a);
        col = hueShift(col, t * 0.08 * a + r * 0.6 * a);
        col = sat(col, 1.0 + 0.9 * a);
        col += hsv2rgb(vec3(fract(r * 2.0 - t * 0.3), 0.9, 1.0)) * 0.12 * a * smoothstep(0.2, 0.7, r);
    } else if (uStyle == 5) {
        vec2 c = p - 0.5;
        float r = length(c * vec2(asp, 1.0));
        float z = 1.0 - 0.18 * a * smoothstep(0.0, 0.7, r);
        vec3 acc = vec3(0.0);
        for (int i = 0; i < 6; i++) {
            float s = 1.0 - float(i) * 0.012 * a;
            acc += tex(c * z * s + 0.5);
        }
        col = acc / 6.0;
        vec2 q = c * z + 0.5;
        col = vec3(tex(q + c * 0.012 * a).r, col.g, tex(q - c * 0.012 * a).b);
        col = sat(col, 1.0 - 0.55 * a);
        col *= mix(1.0, vignette(p, 1.6), a);
    } else {
        float f = floor(t * 24.0);
        vec2 j = vec2(fract(sin(f * 12.9898) * 43758.5453) - 0.5,
                      fract(sin(f * 78.233) * 43758.5453) - 0.5) * 0.0015 * a;
        vec2 px = 1.0 / uSize;
        vec2 q = p + j;
        vec3 c0 = tex(q);
        vec3 nb = (tex(q + vec2(px.x, 0.0)) + tex(q - vec2(px.x, 0.0))
                 + tex(q + vec2(0.0, px.y)) + tex(q - vec2(0.0, px.y))) * 0.25;
        col = c0 + (c0 - nb) * 1.5 * a;
        col = (col - 0.5) * (1.0 + 0.35 * a) + 0.5;
        col = sat(col, 1.0 + 0.4 * a);
    }

    fragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
}
