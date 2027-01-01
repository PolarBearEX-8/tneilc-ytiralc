#version 330 core
in vec2 uv;
out vec4 outColor;

uniform sampler2D History;
uniform sampler2D Mask;
uniform sampler2D Near;
uniform float farDecay;
uniform vec2  wind;
uniform float dt;
uniform float decay;
uniform float heatDecay;
uniform float turbulence;
uniform float amount;
uniform float time;
uniform float aspect;
uniform int   uAnchors;
uniform vec4  uNow[8];
uniform vec4  uPrev[8];
int anchorOf(vec2 p, float asp) {
    int best = 0; float bd = 1e9;
    for (int i = 0; i < 8; i++) {
        if (i >= uAnchors) break;
        float d = length((p - uNow[i].xy) * vec2(asp, 1.0)) / max(uNow[i].z, 1e-4);
        if (d < bd) { bd = d; best = i; }
    }
    return best;
}
vec2 anchorQ(vec2 p, float asp) {
    if (uAnchors <= 0) return vec2(p.x * asp, p.y);
    int i = anchorOf(p, asp);
    return (p - uNow[i].xy) * vec2(asp, 1.0) / max(uNow[i].z, 1e-4) * 0.14 + vec2(float(i) * 13.7, float(i) * 5.3);
}
vec2 anchorPrev(vec2 p, float asp) {
    if (uAnchors <= 0) return p;
    int i = anchorOf(p, asp);
    return uPrev[i].xy + (p - uNow[i].xy) * (uPrev[i].z / max(uNow[i].z, 1e-4));
}

uniform vec2  texel;
uniform float spread;

float hash(vec2 p) { vec3 p3 = fract(vec3(p.xyx) * 0.1031); p3 += dot(p3, p3.yzx + 33.33); return fract((p3.x + p3.y) * p3.z); }
float noise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1, 0)), f.x), mix(hash(i + vec2(0, 1)), hash(i + vec2(1, 1)), f.x), f.y);
}
vec2 curl(vec2 p) {
    const float e = 0.12;
    float a = noise(p + vec2(0, e)), b = noise(p - vec2(0, e));
    float c = noise(p + vec2(e, 0)), d = noise(p - vec2(e, 0));
    return vec2(a - b, d - c) / (2.0 * e);
}

void main() {
    vec2 q = anchorQ(uv, aspect);
    vec2 flow = curl(q * 2.6 + vec2(0.0, -time * 0.55)) + 0.55 * curl(q * 7.0 + vec2(time * 0.4, -time * 0.9));
    vec2 v = wind + vec2(0.0, 0.19 + 0.04 * turbulence) + flow * (turbulence * 0.16) * vec2(1.0 / aspect, 1.0);

    vec2 src = anchorPrev(uv, aspect) - v * dt;
    vec2 o = texel * spread;
    vec4 h = texture(History, src) * 0.6
           + (texture(History, src + vec2(o.x, 0.0)) + texture(History, src - vec2(o.x, 0.0))
            + texture(History, src + vec2(0.0, o.y)) + texture(History, src - vec2(0.0, o.y))) * 0.1;
    h.a *= decay;
    h.r *= heatDecay;
    float near = texture(Near, uv).a;
    h *= mix(farDecay, 1.0, smoothstep(0.012, 0.10, near));

    float m = texture(Mask, uv).a;
    float around = 0.0;
    for (int i = 0; i < 4; i++) {
        vec2 d = vec2((i & 1) == 0 ? -1.0 : 1.0, (i & 2) == 0 ? -1.0 : 1.0) * texel * 2.0;
        around += texture(Mask, uv + d).a;
    }
    float edge = clamp(around * 0.25 - m * 0.55, 0.0, 1.0) + m * 0.12;
    float tongues = smoothstep(0.45, 0.85, noise(q * 26.0 + vec2(time * 1.7, -time * 4.0)) * 0.7
                                       + noise(q * 61.0 - vec2(0.0, time * 7.0)) * 0.3);
    float feed = clamp(edge * (0.35 + 2.2 * tongues) * amount, 0.0, 1.0);
    outColor = vec4(max(h.r, feed), 0.0, 0.0, max(h.a, feed));
}
