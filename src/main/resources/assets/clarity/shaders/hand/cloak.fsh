#version 330 core
in vec2 uv;
out vec4 outColor;

uniform sampler2D DepthTexture;
uniform sampler2D Background;
uniform sampler2D Height;
uniform vec2  texel;
uniform vec2  heightTexel;
uniform float pxScale;
uniform float distortion;
uniform float shimmer;
uniform float motion;
uniform float time;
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


float hash(vec2 p) { vec3 p3 = fract(vec3(p.xyx) * 0.1031); p3 += dot(p3, p3.yzx + 33.33); return fract((p3.x + p3.y) * p3.z); }
float noise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1, 0)), f.x), mix(hash(i + vec2(0, 1)), hash(i + vec2(1, 1)), f.x), f.y);
}
float fbm(vec2 p) { return noise(p) * 0.55 + noise(p * 2.03 + 7.1) * 0.28 + noise(p * 4.1 + 3.7) * 0.17; }
float hgt(vec2 p) { return texture(Height, p).a; }

void main() {
    if ((1.0 - texture(DepthTexture, uv).r) >= 0.99) discard;

    float h = hgt(uv), hm = h;
    for (int i = 0; i < 4; i++) {
        vec2 o = vec2((i & 1) == 0 ? -2.5 : 2.5, (i & 2) == 0 ? -2.5 : 2.5) * heightTexel;
        hm = max(hm, hgt(uv + o));
    }
    float d = clamp((h - 0.5) / (max(hm, 0.55) - 0.5) * 1.15, 0.0, 1.0);
    float dome = sqrt(1.0 - (1.0 - d) * (1.0 - d));
    float rim = 1.0 - dome;

    vec2 e = heightTexel * 2.5;
    vec2 grad = vec2(hgt(uv + vec2(e.x, 0.0)) - hgt(uv - vec2(e.x, 0.0)), hgt(uv + vec2(0.0, e.y)) - hgt(uv - vec2(0.0, e.y)));
    float gl = length(grad);
    vec2 nIn = gl > 1e-5 ? grad / gl : vec2(0.0);

    vec2 sp = anchorQ(uv, texel.y / texel.x);
    vec2 haze = vec2(fbm(sp * 9.0 + vec2(0.0, -time * 1.3)), fbm(sp * 9.0 + vec2(5.2, -time * 1.1))) - 0.5;
    haze += (vec2(noise(sp * 31.0 + vec2(time * 2.1, -time * 3.4)), noise(sp * 31.0 + vec2(3.7, time * 2.7))) - 0.5) * 0.35;
    float wobble = 0.55 + 1.6 * motion;

    vec2 lens = grad * 3.2 * (0.3 + 0.7 * dome) + nIn * rim * rim * 1.6;
    vec2 offs = (lens * distortion * 16.0 + haze * wobble * shimmer * 10.0) * pxScale * texel;
    vec2 split = nIn * texel * (0.6 + 2.2 * rim) * pxScale * distortion;
    vec3 bg;
    bg.r = texture(Background, uv + offs + split).r;
    bg.g = texture(Background, uv + offs).g;
    bg.b = texture(Background, uv + offs - split).b;

    float edge = smoothstep(0.55, 0.95, rim);
    float flick = 0.5 + 0.5 * noise(sp * 42.0 + vec2(time * 5.5, -time * 3.0));
    vec3 col = bg * (1.0 + 0.05 * dome);
    col *= 1.0 - 0.16 * smoothstep(0.3, 0.6, rim) * (1.0 - edge);
    float ripple = noise(sp * 18.0 + haze * 6.0 + vec2(0.0, -time * 0.8));
    col += (bg * 0.35 + 0.04) * smoothstep(0.55, 0.85, ripple) * 0.35 * shimmer * (0.5 + 0.5 * dome);
    col += (bg * 0.8 + 0.16) * edge * (0.45 + 0.55 * flick) * (0.75 + 0.45 * motion) * shimmer;
    float near = 0.0;
    for (int i = 0; i < 8; i++) {
        float a = float(i) * 0.7853982;
        vec2 o = vec2(cos(a), sin(a)) * texel * max(1.5, 2.6 * pxScale);
        near = max(near, step(0.99, (1.0 - texture(DepthTexture, uv + o).r)));
        near = max(near, 0.55 * step(0.99, (1.0 - texture(DepthTexture, uv + o * 2.0).r)));
    }
    float lum = dot(col, vec3(0.299, 0.587, 0.114));
    col = mix(col, vec3(lum) * vec3(0.94, 1.0, 1.06), 0.12) * 0.95;
    vec3 line = vec3(texture(Background, uv + offs + split * 2.0).r, bg.g, texture(Background, uv + offs - split * 2.0).b) * 1.45 + 0.1;
    col = mix(col, line, near * (0.5 + 0.35 * flick) * min(shimmer, 1.0) * (0.85 + 0.3 * motion));
    outColor = vec4(col, 1.0);
}
