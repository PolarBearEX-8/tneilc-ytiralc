#version 330 core
in vec3 vPos;
in vec2 vUV;
in vec3 vN;
in vec2 vAux;
out vec4 fragColor;

uniform sampler2D uTex;
uniform int   uStyle;
uniform float uT, uLife, uSeed, uTime;
uniform vec3  uColor1, uColor2;
uniform vec3  uOrigin;
uniform float uHeight;
uniform float uLight;
uniform float uOpacity;

float hash13(vec3 p3) { p3 = fract(p3 * 0.1031); p3 += dot(p3, p3.zyx + 31.32); return fract((p3.x + p3.y) * p3.z); }
vec3 hash33(vec3 p3) { p3 = fract(p3 * vec3(0.1031, 0.1030, 0.0973)); p3 += dot(p3, p3.yxz + 33.33); return fract((p3.xxy + p3.yxx) * p3.zyx); }
float vnoise3(vec3 p) {
    vec3 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    float a = mix(mix(hash13(i), hash13(i + vec3(1, 0, 0)), f.x), mix(hash13(i + vec3(0, 1, 0)), hash13(i + vec3(1, 1, 0)), f.x), f.y);
    float b = mix(mix(hash13(i + vec3(0, 0, 1)), hash13(i + vec3(1, 0, 1)), f.x), mix(hash13(i + vec3(0, 1, 1)), hash13(i + vec3(1, 1, 1)), f.x), f.y);
    return mix(a, b, f.z);
}
float front3(vec3 l) { return vnoise3(l * 9.0 + uSeed * 31.0) * 0.6 + vnoise3(l * 23.0 + 5.3) * 0.4; }
float hnorm(vec3 l) { return l.y / max(uHeight, 0.5); }
float release3(vec3 l) {
    if (uStyle == 1) {
        float a = uSeed * 6.2831853;
        float s = dot(l.xz, vec2(cos(a), sin(a))) / 0.9 + 0.5;
        return 0.50 + clamp(0.6 * s + 0.4 * hnorm(l), 0.0, 1.0) * 1.50 + (front3(l) - 0.5) * 0.18;
    }
    if (uStyle == 2) {
        return 0.45 + clamp(hnorm(l), 0.0, 1.05) * 1.60 + (front3(l) - 0.5) * 0.55;
    }
    if (uStyle == 3) {
        vec3 cell = floor(l * 7.0 + uSeed * 13.0);
        return 0.85 + hash13(cell) * 0.22 + clamp(1.0 - hnorm(l), 0.0, 1.0) * 0.08;
    }
    if (uStyle == 4) {
        float a = uSeed * 6.2831853;
        float s = dot(l.xz, vec2(cos(a), sin(a))) / 0.8 + 0.5;
        return 0.40 + clamp(0.75 * s + 0.25 * (1.0 - hnorm(l)), 0.0, 1.0) * 1.75 + (front3(l) - 0.5) * 0.45;
    }
    if (uStyle == 5) {
        vec3 c = vec3(0.0, uHeight * 0.62, 0.0);
        float d = length((l - c) * vec3(1.0, 0.8, 1.0)) / max(uHeight * 0.6, 0.4);
        return 0.60 + clamp(1.0 - d, 0.0, 1.0) * 1.50 + (front3(l) - 0.5) * 0.20;
    }
    return 0.55 + clamp(hnorm(l), 0.0, 1.05) * 1.55 + (front3(l) - 0.5) * 0.24;
}

float luma(vec3 c) { return dot(c, vec3(0.2126, 0.7152, 0.0722)); }

vec4 bodyPart() {
    vec4 tex = texture(uTex, vUV);
    if (tex.a < 0.1) discard;
    vec3 l = vPos - uOrigin;
    float e = uT - release3(l);
    if (e > 0.0) discard;
    vec3 N = normalize(vN);
    vec3 V = normalize(-vPos);
    if (dot(N, V) < 0.0) N = -N;
    float shade = 0.62 + 0.38 * max(N.y, 0.0) - 0.12 * max(-N.y, 0.0) + 0.1 * abs(N.x);
    vec3 col = tex.rgb * shade * (0.25 + 0.75 * uLight);
    if (vAux.y > 0.5) {
        float g = pow(0.5 + 0.5 * sin((vPos.x + vPos.y * 1.3 + vPos.z) * 9.0 - uTime * 2.6), 6.0) + 0.35 * pow(0.5 + 0.5 * sin((vPos.x - vPos.y + vPos.z * 0.7) * 14.0 + uTime * 1.9), 8.0);
        col += vec3(0.50, 0.28, 0.85) * g * 0.55;
    }
    float fres = pow(1.0 - max(dot(N, V), 0.0), 2.5);
    if (uStyle == 2) {
        float lick = smoothstep(0.0, 0.5, uT) * (1.0 - clamp(hnorm(l) * 1.3, 0.0, 1.0));
        col += uColor1 * lick * 0.35 * (0.6 + 0.4 * vnoise3(l * 8.0 + vec3(0.0, -uTime * 3.0, 0.0)));
        float chr = smoothstep(-0.55, -0.05, e);
        col = mix(col, col * 0.12, chr);
        float crack = pow(1.0 - abs(vnoise3(l * 16.0 + uSeed * 7.0) * 2.0 - 1.0), 8.0);
        col += mix(uColor1, uColor2, 0.4) * crack * chr * 2.2 * (0.7 + 0.3 * sin(uTime * 9.0 + l.y * 20.0));
        float band = smoothstep(-0.10, 0.0, e);
        col += mix(uColor1, vec3(1.0, 0.95, 0.75), band) * band * 3.0;
    } else if (uStyle == 3) {
        float k = smoothstep(0.0, 0.5, uT);
        vec3 ice = mix(uColor2 * 0.55, uColor1 * 1.1, luma(tex.rgb) * 0.8 + 0.2);
        col = mix(col, ice, k * 0.8);
        vec3 cl = l * 7.0 + uSeed * 13.0;
        vec3 cell = floor(cl);
        vec3 fn = normalize(N + (hash33(cell) - 0.5) * 0.9);
        float glint = pow(max(dot(reflect(-V, fn), normalize(vec3(0.3, 1.0, 0.2))), 0.0), 28.0);
        col += vec3(1.0) * glint * k * 1.4;
        col += uColor1 * fres * k * 0.9;
        vec3 fc = fract(cl);
        float edge = min(min(min(fc.x, 1.0 - fc.x), min(fc.y, 1.0 - fc.y)), min(fc.z, 1.0 - fc.z));
        float crack = (1.0 - smoothstep(0.0, 0.07, edge)) * smoothstep(-0.40, -0.02, e);
        col += mix(uColor1, vec3(1.0), 0.5) * crack * 2.2;
    } else if (uStyle == 4) {
        float ash = smoothstep(-0.40, 0.0, e);
        col = mix(col, vec3(luma(col)) * 0.32 + uColor1 * 0.05, ash);
        float band = smoothstep(-0.06, 0.0, e);
        col += uColor2 * band * 1.5;
    } else if (uStyle == 5) {
        float k = smoothstep(0.0, 0.7, uT);
        col = mix(col, col * 0.08 + uColor2 * 0.12, k);
        float swirl = vnoise3(vec3(atan(l.z, l.x) * 3.0 + uTime * 2.0, l.y * 10.0, uTime * 0.5));
        col += uColor1 * fres * k * (1.2 + 0.8 * swirl);
        float band = smoothstep(-0.10, 0.0, e);
        col += mix(uColor1, vec3(1.0), 0.4) * band * 2.4;
    } else if (uStyle == 1) {
        float k = smoothstep(0.05, 0.9, uT);
        float neb = vnoise3(l * 5.0 + vec3(uTime * 0.12, 0.0, uTime * 0.08)) * 0.6 + vnoise3(l * 13.0 - uTime * 0.15) * 0.4;
        vec3 cosmos = mix(uColor2 * 0.2, uColor1 * 0.95, neb) * (0.55 + 0.45 * luma(tex.rgb));
        vec3 sc = l * 48.0;
        float sh = hash13(floor(sc) + floor(uSeed * 50.0));
        float tw = 0.5 + 0.5 * sin(uTime * 6.0 + sh * 40.0);
        float star = step(0.94, sh) * tw * max(0.0, 1.0 - length(fract(sc) - 0.5) * 2.4);
        col = mix(col, cosmos + vec3(1.0) * star * 1.7, k);
        col += uColor1 * fres * k * 0.9;
        float band = smoothstep(-0.12, 0.0, e);
        float glit = step(0.6, hash13(floor(l * 90.0) + floor(uTime * 12.0)));
        col += mix(uColor1, vec3(1.0), 0.6) * band * (1.2 + 1.4 * glit);
    } else {
        float charge = smoothstep(0.0, 0.55, uT);
        vec3 light = mix(uColor1, vec3(1.0), 0.55);
        col = mix(col, vec3(luma(col)) * light * 1.5 + light * 0.12, charge * 0.55);
        float shimmer = vnoise3(l * vec3(14.0, 28.0, 14.0) + vec3(0.0, -uTime * 2.2, 0.0));
        col += uColor2 * charge * 0.25 * shimmer;
        col += light * fres * (0.25 + 1.3 * charge);
        float band = smoothstep(-0.24, 0.0, e);
        col += light * band * band * 2.6 + uColor1 * band * 0.7;
    }
    return vec4(col * uOpacity, uOpacity);
}

vec4 pillar() {
    float env = smoothstep(0.6, 1.8, uT) * (1.0 - smoothstep(uLife - 0.9, uLife, uT));
    vec3 N = normalize(vN), V = normalize(-vPos);
    float facing = abs(dot(N, V));
    float core = pow(facing, 10.0), soft = pow(facing, 2.0);
    float y = vUV.y;
    float up = smoothstep(0.0, 0.08, y) * (1.0 - smoothstep(0.35, 1.0, y));
    vec3 l = vPos - uOrigin;
    float streak = vnoise3(vec3(atan(l.z, l.x) * 2.0, l.y * 2.5 - uTime * 2.8, uSeed * 9.0));
    vec3 light = mix(uColor1, vec3(1.0), 0.55);
    vec3 col = light * core * 0.22 + uColor1 * soft * (0.03 + 0.09 * streak);
    return vec4(col * up * env * uOpacity, 0.0);
}

vec4 pool() {
    float env = smoothstep(0.2, 0.8, uT) * (1.0 - smoothstep(uLife - 1.0, uLife, uT));
    float d = length(vUV);
    float k = smoothstep(0.4, 2.4, uT);
    float glow = exp(-d * d * 7.0) * 0.55;
    float ring = exp(-pow((d - 0.15 - 0.75 * k) / 0.05, 2.0)) * (1.0 - k) * 0.8;
    vec3 col = mix(uColor1, vec3(1.0), 0.3) * (glow + ring);
    return vec4(col * env * uOpacity * smoothstep(1.0, 0.85, d), 0.0);
}

void main() {
    int part = int(vAux.x + 0.5);
    vec4 o = part == 1 ? pillar() : part == 2 ? pool() : bodyPart();
    if (part != 0 && dot(o.rgb, vec3(1.0)) < 0.002) discard;
    fragColor = o;
}
