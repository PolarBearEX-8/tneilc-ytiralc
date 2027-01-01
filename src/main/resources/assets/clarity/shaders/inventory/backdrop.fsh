#version 330 core
in vec2 uv;
out vec4 fragColor;

uniform sampler2D uBlur, uSharp;
uniform int   uHasBlur, uStyle, uMode;
uniform float uTime, uAmount, uDim, uVignette, uStrength, uAspect, uShadow, uCover;
uniform vec2  uTexel;
uniform vec3  uAccent, uAccent2;
uniform vec4  uPanel;

float hash12(vec2 p) { vec3 p3 = fract(vec3(p.xyx) * 0.1031); p3 += dot(p3, p3.yzx + 33.33); return fract((p3.x + p3.y) * p3.z); }
float vnoise(vec2 p) { vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash12(i), hash12(i + vec2(1, 0)), f.x), mix(hash12(i + vec2(0, 1)), hash12(i + vec2(1, 1)), f.x), f.y); }
float fbm(vec2 p) { float s = 0.0, a = 0.5; for (int i = 0; i < 4; i++) { s += a * vnoise(p); p = p * 2.03 + 7.1; a *= 0.5; } return s / 0.9375; }

vec3 blurred(vec2 p) {
    if (uHasBlur == 0) return texture(uSharp, p).rgb;
    vec2 o = uTexel * 6.0;
    vec3 c = texture(uBlur, p).rgb * 0.36;
    c += (texture(uBlur, p + vec2(o.x, 0.0)).rgb + texture(uBlur, p - vec2(o.x, 0.0)).rgb
        + texture(uBlur, p + vec2(0.0, o.y)).rgb + texture(uBlur, p - vec2(0.0, o.y)).rgb) * 0.12;
    c += (texture(uBlur, p + o).rgb + texture(uBlur, p - o).rgb
        + texture(uBlur, p + vec2(o.x, -o.y)).rgb + texture(uBlur, p + vec2(-o.x, o.y)).rgb) * 0.04;
    return c;
}

float roundedBox(vec2 p, vec2 b, float r) { vec2 q = abs(p) - b + r; return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r; }

void main() {
    vec2 p = vec2((uv.x - 0.5) * uAspect, uv.y - 0.5);
    float t = uTime;
    vec3 col = blurred(uv);
    col *= 1.0 - uDim;

    vec3 light = vec3(0.0);
    if (uStyle == 1) {
        for (int i = 0; i < 3; i++) {
            float fi = float(i);
            vec2 c = vec2(sin(t * (0.09 + fi * 0.03) + fi * 2.1) * 0.5 * uAspect, cos(t * (0.07 + fi * 0.02) + fi * 1.3) * 0.35);
            float r = 0.42 + 0.08 * sin(t * 0.2 + fi);
            light += mix(uAccent, uAccent2, 0.5 + 0.5 * sin(fi * 1.7 + t * 0.13)) * exp(-dot(p - c, p - c) / (r * r));
        }
        light *= 0.75;
    } else if (uStyle == 2) {
        vec2 q = p * 1.6 + vec2(t * 0.02, -t * 0.015);
        float n = fbm(q + vec2(fbm(q + 3.1), fbm(q + 7.7)) * 1.6 + t * 0.03);
        light = mix(uAccent2, uAccent, smoothstep(0.35, 0.85, n)) * smoothstep(0.3, 0.9, n);
    } else if (uStyle == 3) {
        float w1 = sin(p.x * 3.0 + t * 0.5 + sin(p.y * 2.0 + t * 0.3) * 1.5);
        float band = smoothstep(0.6, 1.0, w1 * 0.5 + 0.5);
        light = mix(uAccent2, uAccent, uv.y) * band * 0.8;
    }
    col = 1.0 - (1.0 - col) * (1.0 - light * 0.45 * uStrength);
    if (uStyle == 4) col += (hash12(gl_FragCoord.xy + fract(t * 7.0) * 113.0) - 0.5) * 0.06 * uStrength;

    float vig = smoothstep(1.2, 0.2, length(p * vec2(0.9, 1.15)));
    col *= mix(1.0, vig, 0.6 * uVignette);

    if (uShadow > 0.0) {
        vec2 c = (uPanel.xy + uPanel.zw) * 0.5, b = (uPanel.zw - uPanel.xy) * 0.5;
        vec2 q = (uv - c - vec2(0.0, -0.008)) * vec2(uAspect, 1.0);
        float d = roundedBox(q, b * vec2(uAspect, 1.0), 0.01);
        col *= 1.0 - uShadow * exp(-max(d, 0.0) * 28.0) * smoothstep(-0.02, 0.004, d);
    }
    col += (hash12(gl_FragCoord.xy) - 0.5) / 255.0;

    if (uMode == 1) {
        vec3 sharp = texture(uSharp, uv).rgb;
        fragColor = vec4(mix(sharp, col, uAmount), 1.0) * uCover;
        return;
    }
    fragColor = vec4(col * uAmount, uAmount);
}
