#version 330
#extension GL_ARB_separate_shader_objects : require
#include <minecraft:globals.glsl>

#ifndef CH_RIM
#define CH_RIM 1.0
#endif
#ifndef CH_SKIN
#define CH_SKIN 0.35
#endif
#ifndef CH_BRIGHT
#define CH_BRIGHT 1.0
#endif
#ifndef CH_SAT
#define CH_SAT 1.0
#endif
#ifndef CH_SPEED
#define CH_SPEED 1.0
#endif
#ifndef CH_FULLBRIGHT
#define CH_FULLBRIGHT 1
#endif

uniform sampler2D Sampler0;

layout(location = 0) in vec4 vColor;
layout(location = 1) in vec2 vUV;
layout(location = 2) in vec3 vNormal;
layout(location = 3) in vec3 vView;
layout(location = 4) in vec4 vLight;
layout(location = 5) flat in vec4 vEnt;
layout(location = 6) flat in int vStyle;
layout(location = 7) flat in int vPass;
layout(location = 8) flat in float vFlash;
layout(location = 9) flat in vec3 vC2;

layout(location = 0) out vec4 fragColor;

float hash11(float p) { p = fract(p * 0.1031); p *= p + 33.33; p *= p + p; return fract(p); }
float hash12(vec2 p) { vec3 p3 = fract(vec3(p.xyx) * 0.1031); p3 += dot(p3, p3.yzx + 33.33); return fract((p3.x + p3.y) * p3.z); }
float vnoise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash12(i), hash12(i + vec2(1.0, 0.0)), f.x), mix(hash12(i + vec2(0.0, 1.0)), hash12(i + vec2(1.0, 1.0)), f.x), f.y);
}
float fbm(vec2 p) { return vnoise(p) * 0.5 + vnoise(p * 2.03 + 7.1) * 0.3 + vnoise(p * 4.07 + 3.3) * 0.2; }
float luma(vec3 c) { return dot(c, vec3(0.2126, 0.7152, 0.0722)); }

float stars(vec2 p, float cells, float T) {
    vec2 g = p * cells, id = floor(g), f = fract(g) - 0.5;
    float h = hash12(id);
    if (h < 0.955) return 0.0;
    vec2 o = (vec2(hash12(id + 7.1), hash12(id + 3.7)) - 0.5) * 0.6;
    float d = length(f - o);
    float tw = 0.55 + 0.45 * sin(T * (2.0 + h * 3.0) + h * 40.0);
    return smoothstep(0.16, 0.0, d) * tw * (h - 0.955) * 22.0;
}

struct Spot { vec3 at, ray; bool skin, outer; };

vec3 around(vec2 t, vec3 s, vec3 mid) {
    float w = s.x, h = s.y, d = s.z;
    vec3 p;
    if (t.y < d) p = vec3(t.x < d + w ? t.x - d - w * 0.5 : t.x - d - w * 1.5, t.x < d + w ? h * 0.5 : -h * 0.5, d * 0.5 - t.y);
    else {
        float y = h * 0.5 - (t.y - d);
        if (t.x < d) p = vec3(-w * 0.5, y, d * 0.5 - t.x);
        else if (t.x < d + w) p = vec3(t.x - d - w * 0.5, y, -d * 0.5);
        else if (t.x < 2.0 * d + w) p = vec3(w * 0.5, y, t.x - d - w - d * 0.5);
        else p = vec3(w * 0.5 - (t.x - 2.0 * d - w), y, d * 0.5);
    }
    return p + mid;
}

Spot spotAt(vec3 N, vec3 V) {
    Spot o;
    vec2 ts = vec2(textureSize(Sampler0, 0));
    o.skin = ts.x == ts.y && ts.x <= 128.0;
    vec2 t = vUV * (ts.x <= 128.0 ? ts * (64.0 / ts.x) : ts);
    o.outer = o.skin && ((t.x >= 32.0 && t.y < 16.0) || (t.y >= 32.0 && t.y < 48.0) || (t.y >= 48.0 && (t.x < 16.0 || t.x >= 48.0)));
    if (!o.skin) o.at = vec3(t.x, -t.y, 0.0);
    else if (t.y < 16.0) o.at = around(t, vec3(8.0), vec3(0.0, 28.0, 0.0));
    else if (t.y < 32.0) o.at = t.x < 16.0 ? around(t - vec2(0.0, 16.0), vec3(4.0, 12.0, 4.0), vec3(-2.0, 6.0, 0.0))
        : t.x < 40.0 ? around(t - vec2(16.0, 16.0), vec3(8.0, 12.0, 4.0), vec3(0.0, 18.0, 0.0))
        : around(t - vec2(40.0, 16.0), vec3(4.0, 12.0, 4.0), vec3(-6.0, 18.0, 0.0));
    else o.at = t.x < 32.0 ? around(t - vec2(16.0, 48.0), vec3(4.0, 12.0, 4.0), vec3(2.0, 6.0, 0.0))
        : around(t - vec2(32.0, 48.0), vec3(4.0, 12.0, 4.0), vec3(6.0, 18.0, 0.0));
    vec3 lx = dFdx(o.at), ly = dFdy(o.at), px = dFdx(vView), py = dFdy(vView);
    vec3 flatRay = -V + N * dot(N, V);
    float a = dot(px, px), b = dot(px, py), c = dot(py, py), det = max(a * c - b * b, 1e-14);
    float u = dot(flatRay, px), v = dot(flatRay, py);
    vec3 along = (lx * (u * c - v * b) + ly * (v * a - u * b)) / det;
    vec3 face = cross(lx, ly);
    face = dot(face, face) < 1e-12 ? vec3(0.0, 0.0, 1.0) : normalize(face);
    vec3 out3 = o.at - vec3(clamp(o.at.x, -4.0, 4.0) * 0.98, o.at.y, 0.0);
    if (dot(face, out3) < 0.0) face = -face;
    o.ray = clamp(along, -24.0, 24.0) / 16.0 - face * max(dot(N, V), 0.05);
    return o;
}

vec3 toLinear(vec3 c) { return pow(max(c, 0.0), vec3(2.2)); }
vec3 toScreen(vec3 c) { return pow(1.0 - exp(-max(c, 0.0) * 1.7), vec3(1.0 / 2.2)); }

float hash13(vec3 p) { p = fract(p * 0.1031); p += dot(p, p.zyx + 31.32); return fract((p.x + p.y) * p.z); }
float vnoise3(vec3 p) {
    vec3 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(hash13(i), hash13(i + vec3(1, 0, 0)), f.x), mix(hash13(i + vec3(0, 1, 0)), hash13(i + vec3(1, 1, 0)), f.x), f.y),
               mix(mix(hash13(i + vec3(0, 0, 1)), hash13(i + vec3(1, 0, 1)), f.x), mix(hash13(i + vec3(0, 1, 1)), hash13(i + vec3(1, 1, 1)), f.x), f.y), f.z);
}

vec3 eclipse(Spot s, float T) {
    vec3 c1 = toLinear(vEnt.rgb), c2 = toLinear(vC2);
    vec3 sum = vec3(0.0012, 0.0012, 0.0022) + c1 * 0.004;
    for (int i = 0; i < 3; i++) {
        vec3 p = (s.at + s.ray * float(i) * 1.6) * 0.26 - vec3(0.0, T * 0.16, 0.0);
        float n = vnoise3(p) * 0.6 + vnoise3(p * 2.1 + 4.7) * 0.4;
        float vein = pow(clamp(1.0 - abs(2.0 * n - 1.0), 0.0, 1.0), 9.0) * smoothstep(0.42, 0.75, vnoise3(p * 0.45 + 9.0));
        sum += mix(c1, c2, 0.35) * vein * (0.10 - 0.025 * float(i)) * CH_RIM;
    }
    return sum;
}

vec3 auroraBody(Spot s, float T) {
    vec3 c1 = toLinear(vEnt.rgb), c2 = toLinear(vC2);
    vec3 sum = vec3(0.0025, 0.005, 0.012) + c2 * 0.012 + c1 * 0.006;
    for (int i = 0; i < 7; i++) {
        float z = float(i) * 1.05;
        vec3 p = s.at + s.ray * z;
        float bend = vnoise3(vec3(p.x * 0.10, p.y * 0.035, p.z * 0.10 + T * 0.10)) * 7.0;
        float x = p.x + bend, w = p.z - bend * 0.6;
        float sheet = 1.0 - abs(2.0 * vnoise(vec2(x * 0.17 + T * 0.05, w * 0.17 - T * 0.03)) - 1.0);
        sheet = pow(clamp(sheet, 0.0, 1.0), 4.0);
        float rays = 0.45 + 0.75 * vnoise(vec2(x * 0.95 + T * 0.22, w * 0.8));
        float rise = vnoise3(vec3(x * 0.12, p.y * 0.085 - T * 0.10, 3.0));
        float veil = smoothstep(0.18, 0.70, rise);
        sum += mix(c1, c2, smoothstep(0.30, 0.78, rise + (p.y - 16.0) * 0.012)) * sheet * rays * veil * 0.62 * exp(-z * 0.13);
    }
    return sum;
}

vec4 wraith(Spot s, float T) {
    vec3 c1 = toLinear(vEnt.rgb), c2 = toLinear(vC2);
    vec3 C = vec3(0.0);
    float left = 1.0;
    float keep = s.skin ? smoothstep(-3.0, 11.0, s.at.y) : 1.0;
    for (int i = 0; i < 3; i++) {
        vec3 p = (s.at + s.ray * float(i) * 1.5) * 0.24 - vec3(0.0, T * 0.32, 0.0);
        float n = vnoise3(p) * 0.6 + vnoise3(p * 2.1 + 4.7) * 0.4;
        float lit = clamp(0.5 + (n - vnoise3(p + vec3(0.2, 0.5, 0.1))) * 1.4, 0.0, 1.0);
        float a = smoothstep(0.22, 0.72, n - (1.0 - keep) * 0.5 + 0.10) * 0.72;
        C += left * a * (c2 * (0.04 + 0.2 * n) + c1 * (0.03 + 0.42 * lit * lit * n));
        left *= 1.0 - a;
    }
    float a = 1.0 - left;
    return vec4(C / max(a, 1e-3), a);
}

void main() {
    vec4 tex = texture(Sampler0, vUV);
    if (tex.a < 0.1) discard;
    vec3 C = vEnt.rgb;
    vec3 C2 = vC2;
    float A = vEnt.a;

    if (vPass == 2) {
        if (gl_FrontFacing) discard;
        fragColor = vec4(C, A);
        return;
    }

    vec3 N = normalize(vNormal), V = normalize(-vView);
    if (dot(N, V) < 0.0) N = -N;
    float ndv = clamp(dot(N, V), 0.0, 1.0);
    float fres = pow(1.0 - ndv, 2.5);
    vec3 skin = tex.rgb * vColor.rgb;
    float sl = luma(skin);
    vec3 world = CH_FULLBRIGHT == 1 ? vec3(1.0) : max(vLight.rgb, vec3(0.06));
    float T = GameTime * 1200.0 * CH_SPEED;
    vec2 sc = gl_FragCoord.xy / max(ScreenSize.y, 1.0);
    float detail = mix(1.0, 0.45 + 1.1 * sl, CH_SKIN);

    vec3 col;
    float a = A;
    if (vStyle == 0) {
        col = skin * world;
        a = A * tex.a;
    } else if (vStyle == 1) {
        col = C * detail * world;
    } else if (vStyle == 2) {
        vec3 L = normalize(vec3(0.35, 0.85, 0.4));
        float d = max(dot(N, L), 0.0);
        vec3 base = C * detail;
        col = base * (0.3 + 0.8 * d) * world
            + base * pow(max(dot(reflect(-L, N), V), 0.0), 18.0) * 0.35
            + mix(C, C2, 0.5) * fres * 0.55 * CH_RIM;
    } else if (vStyle == 3) {
        float e = clamp(fres * (0.6 + 0.9 * CH_RIM), 0.0, 1.0);
        float fill = vPass == 1 ? 0.34 : 0.1;
        col = mix(C, C2, e) * (0.4 + 1.5 * e) + skin * 0.12 * CH_SKIN;
        a = A * clamp(fill + e * 1.1 + CH_SKIN * 0.1, 0.0, 1.0);
    } else if (vStyle == 4) {
        float lines = 0.55 + 0.45 * sin(gl_FragCoord.y * 1.6 - T * 9.0);
        float sweep = smoothstep(0.9, 1.0, fract(sc.y * 0.9 - T * 0.25));
        float flick = 0.88 + 0.12 * step(0.35, hash11(floor(T * 14.0)));
        col = (C * (0.25 + 0.45 * lines) + C2 * fres * 1.3 * CH_RIM + C * sweep * 1.4 + skin * 0.3 * CH_SKIN) * flick;
        a = A * clamp(0.22 + 0.3 * lines + 0.7 * fres * CH_RIM + sweep * 0.5, 0.0, 1.0);
    } else if (vStyle == 5) {
        vec3 tinted = skin * C * 1.7;
        col = mix(tinted, skin, CH_SKIN * 0.8) * world + C * fres * 0.45 * CH_RIM;
        a = A * tex.a;
    } else if (vStyle == 6) {
        vec3 R = reflect(-V, N);
        vec3 sky = mix(vec3(0.85, 0.9, 1.0), C2, 0.35);
        vec3 env = mix(C * 0.22, sky, smoothstep(-0.12, 0.12, R.y));
        env += smoothstep(0.03, 0.0, abs(R.y - 0.02)) * 0.6;
        env += pow(max(dot(R, normalize(vec3(0.4, 0.75, 0.3))), 0.0), 60.0) * 2.0;
        col = env * mix(vec3(1.0), C, 0.45) * mix(1.0, 0.6 + 0.8 * sl, CH_SKIN) + C2 * fres * 0.3 * CH_RIM;
    } else if (vStyle == 7) {
        vec2 p = sc * 2.2 + vec2(T * 0.01, 0.0);
        float neb = fbm(p * 1.4 + vec2(0.0, T * 0.02));
        float dust = fbm(p * 3.1 - 4.0);
        vec3 deep = vec3(0.012, 0.01, 0.035) + C * 0.03;
        vec3 cloud = mix(C, C2, smoothstep(0.35, 0.8, dust)) * smoothstep(0.42, 0.85, neb) * 0.75;
        float s = stars(sc + vec2(T * 0.004, 0.0), 70.0, T) + stars(sc * 1.7 + 3.1, 70.0, T) * 0.6;
        col = deep + cloud + vec3(s) * (0.8 + 0.4 * neb) + C2 * fres * 0.7 * CH_RIM;
    } else if (vStyle >= 9) {
        Spot s = spotAt(N, V);
        if (s.outer || vStyle == 12 && textureSize(Sampler0, 0).x <= 128) discard;
        if (vStyle == 9) col = toScreen(eclipse(s, T));
        else if (vStyle == 10) col = toScreen(auroraBody(s, T));
        else {
            vec4 w = wraith(s, T);
            if (w.a < 0.02) discard;
            col = toScreen(w.rgb);
            a = A * w.a;
        }
        col = mix(col, col * (0.55 + 0.9 * sl), CH_SKIN * 0.25);
    } else {
        vec2 p = vUV * 14.0;
        float n1 = fbm(p + vec2(0.0, T * 0.3)), n2 = fbm(p * 1.7 - vec2(T * 0.15, 0.0) + 7.3);
        float veins = 1.0 - smoothstep(0.0, 0.045 + 0.03 * n2, abs(n1 - 0.5));
        float pulse = 0.8 + 0.2 * sin(T * 2.2 + n2 * 9.0);
        float heat = clamp(veins * pulse + smoothstep(0.62, 0.9, n2) * 0.25, 0.0, 1.0);
        vec3 rock = (vec3(0.05, 0.035, 0.03) + C * 0.03) * (0.55 + 0.9 * sl * CH_SKIN) * (0.7 + 0.5 * vnoise(p * 3.0));
        vec3 glow = mix(C, vec3(1.0, 0.92, 0.7), veins * veins * 0.7) * 2.4;
        col = mix(rock, glow, heat) + C * fres * 0.35 * CH_RIM;
    }

    col += C * vFlash * 0.5;
    col = mix(vec3(luma(col)), col, CH_SAT) * CH_BRIGHT;
    fragColor = vec4(col, clamp(a, 0.0, 1.0));
}
