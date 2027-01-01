#version 330 core
in vec2 uv;
out vec4 outColor;

uniform sampler2D ColorTexture;
uniform sampler2D DepthTexture;
uniform sampler2D InkTexture;
uniform sampler2D GlowTexture;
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

uniform float time;

float hash12(vec2 p) { vec3 p3 = fract(vec3(p.xyx) * 0.1031); p3 += dot(p3, p3.yzx + 33.33); return fract((p3.x + p3.y) * p3.z); }
float noise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash12(i), hash12(i + vec2(1, 0)), f.x), mix(hash12(i + vec2(0, 1)), hash12(i + vec2(1, 1)), f.x), f.y);
}
float fbm(vec2 p) { return noise(p) * 0.55 + noise(p * 2.03 + 7.1) * 0.28 + noise(p * 4.1 + 3.7) * 0.17; }
float ridges(vec2 p, float sharp) { return pow(1.0 - abs(fbm(p) * 2.0 - 1.0), sharp); }
float cov(vec2 p) { return textureLod(GlowTexture, p, 0.0).a; }

void main() {
    vec3 base = texture(ColorTexture, uv).rgb;
    bool hand = (1.0 - texture(DepthTexture, uv).r) < 0.99;
    vec2 q = anchorQ(uv, aspect);
    float g = cov(uv);

    if (hand) {
        vec2 e = texel * 1.5;
        vec2 grad = vec2(cov(uv + vec2(e.x, 0.0)) - cov(uv - vec2(e.x, 0.0)), cov(uv + vec2(0.0, e.y)) - cov(uv - vec2(0.0, e.y)));
        float rim = smoothstep(0.95, 0.5, g);
        vec3 N = normalize(vec3(-grad * 6.0 * rim, 1.0));
        vec3 L = normalize(vec3(-0.5, 0.75, 0.45));
        float spec = pow(max(dot(reflect(-L, N), vec3(0.0, 0.0, 1.0)), 0.0), 40.0);
        float sheen = pow(rim, 2.2) * max(dot(N.xy, L.xy) * 2.0, 0.0);
        float swirl = ridges(q * 5.0 + vec2(fbm(q * 2.0 + time * 0.08) * 1.5, -time * 0.05), 9.0);
        vec3 col = vec3(0.012, 0.013, 0.017);
        col += vec3(0.055, 0.06, 0.07) * swirl * (1.0 - rim);
        col += vec3(0.16, 0.17, 0.19) * sheen;
        col += vec3(0.55) * spec * (0.3 + 0.7 * rim);
        col += (hash12(gl_FragCoord.xy) - 0.5) / 255.0;
        outColor = vec4(col, 1.0);
        return;
    }

    vec4 p = textureLod(InkTexture, uv, 0.0) * 0.4;
    for (int i = 0; i < 4; i++) {
        float a = float(i) * 1.5707963 + 0.785;
        p += textureLod(InkTexture, uv + vec2(cos(a), sin(a)) * texel * 1.3, 0.0) * 0.15;
    }
    float dens = p.a;
    float halo = smoothstep(0.0, 0.5, g) * 0.16;
    float smoke = 0.0;
    if (dens > 0.002) {
        vec2 fq = q * 11.0 + vec2(0.0, -time * 0.5);
        float fil = ridges(fq + vec2(fbm(q * 3.5 + time * 0.12) * 2.2, 0.0), 4.0);
        smoke = smoothstep(0.0, 0.45, dens) * (0.4 + 1.2 * fil) * smoothstep(0.0, 0.05, dens);
    }
    float k = clamp(halo + smoke * 0.9, 0.0, 0.9);
    if (k < 0.003) discard;
    vec3 col = base * (1.0 - k) + vec3(0.008, 0.009, 0.012) * k;
    col += (hash12(gl_FragCoord.xy) - 0.5) / 255.0;
    outColor = vec4(col, 1.0);
}
