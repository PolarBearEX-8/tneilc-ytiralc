#version 330 core
in vec2 vQ;
out vec4 fragColor;
uniform float uT, uSeed, uOpacity;
uniform vec3  uColor1, uColor2;        // linear

float hash12(vec2 p) { vec3 p3 = fract(vec3(p.xyx) * 0.1031); p3 += dot(p3, p3.yzx + 33.33); return fract((p3.x + p3.y) * p3.z); }
float vn(vec2 p) { vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash12(i), hash12(i + vec2(1, 0)), f.x), mix(hash12(i + vec2(0, 1)), hash12(i + vec2(1, 1)), f.x), f.y); }

// Light on its way to nothing. sRGB lifts faint light a lot, so without this the last sliver of a glow ends in a visible line.
vec3 fade(vec3 c) { float m = max(c.r, max(c.g, c.b)); return pow(max(c, vec3(0.0)), vec3(1.0 / 2.2)) * (m / (m + 0.020)); }

void main() {
    float x = vQ.x / 0.94, t = uT;
    if (abs(x) > 1.0) discard;
    float taper = 1.0 - x * x;
    float head = -1.15 + 2.6 * (1.0 - exp(-t * 26.0));                             // the stroke is drawn in about 60 ms
    float drawn = smoothstep(head + 0.02, head - 0.10, x);
    float tail = smoothstep(-1.5 + t * 7.0, -0.9 + t * 7.0, x + 0.35);             // and burns out from where it began
    float y = vQ.y + 0.17 * x * x - 0.055 + (vn(vec2(x * 5.0 + uSeed * 30.0, t * 9.0)) - 0.5) * 0.030 * t * 8.0;
    float w = 0.040 * taper * exp(-t * 6.0) + 0.0020;
    float d = abs(y);
    float core = smoothstep(w, w * 0.25, d) * exp(-t * 5.0);
    float close = exp(-d / (0.026 + 0.06 * t)) * 0.85, haze = exp(-d / 0.12) * 0.34;
    float below = y < 0.0 ? 1.0 : 0.55;                                            // light spills to the inside of the curve
    float hair = pow(vn(vec2(x * 3.0 + uSeed * 9.0, y * 70.0)), 5.0) * exp(-d / 0.12) * 2.4 * below;
    vec3 hot = mix(uColor1, vec3(1.0), 0.80);
    vec3 c = hot * core * 3.0 + mix(uColor1, hot, 0.35) * close + mix(uColor2, uColor1, 0.5) * (haze + hair) * below;
    c *= drawn * mix(1.0, tail, smoothstep(0.05, 0.14, t)) * exp(-t * 4.2) * smoothstep(0.0, 0.35, taper) * uOpacity;
    c += hot * exp(-dot(vQ - vec2(head * 0.94, -0.17 * head * head + 0.055), vQ - vec2(head * 0.94, -0.17 * head * head + 0.055)) * 260.0) * step(head, 1.0) * uOpacity * 0.9;
    c *= smoothstep(0.50, 0.22, abs(vQ.y)) * smoothstep(1.0, 0.80, abs(x));             // never reach the side of the quad
    vec3 o = fade(c / (1.0 + c * 0.25));
    if (max(o.r, max(o.g, o.b)) < 0.0012) discard;
    fragColor = vec4(o, max(o.r, max(o.g, o.b)) * 0.55);
}
