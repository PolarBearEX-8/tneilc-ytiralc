#version 330 core
in vec2 uv;
out vec4 outColor;

uniform sampler2D ColorTexture;
uniform sampler2D DepthTexture;
uniform sampler2D Background;
uniform sampler2D Height;
uniform vec2  texel;
uniform vec2  heightTexel;
uniform float pxScale;
uniform float refraction;
uniform float dispersion;
uniform vec3  tint;
uniform float tintAmount;
uniform float specular;
uniform float detail;

float luma(vec3 c) { return dot(c, vec3(0.299, 0.587, 0.114)); }
float hgt(vec2 p) { return texture(Height, p).a; }
vec2 slopeAt(float k) {
    vec2 e = heightTexel * k;
    return vec2(hgt(uv + vec2(e.x, 0.0)) - hgt(uv - vec2(e.x, 0.0)), hgt(uv + vec2(0.0, e.y)) - hgt(uv - vec2(0.0, e.y))) / k;
}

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
    float lit = smoothstep(0.0, 0.12, d);

    vec2 gFine = slopeAt(1.5), gWide = slopeAt(3.5);
    float lf = length(gFine);
    vec2 nIn = lf > 1e-5 ? gFine / lf : vec2(0.0);

    vec2 bend = (gWide * 5.0 * (0.35 + 0.65 * dome) + nIn * rim * rim * 1.6) * refraction * 18.0 * pxScale;
    vec2 offs = bend * texel;
    float disp = dispersion * (0.25 + 0.75 * rim);
    vec3 bg;
    bg.r = texture(Background, uv + offs * (1.0 + disp)).r;
    bg.g = texture(Background, uv + offs).g;
    bg.b = texture(Background, uv + offs * (1.0 - disp)).b;

    vec3 refl = texture(Background, uv - nIn * texel * (26.0 + 60.0 * rim) * pxScale).rgb;
    vec3 col = mix(bg, refl * 1.08 + 0.03, pow(rim, 3.0) * 0.55 * lit);

    col = mix(col, col * tint * 1.1 + tint * 0.035, tintAmount);
    col = mix(vec3(luma(col)), col, 1.1) * (1.02 + 0.05 * dome);
    col *= 1.0 - 0.22 * smoothstep(0.55, 0.9, rim) * (1.0 - smoothstep(0.9, 1.0, rim)) * lit;

    vec3 hand = texture(ColorTexture, uv).rgb;
    col *= mix(1.0, 0.86 + 0.32 * luma(hand), detail);

    vec3 N = normalize(vec3(-nIn * rim * 1.7, 0.45 + dome));
    vec3 L = normalize(vec3(-0.55, 0.7, 0.45));
    float spec = pow(max(dot(reflect(-L, N), vec3(0.0, 0.0, 1.0)), 0.0), 26.0);
    float facing = max(dot(-nIn, L.xy), 0.0), away = max(dot(nIn, L.xy), 0.0);
    col += vec3(1.0) * spec * 0.9 * specular;
    col += vec3(1.0) * pow(rim, 2.5) * (0.06 + 0.7 * facing) * specular * lit;
    col += mix(vec3(1.0), tint, 0.4) * pow(rim, 4.0) * away * 0.3 * specular * lit;
    col += mix(vec3(1.0), tint, 0.3) * smoothstep(0.86, 1.0, rim) * lit * (0.25 + 0.4 * facing) * specular;

    outColor = vec4(col, 1.0);
}
