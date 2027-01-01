#version 330 core
in vec2 uv;
out vec4 outColor;

uniform sampler2D ColorTexture;
uniform sampler2D DepthTexture;
uniform sampler2D PlasmaTexture;
uniform sampler2D GlowTexture;
uniform vec3  color1;
uniform vec3  color2;
uniform float intensity;
uniform float handLight;
uniform float time;
uniform vec2  texel;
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


float hash12(vec2 p) { vec3 p3 = fract(vec3(p.xyx) * 0.1031); p3 += dot(p3, p3.yzx + 33.33); return fract((p3.x + p3.y) * p3.z); }
float noise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash12(i), hash12(i + vec2(1, 0)), f.x), mix(hash12(i + vec2(0, 1)), hash12(i + vec2(1, 1)), f.x), f.y);
}
float fbm(vec2 p) { return noise(p) * 0.55 + noise(p * 2.03 + 7.1) * 0.28 + noise(p * 4.1 + 3.7) * 0.17; }
float ridges(vec2 p, float sharp) { return pow(1.0 - abs(fbm(p) * 2.0 - 1.0), sharp); }

vec3 screen(vec3 a, vec3 b) { return 1.0 - (1.0 - a) * (1.0 - clamp(b, 0.0, 1.0)); }

void main() {
    vec3 base = texture(ColorTexture, uv).rgb;
    bool hand = (1.0 - texture(DepthTexture, uv).r) < 0.99;
    vec2 q = anchorQ(uv, aspect);

    vec4 p = textureLod(PlasmaTexture, uv, 0.0) * 0.4;
    for (int i = 0; i < 4; i++) {
        float a = float(i) * 1.5707963 + 0.785;
        p += textureLod(PlasmaTexture, uv + vec2(cos(a), sin(a)) * texel * 1.3, 0.0) * 0.15;
    }
    float g = textureLod(GlowTexture, uv, 0.0).a;

    vec3 add = vec3(0.0);
    if (hand) {
        float edge = smoothstep(0.92, 0.45, g);
        float flow = ridges(q * 7.0 + vec2(time * 0.25, -time * 0.6), 7.0);
        float veins = flow * (0.35 + 0.65 * noise(q * 3.0 - time * 0.4));
        float pulse = 0.85 + 0.15 * sin(time * 2.3 + q.y * 6.0);
        add += mix(color1, vec3(1.0), 0.35) * edge * 1.15 * pulse;
        add += mix(color2, color1, flow) * veins * 0.5;
        add += color2 * 0.10;
        add *= handLight;
    } else {
        float x = clamp(g * 2.0, 0.0, 1.0);
        float s = 0.50 * x * x * x + 0.32 * pow(x, 1.4) + 0.30 * pow(x, 0.7) * smoothstep(0.0, 0.5, x);
        vec3 gc = mix(color2, color1, smoothstep(0.25, 0.9, x));
        add += gc * s * 0.9;
        add += vec3(1.0) * pow(x, 6.0) * 0.4;

        float d = p.a, heat = clamp(p.r, 0.0, 1.0);
        if (d > 0.002) {
            vec2 fq = q * 9.0 + vec2(0.0, -time * 1.6);
            float fil = ridges(fq + vec2(fbm(q * 3.0 + time * 0.3) * 2.0, 0.0), 5.0);
            float body = smoothstep(0.0, 0.6, d);
            float plasma = body * (0.3 + 2.0 * fil) * smoothstep(0.0, 0.08, d);
            vec3 pc = mix(color2, color1, smoothstep(0.1, 0.7, heat));
            pc = mix(pc, vec3(1.0), pow(heat, 3.0) * 0.3);
            add += pc * plasma;
        }
    }
    add *= intensity;
    if (dot(add, vec3(1.0)) < 0.002) discard;
    vec3 col = screen(base, add);
    col += (hash12(gl_FragCoord.xy) - 0.5) / 255.0;
    outColor = vec4(col, 1.0);
}
