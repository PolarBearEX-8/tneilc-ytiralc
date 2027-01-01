#version 330 core
in vec2 uv;
out vec4 outColor;

uniform float uTime;
uniform vec2  uRes;
uniform float uMargin;
uniform int   uStyle;

float noise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    vec4 cx = i.x + vec4(0.0, 1.0, 0.0, 1.0);
    vec4 cy = i.y + vec4(0.0, 0.0, 1.0, 1.0);
    vec4 h = fract(cx * 0.1031) + fract(cy * 0.1030);
    h = fract(h * (h + 33.33) + cx * 0.0973 + cy * 0.1099);
    h = fract(h * (h + 19.19) * 1.618);
    vec2 a = mix(h.xz, h.yw, f.x);
    return mix(a.x, a.y, f.y);
}

const mat2 ROT = mat2(1.616, 1.212, -1.212, 1.616);

float fbm3(vec2 p) {
    float v = 0.5 * noise(p); p = ROT * p + 17.0;
    v += 0.25  * noise(p);    p = ROT * p + 17.0;
    v += 0.125 * noise(p);
    return v * (1.0 / 0.875);
}

float fbm4(vec2 p) {
    float v = 0.5 * noise(p); p = ROT * p + 17.0;
    v += 0.25   * noise(p);   p = ROT * p + 17.0;
    v += 0.125  * noise(p);   p = ROT * p + 17.0;
    v += 0.0625 * noise(p);
    return v * (1.0 / 0.9375);
}

float fbm5(vec2 p) {
    float v = 0.5 * noise(p); p = ROT * p + 17.0;
    v += 0.25    * noise(p);  p = ROT * p + 17.0;
    v += 0.125   * noise(p);  p = ROT * p + 17.0;
    v += 0.0625  * noise(p);  p = ROT * p + 17.0;
    v += 0.03125 * noise(p);
    return v * (1.0 / 0.96875);
}

float silk(vec2 p, float t) {
    vec2 q = vec2(fbm3(p + vec2(0.0, t * 0.05)), fbm3(p + vec2(5.2, 1.3) - t * 0.04));
    vec2 r = vec2(fbm4(p + 3.0 * q + vec2(1.7, 9.2) + t * 0.03), fbm4(p + 3.0 * q + vec2(8.3, 2.8)));
    float f = fbm5(p + 2.5 * r);
    float ridge = 1.0 - abs(f * 2.0 - 1.0);
    float r2 = ridge * ridge, r4 = r2 * r2;
    return r4 * r4 * 0.30 + f * f * 0.07;
}

float hash21(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float aurora(vec2 p, float t) {
    float v = 0.0;
    for (int i = 0; i < 3; i++) {
        float fi = float(i);
        float base = -0.20 + 0.15 * fi
                   + 0.13 * sin(p.x * (1.1 + 0.3 * fi) + t * (0.10 + 0.03 * fi) + fi * 2.1)
                   + 0.10 * (fbm3(vec2(p.x * 1.3 + fi * 7.0, t * 0.05)) - 0.5);
        float d = p.y - base;
        float dd = max(d, 0.0);
        float below = max(-d, 0.0);
        float curtain = smoothstep(-0.02, 0.0, d) * (exp(-dd * 6.0) * 1.0 + exp(-dd * 1.6) * 0.10)
                      + exp(-below * 26.0) * 0.45 * (1.0 - smoothstep(-0.02, 0.0, d));
        float r = fbm3(vec2(p.x * 13.0 + fi * 3.7, t * 0.16 + fi));
        float rays = 0.2 + 1.1 * r * r;
        float fade = 0.5 + 0.5 * sin(p.x * (1.7 + 0.4 * fi) - t * 0.06 + fi * 2.4);
        v += curtain * rays * (0.44 - 0.08 * fi) * (0.25 + 0.75 * fade);
    }
    return v;
}

float nebula(vec2 p, vec2 suv, float t) {
    vec2 w = vec2(fbm3(p * 1.7 + t * 0.02), fbm3(p * 1.7 - vec2(3.1, t * 0.015)));
    float n = fbm5(p * 1.1 + vec2(t * 0.015, -t * 0.01) + 0.7 * w);
    float v = pow(smoothstep(0.26, 0.80, n), 1.5) * 0.78;
    float pitch = uRes.y * (26.0 / 1080.0);
    vec2 g = suv * uRes / pitch;
    vec2 id = floor(g), f = fract(g);
    float h = hash21(id);
    if (h > 0.88) {
        vec2 c = vec2(hash21(id + 7.1), hash21(id + 3.3)) * 0.7 + 0.15;
        float d = length(f - c) * pitch;
        float tw = 0.55 + 0.45 * sin(t * (1.5 + 3.0 * h) + h * 60.0);
        v += exp(-d * d * 0.55) * 0.9 * tw;
    }
    return v;
}

float contours(vec2 p, float t) {
    float f = fbm4(p * 1.3 + vec2(t * 0.025, t * 0.012));
    float k = f * 13.0;
    float dist = 0.5 - abs(fract(k) - 0.5);
    float fw = max(fwidth(k), 1e-4);
    float line = 1.0 - smoothstep(0.0, fw * 1.3, dist);
    float glow = exp(-dist / (fw * 7.0)) * 0.22;
    return (line * 0.55 + glow) * (0.35 + 0.65 * smoothstep(0.25, 0.75, f)) + f * 0.04;
}

float rain(vec2 p, float t) {
    float v = fbm3(p * 1.2 + vec2(0.0, t * 0.03)) * 0.06;
    for (int layer = 0; layer < 2; layer++) {
        float cols = layer == 0 ? 46.0 : 27.0;
        float x = p.x * cols;
        float id = floor(x);
        float h = hash21(vec2(id, float(layer) * 17.0));
        if (h < 0.62) continue;
        float spd = 0.10 + 0.22 * hash21(vec2(id, 3.0 + float(layer)));
        float u = p.y * (0.9 + 0.6 * h) + t * spd + h * 9.0;
        float tail = pow(1.0 - fract(u), 9.0);
        float fx = abs(fract(x) - 0.5);
        float wpx = fwidth(x);
        float core = 1.0 - smoothstep(wpx * 0.5, wpx * 1.6, fx);
        v += core * tail * (layer == 0 ? 0.45 : 0.6);
    }
    return v;
}

float bokeh(vec2 p, float t) {
    float v = 0.0;
    for (int i = 0; i < 22; i++) {
        float fi = float(i);
        vec2 h = vec2(hash21(vec2(fi, 1.3)), hash21(vec2(fi, 7.9)));
        float r = 0.05 + 0.11 * hash21(vec2(fi, 4.4));
        vec2 c = (h - 0.5) * vec2(2.1, 1.25)
               + 0.12 * vec2(sin(t * 0.07 + fi * 1.7), cos(t * 0.05 + fi * 2.3));
        float d = length(p - c);
        float disk = 1.0 - smoothstep(r * 0.82, r, d);
        float rim = smoothstep(r * 0.65, r * 0.95, d) * disk;
        float b = 0.09 + 0.14 * hash21(vec2(fi, 9.1));
        v += (disk * 0.75 + rim * 0.5) * b;
    }
    return v;
}

void main() {
    vec2 suv = (uv - 0.5) * (1.0 + 2.0 * uMargin) + 0.5;
    float aspect = uRes.x / uRes.y;
    vec2 p = (suv - 0.5) * vec2(aspect, 1.0);
    float t = uTime;
    float v;

    if (uStyle == 1) {
        float smoke = fbm5(p * 1.6 + vec2(t * 0.03, -t * 0.02) + fbm3(p * 2.0 - t * 0.02));
        v = smoothstep(0.30, 0.72, smoke) * 0.58;
    } else if (uStyle == 2) {
        float pitch = uRes.y * (14.0 / 1080.0);
        vec2 g  = suv * uRes / pitch;
        vec2 id = floor(g), f = fract(g) - 0.5;
        float field = fbm3(id * 0.035 + vec2(t * 0.04, t * 0.025));
        float rad = 0.06 + 0.32 * smoothstep(0.35, 0.85, field);
        float aa  = 1.0 / pitch;
        v = (1.0 - smoothstep(rad - aa, rad + aa, length(f))) * (0.12 + 0.45 * field);
    } else if (uStyle == 3) {
        v = aurora(p, t);
    } else if (uStyle == 4) {
        v = nebula(p, suv, t);
    } else if (uStyle == 5) {
        v = contours(p, t);
    } else if (uStyle == 6) {
        v = rain(p, t);
    } else if (uStyle == 7) {
        v = bokeh(p, t);
    } else {
        v = silk(p * 0.85, t);
    }
    outColor = vec4(v, 0.0, 0.0, 1.0);
}
