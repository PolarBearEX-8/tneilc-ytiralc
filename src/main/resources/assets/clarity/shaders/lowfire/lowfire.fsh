#version 330 core
in vec2 uv;
out vec4 outColor;

uniform float uTime;
uniform vec2  uRes;
uniform float uHeight;
uniform float uOpacity;
uniform float uEmbers;
uniform float uCentre;

float hash12(vec2 p) { vec3 p3 = fract(vec3(p.xyx) * 0.1031); p3 += dot(p3, p3.yzx + 33.33); return fract((p3.x + p3.y) * p3.z); }
float vnoise(vec2 x) {
    vec2 i = floor(x), f = fract(x); f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash12(i), hash12(i + vec2(1, 0)), f.x), mix(hash12(i + vec2(0, 1)), hash12(i + vec2(1, 1)), f.x), f.y);
}
float fbm(vec2 p) {
    float s = 0.0, a = 0.5;
    for (int i = 0; i < 5; i++) { s += a * vnoise(p); p = p * 2.03 + vec2(1.7, 9.2); a *= 0.5; }
    return s;
}

vec3 heat(float t) {
    vec3 c = mix(vec3(0.55, 0.06, 0.01), vec3(1.0, 0.36, 0.05), smoothstep(0.05, 0.4, t));
    c = mix(c, vec3(1.0, 0.72, 0.22), smoothstep(0.4, 0.75, t));
    c = mix(c, vec3(1.0, 0.95, 0.78), smoothstep(0.8, 1.0, t));
    return c;
}

void main() {
    float aspect = uRes.x / uRes.y;
    vec2 p = vec2(uv.x * aspect, uv.y);
    float side = pow(abs(uv.x - 0.5) * 2.0, 1.6);
    float h = uHeight * mix(1.0 - 0.6 * uCentre, 1.0, side);
    if (uv.y > h * 1.6) discard;
    float v = uv.y / h;
    float t = uTime;
    vec2 q = vec2(p.x * 2.6, v * 0.9 - t * 1.5);
    vec2 warp = vec2(fbm(q * 0.8 + vec2(0.0, t * 0.35)), fbm(q * 0.8 + vec2(5.2, -t * 0.25)));
    float n = fbm(q + (warp - 0.5) * vec2(1.4, 0.9));
    float f = (n - 0.3) * 2.4 - v * 0.95 - v * v * 0.25;
    f = clamp(f, 0.0, 1.0);
    if (f <= 0.001 && uEmbers < 0.5) discard;
    float hot = clamp(f * 1.25 - v * 0.25, 0.0, 1.0);
    vec3 col = heat(hot * 0.92);
    float a = smoothstep(0.0, 0.3, f) * (1.0 - smoothstep(0.85, 1.3, v));

    vec3 em = vec3(0.0);
    float ea = 0.0;
    if (uEmbers > 0.5) {
        for (int i = 0; i < 2; i++) {
            float sc = i == 0 ? 26.0 : 41.0;
            vec2 g = vec2(p.x * sc, (uv.y - t * (0.16 + 0.05 * float(i))) * sc * 0.6);
            vec2 cell = floor(g), fr = fract(g) - 0.5;
            float r = hash12(cell + float(i) * 13.1);
            if (r > 0.94) {
                vec2 off = vec2(hash12(cell + 3.7) - 0.5, hash12(cell + 8.1) - 0.5) * 0.6;
                off.x += sin(t * 2.0 + r * 30.0) * 0.12;
                float d = length((fr - off) * vec2(1.0, 0.6));
                float life = 1.0 - smoothstep(0.3, 1.0, uv.y / (h * 1.5));
                float k = smoothstep(0.16, 0.0, d) * life * (0.6 + 0.4 * sin(t * 9.0 + r * 50.0));
                em += vec3(1.0, 0.6, 0.18) * k;
                ea = max(ea, k);
            }
        }
    }
    vec3 rgb = col * a * 1.05 + em;
    float alpha = clamp(a * 0.5 + ea * 0.25, 0.0, 1.0);
    outColor = vec4(rgb, alpha) * uOpacity;
}
