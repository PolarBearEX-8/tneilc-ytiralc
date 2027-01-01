#version 330 core
in vec2 vUV;
in vec4 vColor;
in vec2 vAux;
in vec3 vPos;
out vec4 fragColor;

uniform float uTime;
uniform int   uStyle;
uniform float uGlow;

float hash11(float p) { p = fract(p * 0.1031); p *= p + 33.33; p *= p + p; return fract(p); }
float hash12(vec2 p) { vec3 p3 = fract(vec3(p.xyx) * 0.1031); p3 += dot(p3, p3.yzx + 33.33); return fract((p3.x + p3.y) * p3.z); }
float vnoise(vec2 p) {
    vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash12(i), hash12(i + vec2(1, 0)), f.x), mix(hash12(i + vec2(0, 1)), hash12(i + vec2(1, 1)), f.x), f.y);
}
float noise1(float x) { float i = floor(x), f = fract(x); f = f * f * (3.0 - 2.0 * f); return mix(hash11(i), hash11(i + 1.0), f); }
float jag1(float x) { float i = floor(x); return mix(hash11(i), hash11(i + 1.0), fract(x)); }

vec3 tone(vec3 e) {
    float m = max(max(e.r, e.g), e.b);
    e = mix(e, vec3(m), smoothstep(1.2, 4.0, m) * 0.5);
    float k = m < 0.6 ? 1.0 : (0.6 + 0.4 * (1.0 - exp(-(m - 0.6) / 0.4))) / m;
    return e * k;
}

void main() {
    float a = clamp(vUV.x, 0.0, 1.0);
    float y = vUV.y;
    float d = vAux.x;
    float seed = vAux.y;
    vec3 c = vColor.rgb;
    float env = vColor.a * smoothstep(0.35, 1.3, length(vPos));

    if (uStyle == 1) {
        float ay = abs(y);
        float band = smoothstep(1.0, 0.7, ay);
        float hem = exp(-pow((ay - 0.78) * 10.0, 2.0)) * 0.18;
        float weave = 0.9 + 0.1 * vnoise(vec2(y * 14.0, d * 0.6 + seed * 9.0));
        vec3 col = c * weave + vec3(hem) * c;
        float al = band * 0.94 * env;
        fragColor = vec4(min(col, vec3(1.0)) * al, al);
        return;
    }

    vec3 e;
    float cov;

    if (uStyle == 2) {
        float h = clamp(y, 0.0, 1.0);
        float r1 = vnoise(vec2(d * 6.0 - uTime * 0.55, seed * 7.0));
        float r2 = vnoise(vec2(d * 15.0 + uTime * 0.8, 3.0 + seed));
        float rays = 0.3 + 0.7 * pow(clamp(r1 * 0.65 + r2 * 0.35, 0.0, 1.0), 1.7);
        rays *= 0.8 + 0.2 * sin(d * 3.7 + uTime * 2.2 + r1 * 3.0);
        float lift = smoothstep(0.0, 0.1, h);
        float body = exp(-h * 2.4) * lift * (1.0 - smoothstep(0.55, 1.0, h));
        float hem = exp(-pow((h - 0.08) * 14.0, 2.0));
        e = c * (body * 0.95 + hem * 0.75) * rays;
        cov = (body * 0.12 + hem * 0.08) * rays;
    } else if (uStyle == 3) {
        e = vec3(0.0); cov = 0.0;
        float settle = 0.3 + 0.7 * smoothstep(0.0, 0.12, a);
        for (int i = 0; i < 2; i++) {
            float fi = float(i);
            float clk = uTime * 13.0 + fi * 0.47 + seed * 5.0;
            float slot = floor(clk), fr = fract(clk);
            float j0 = (jag1(d * 3.1 + slot * 7.31 + fi * 31.0) - 0.5) * 0.9 + (jag1(d * 9.7 + slot * 3.17) - 0.5) * 0.35 + (jag1(d * 29.0 + slot) - 0.5) * 0.12;
            float j1 = (jag1(d * 3.1 + (slot + 1.0) * 7.31 + fi * 31.0) - 0.5) * 0.9 + (jag1(d * 9.7 + (slot + 1.0) * 3.17) - 0.5) * 0.35 + (jag1(d * 29.0 + slot + 1.0) - 0.5) * 0.12;
            float jy = clamp(mix(j0, j1, smoothstep(0.8, 1.0, fr)) * settle, -0.62, 0.62);
            float dy = y - jy;
            float w = 0.032 * (1.0 - 0.5 * a);
            float core = exp(-dy * dy / (w * w));
            float glow = exp(-dy * dy / (w * w * 45.0));
            float flick = 0.55 + 0.45 * hash11(slot * 1.7 + fi * 13.0 + seed * 3.0);
            float fall = 1.0 - smoothstep(0.65, 1.0, fr) * 0.35;
            e += (mix(c, vec3(1.0), 0.72) * core * 2.2 + c * glow * 0.45) * flick * fall;
            cov += (core * 0.35 + glow * 0.05) * flick;
        }
        e += c * exp(-y * y * 2.5) * 0.08;
    } else {
        float core = exp(-y * y * 26.0);
        float glow = exp(-y * y * 2.6);
        float run = 0.78 + 0.22 * sin(d * 2.4 - uTime * 7.0 + seed * 6.3);
        float grain = 0.8 + 0.2 * noise1(d * 5.0 - uTime * 3.0 + seed * 11.0);
        e = c * glow * 0.75 * run * grain + mix(c, vec3(1.0), 0.55) * core * 1.5 * (1.0 - 0.55 * a);
        cov = glow * 0.18 + core * 0.3;
    }
    float win = (uStyle == 2) ? 1.0 : clamp(1.0 - y * y, 0.0, 1.0);
    env *= win;
    fragColor = vec4(tone(e * uGlow) * env, clamp(cov, 0.0, 1.0) * env);
}
