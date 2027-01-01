#version 330 core
in vec2 uv;
out vec4 fragColor;

uniform sampler2D uScene;
uniform vec2  uFb;
uniform int   uCount;
uniform vec4  uRect[24];
uniform vec4  uParam[24];
uniform float uDispersion;
uniform float uHighlight;
uniform float uLight;
uniform vec3  uSurface;
uniform vec4  uStyle[24];

float sdRoundBox(vec2 p, vec2 b, float r) {
    vec2 q = abs(p) - b + r;
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}
float luma(vec3 c) { return dot(c, vec3(0.299, 0.587, 0.114)); }

vec3 sceneAt(vec2 px) { return texture(uScene, clamp(px / uFb, vec2(0.001), vec2(0.999))).rgb; }

vec3 frosted(vec2 px, float fr, float rot) {
    if (fr < 0.3) return sceneAt(px);
    vec3 acc = sceneAt(px) * 1.5;
    for (int k = 0; k < 6; k++) {
        float a = float(k) * 1.0471976 + rot;
        acc += sceneAt(px + vec2(cos(a), sin(a)) * fr);
    }
    return acc / 7.5;
}

vec4 liquid(vec2 p, vec2 q, vec4 R, vec4 P, vec4 S, float sd, vec2 n) {
    float inside = max(-sd, 0.0);
    float T = max(2.0, min(S.w, min(R.z, R.w)));
    float d = clamp(inside / T, 0.0, 1.0);
    float dome = sqrt(1.0 - (1.0 - d) * (1.0 - d));
    float rim = 1.0 - dome;
    vec2 nIn = -n;
    float px = S.w / 14.0;

    vec2 bend = (-q * 0.05 * (0.35 + 0.65 * dome) + nIn * rim * rim * T * 1.1) * P.y;
    float disp = S.y * (0.25 + 0.75 * rim);
    float rot = fract(sin(dot(p, vec2(12.9898, 78.233))) * 43758.5453) * 6.2831853;
    vec3 col;
    col.r = frosted(p + bend * (1.0 + disp), P.z, rot).r;
    col.g = frosted(p + bend, P.z, rot).g;
    col.b = frosted(p + bend * (1.0 - disp), P.z, rot).b;

    float fres = pow(rim, 3.0);
    vec3 refl = sceneAt(p - nIn * (26.0 + 60.0 * rim) * px);
    col = mix(col, refl * 1.08 + 0.03, fres * 0.55);

    col = mix(col, uSurface, P.w * 0.6);
    col = mix(vec3(luma(col)), col, 1.1) * (1.02 + 0.05 * dome);
    col *= 1.0 - 0.22 * smoothstep(0.55, 0.9, rim) * (1.0 - smoothstep(0.9, 1.0, rim));

    float H = S.z;
    vec3 N = normalize(vec3(-nIn * rim * 1.7, 0.45 + dome));
    vec3 L = normalize(vec3(-0.55, 0.7, 0.45));
    float spec = pow(max(dot(reflect(-L, N), vec3(0.0, 0.0, 1.0)), 0.0), 26.0);
    float facing = max(dot(-nIn, L.xy), 0.0), away = max(dot(nIn, L.xy), 0.0);
    col += vec3(1.0) * spec * 0.9 * H;
    col += vec3(1.0) * pow(rim, 2.5) * (0.06 + 0.7 * facing) * H;
    col += vec3(1.0) * pow(rim, 4.0) * away * 0.3 * H;
    float hair = 1.0 - smoothstep(0.6, 1.6, abs(sd));
    col += vec3(1.0) * hair * (0.3 + 0.5 * facing) * 0.6 * H;
    return vec4(clamp(col, 0.0, 1.0), 1.0);
}

void main() {
    vec2 p = gl_FragCoord.xy;
    int best = -1;
    float sd = 1e9;
    for (int i = 0; i < 24; i++) {
        if (i >= uCount) break;
        vec4 R = uRect[i];
        float r = min(uParam[i].x, min(R.z, R.w));
        float d = sdRoundBox(p - R.xy, R.zw, r);
        if (d < sd) { sd = d; best = i; }
    }
    if (best < 0 || sd > 2.0) { fragColor = vec4(0.0); return; }

    vec4 R = uRect[best];
    vec4 P = uParam[best];
    float r = min(P.x, min(R.z, R.w));
    vec2 q = p - R.xy;
    vec2 n = vec2(sdRoundBox(q + vec2(1.0, 0.0), R.zw, r) - sdRoundBox(q - vec2(1.0, 0.0), R.zw, r),
                  sdRoundBox(q + vec2(0.0, 1.0), R.zw, r) - sdRoundBox(q - vec2(0.0, 1.0), R.zw, r));
    n = length(n) > 1e-5 ? normalize(n) : vec2(0.0);
    if (uStyle[best].x > 0.5) { fragColor = liquid(p, q, R, P, uStyle[best], sd, n); return; }

    float inside = max(-sd, 0.0);
    float bevel = max(2.0, min(P.w * 0.6, min(R.z, R.w) * 0.5));

    float t = clamp(inside / bevel, 0.0, 1.0);
    float slope = (1.0 - t) * (1.0 - t);
    vec2 off = -n * slope * P.y * bevel * 0.6;

    float fr = max(P.z, 2.5 * (uFb.y / 1080.0) + 1.0);
    float rot = fract(sin(dot(p, vec2(12.9898, 78.233))) * 43758.5453) * 6.2831853;
    vec3 acc = sceneAt(p + off) * 1.5;
    float w = 1.5;
    for (int k = 0; k < 6; k++) {
        float a = float(k) * 1.0471976 + rot;
        vec2 o = vec2(cos(a), sin(a));
        acc += sceneAt(p + off + o * fr * 0.5);
        acc += sceneAt(p + off + o.yx * vec2(-1.0, 1.0) * fr);
        acc += sceneAt(p + off + o * fr * 1.6) * 0.6;
        w += 2.6;
    }
    vec3 col = acc / w;
    if (uDispersion > 0.0 && slope > 0.05) {
        float split = uDispersion * slope * 2.0;
        col.r = mix(col.r, sceneAt(p + off - n * split * bevel * 0.15).r, slope);
        col.b = mix(col.b, sceneAt(p + off + n * split * bevel * 0.15).b, slope);
    }

    float L = luma(col);
    float target = mix(0.2, 0.82, uLight);
    float range  = mix(0.22, 0.18, uLight);
    float Ln = target + (L - 0.5) * range * 2.0;
    col = col * (Ln / max(L, 1e-3));
    col = mix(vec3(luma(col)), col, 1.1);
    col = mix(col, uSurface, 0.18);

    vec2 Ld = normalize(vec2(-0.6, 0.8));
    float facing = max(dot(n, Ld), 0.0);
    float rim = 1.0 - smoothstep(0.0, 1.8, inside);
    float inner = exp(-pow((inside - 2.2) / 0.9, 2.0));
    col += vec3(1.0) * rim * (0.12 + 0.35 * facing) * uHighlight;
    col += vec3(1.0) * inner * 0.05 * uHighlight;

    fragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
}
