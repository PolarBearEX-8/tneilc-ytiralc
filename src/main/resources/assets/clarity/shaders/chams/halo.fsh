#version 330 core

in vec2 uv;
out vec4 fragColor;

#if VARIANT == 0

uniform sampler2D uDepth;
uniform mat4 uInvViewProj;
uniform vec4 uBox[24];
uniform vec4 uRect;
uniform vec2 uWeight;
uniform float uTile;

vec3 at(vec2 ndc, float z) {
    vec4 w = uInvViewProj * vec4(ndc, z, 1.0);
    return w.xyz / w.w;
}

vec4 cover(vec2 p) {
    vec2 ndc = uRect.xy + (p * 2.0 - 1.0) * uRect.zw;
    vec3 rd = normalize(at(ndc, 0.0));
    float near = 1e5, keep = 1.0;
    for (int i = 0; i < 6; i++) {
        vec3 c = uBox[i * 4].xyz;
        vec4 a = uBox[i * 4 + 1], b = uBox[i * 4 + 2], w = uBox[i * 4 + 3];
        vec3 h = vec3(a.w, b.w, w.w);
        vec3 o = -vec3(dot(c, a.xyz), dot(c, b.xyz), dot(c, w.xyz));
        vec3 k = vec3(dot(rd, a.xyz), dot(rd, b.xyz), dot(rd, w.xyz));
        k = mix(k, vec3(1e-5), lessThan(abs(k), vec3(1e-5)));
        vec3 t0 = (-h - o) / k, t1 = (h - o) / k;
        vec3 lo = min(t0, t1), hi = max(t0, t1);
        float enter = max(lo.x, max(lo.y, lo.z)), leave = min(hi.x, min(hi.y, hi.z));
        if (enter >= leave || leave <= 0.0 || enter >= near) continue;
        near = max(enter, 0.0);
        float down = clamp((o.y + k.y * near) / h.y * 0.5 + 0.5, 0.0, 1.0);
        keep = i >= 4 ? 1.0 - 0.70 * smoothstep(0.30, 1.0, down) : i >= 2 ? 1.0 - 0.30 * smoothstep(0.45, 1.0, down) : 1.0;
    }
    if (near > 9e4) return vec4(0.0);
    vec2 s = ndc * 0.5 + 0.5;
    float surf = 1e5;
    if (all(greaterThan(s, vec2(0.0))) && all(lessThan(s, vec2(1.0)))) {
        float d = texture(uDepth, s).r;
        if (d < 0.99999) surf = length(at(s * 2.0 - 1.0, d * 2.0 - 1.0));
    }
    float seen = surf < near - 0.15 ? uWeight.y : uWeight.x;
    float worn = surf < near - 0.018 && surf > near - 0.15 ? seen : 0.0;
    return vec4(seen, 1.0, keep, worn);
}

void main() {
    float e = 1.0 / uTile;
    vec3 rd = normalize(at(uRect.xy + (uv * 2.0 - 1.0) * uRect.zw, 0.0));
    vec3 c = uBox[4].xyz;
    float along = max(dot(rd, c), 0.0);
    if (dot(c, c) - along * along > 2.1) { fragColor = vec4(0.0); return; }
    fragColor = (cover(uv + e * vec2(-0.125, -0.375)) + cover(uv + e * vec2(0.375, -0.125))
               + cover(uv + e * vec2(0.125, 0.375)) + cover(uv + e * vec2(-0.375, 0.125))) * 0.25;
}

#elif VARIANT == 1

uniform sampler2D uSource;
uniform vec2 uStep;

void main() {
    fragColor = texture(uSource, uv) * 0.2270270
              + (texture(uSource, uv + uStep * 1.3846154) + texture(uSource, uv - uStep * 1.3846154)) * 0.3162162
              + (texture(uSource, uv + uStep * 3.2307692) + texture(uSource, uv - uStep * 3.2307692)) * 0.0702703;
}

#elif VARIANT == 3

uniform sampler2D uDepth;
uniform mat4 uInvViewProj;
uniform vec4 uLamp[72], uTint[24], uTintB[24];
uniform float uReach, uTime;
uniform int uCount;

flat in vec4 share[6];

float h13(vec3 p) { p = fract(p * 0.1031); p += dot(p, p.zyx + 31.32); return fract((p.x + p.y) * p.z); }
float vn(vec3 p) {
    vec3 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(h13(i), h13(i + vec3(1, 0, 0)), f.x), mix(h13(i + vec3(0, 1, 0)), h13(i + vec3(1, 1, 0)), f.x), f.y),
               mix(mix(h13(i + vec3(0, 0, 1)), h13(i + vec3(1, 0, 1)), f.x), mix(h13(i + vec3(0, 1, 1)), h13(i + vec3(1, 1, 1)), f.x), f.y), f.z);
}

vec3 lift(vec3 c) {
    c = 1.0 - exp(-c * 1.25);
    return c * 2.55 / (c * 1.75 + 0.80 * sqrt(c + 0.034));
}

void main() {
    float d = texture(uDepth, uv).r;
    vec4 wp = uInvViewProj * vec4(uv * 2.0 - 1.0, d * 2.0 - 1.0, 1.0);
    vec3 at = wp.xyz / wp.w;
    float len = length(at);
    vec3 rd = at / len;
    float surf = d >= 0.99999 ? 1e5 : len;
    float limit = uReach * uReach, hue = -1.0;
    vec3 sum = vec3(0.0);
    for (int i = 0; i < uCount; i++) {
        float seen = share[i >> 2][i & 3];
        if (seen < 0.002) continue;
        vec3 body = uLamp[i * 3 + 1].xyz;
        float t = max(dot(rd, body), 0.0);
        if (dot(body, body) - t * t >= limit * 1.4) continue;
        float glow = 0.0;
        for (int k = 0; k < 3; k++) {
            vec4 c = uLamp[i * 3 + k];
            float along = dot(rd, c.xyz), all2 = dot(c.xyz, c.xyz);
            float r2 = along > 0.0 ? max(all2 - along * along, 0.0) : all2;
            float edge = max(1.0 - r2 / limit, 0.0);
            edge *= edge;
            float before = mix(0.5 + atan((surf - along) * inversesqrt(r2 + 0.09)) * 0.31830989, 1.0, uTintB[i].w);
            glow += c.w * edge * edge * before / (1.0 + r2 * 3.2 + r2 * r2 * 0.9);
        }
        if (glow <= 0.0) continue;
        vec3 tint = uTint[i].rgb;
        if (uTint[i].w > 0.5) {
            if (hue < 0.0) hue = smoothstep(0.20, 0.80, vn(rd * 5.0 + vec3(0.0, -uTime * 0.16, uTime * 0.05)));
            tint = mix(uTintB[i].rgb, tint, hue);
        }
        sum += tint * glow * seen;
    }
    vec3 col = lift(sum);
    float top = max(col.r, max(col.g, col.b));
    if (top <= 0.0) discard;
    vec2 g = gl_FragCoord.xy + fract(uTime * 5.71) * vec2(47.3, 83.1);
    float n = fract(52.9829189 * fract(dot(g, vec2(0.06711056, 0.00583715)))) - 0.5;
    fragColor = vec4(col + n / 255.0, top * 0.80);
}

#else

uniform sampler2D uDepth, uNear, uMid, uWide;
uniform mat4 uInvViewProj;
uniform vec4 uRect, uCell;
uniform vec3 uC1, uC2;
uniform float uPower, uTime, uSeed, uSpan, uDist, uShown, uWalls, uFull;
uniform int uKind;

float h12(vec2 p) { vec3 q = fract(vec3(p.xyx) * 0.1031); q += dot(q, q.yzx + 33.33); return fract((q.x + q.y) * q.z); }
float vn(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * f * (f * (f * 6.0 - 15.0) + 10.0);
    return mix(mix(h12(i), h12(i + vec2(1.0, 0.0)), f.x), mix(h12(i + vec2(0.0, 1.0)), h12(i + vec2(1.0, 1.0)), f.x), f.y);
}
float fbm(vec2 p) {
    float s = vn(p) * 0.52;
    p = mat2(0.80, 0.60, -0.60, 0.80) * p * 2.03 + 11.7;
    s += vn(p) * 0.28;
    p = mat2(0.80, 0.60, -0.60, 0.80) * p * 2.01 + 5.3;
    return s + vn(p) * 0.20;
}

vec2 cell(vec2 p) { return uCell.xy + clamp(p, vec2(0.012), vec2(0.988)) * uCell.zw; }

vec4 smoothTap(sampler2D t, vec2 p) {
    vec2 size = vec2(textureSize(t, 0));
    vec2 q = p * size - 0.5, f = fract(q), i = q - f;
    vec2 f2 = f * f, f3 = f2 * f;
    vec2 w0 = (1.0 - f) * (1.0 - f) * (1.0 - f) / 6.0;
    vec2 w1 = (4.0 - 6.0 * f2 + 3.0 * f3) / 6.0;
    vec2 w3 = f3 / 6.0;
    vec2 w2 = 1.0 - w0 - w1 - w3;
    vec2 g0 = w0 + w1, g1 = w2 + w3;
    vec2 a = (i - 0.5 + w1 / g0) / size + 0.0, b = (i + 1.5 + w3 / g1) / size;
    return (texture(t, a) * g0.x + texture(t, vec2(b.x, a.y)) * g1.x) * g0.y
         + (texture(t, vec2(a.x, b.y)) * g0.x + texture(t, b) * g1.x) * g1.y;
}

vec3 lift(vec3 c) {
    c = 1.0 - exp(-c * 1.25);
    return c * 2.55 / (c * 1.75 + 0.80 * sqrt(c + 0.034));
}

float grain() {
    vec2 g = gl_FragCoord.xy + fract(uTime * 7.13) * vec2(61.7, 37.3);
    return fract(52.9829189 * fract(dot(g, vec2(0.06711056, 0.00583715)))) - 0.5;
}

void main() {
    vec2 p = ((uv * 2.0 - 1.0) - uRect.xy) / uRect.zw * 0.5 + 0.5;
    vec2 e = abs(p * 2.0 - 1.0);
    if (max(e.x, e.y) >= 0.70) discard;
    float d = texture(uDepth, uv).r;
    vec4 wp = uInvViewProj * vec4(uv * 2.0 - 1.0, d * 2.0 - 1.0, 1.0);
    vec3 at = wp.xyz / wp.w;
    float surf = d >= 0.99999 ? 1e5 : length(at);
    float window = (1.0 - smoothstep(0.50, 0.70, e.x)) * (1.0 - smoothstep(0.50, 0.70, e.y));
    vec2 q = (p * 2.0 - 1.0) * uSpan;
    vec4 w = smoothTap(uWide, cell(p)) * window;
    if (w.g < 0.0015) discard;
    vec4 n = vec4(0.0), m = vec4(0.0);
    if (w.g > 0.012) {
        float on = smoothstep(0.012, 0.03, w.g);
        n = smoothTap(uNear, cell(p)) * on;
        m = smoothTap(uMid, cell(p)) * on;
    }
    if (uKind == 2 && m.g + w.g < 0.004) discard;
    float clear = mix(0.5 + atan((surf - uDist) / 0.55) * 0.31830989, 1.0, uWalls);
    float fill = smoothstep(0.52, 0.80, w.r / max(w.g * uFull, 0.004));
    n.r = mix(n.r, n.g * uFull, fill);
    m.r = mix(m.r, m.g * uFull, fill);
    float ahead = max(smoothstep(-0.44, -0.28, surf - uDist), uWalls);

    if (uKind == 2) {
        vec3 C = vec3(0.0);
        float T = 1.0;
        for (int i = 0; i < 3; i++) {
            float k = float(i);
            vec2 s = q * (1.0 + 0.14 * k) + vec2(uSeed + k * 3.7, k * 1.9);
            vec2 sway = vec2(vn(s * 2.3 - vec2(0.0, uTime * 0.42)), vn(s * 2.3 + vec2(7.3, -uTime * 0.47))) - 0.5;
            vec2 r = s * vec2(3.0, 1.7) + sway * 0.8 - vec2(0.0, uTime * 0.62);
            float f = fbm(r), g = fbm(r + vec2(0.18, 0.34));
            vec2 bend = (sway * (0.07 + 0.17 * k) - vec2(0.0, 0.02 + 0.11 * k * f)) / (2.0 * uSpan);
            vec2 at = cell(p + bend);
            vec4 a = texture(uNear, at), b = texture(uMid, at), c = texture(uWide, at);
            a.b *= mix(a.r / max(a.g, 0.02), uFull, fill);
            b.b *= mix(b.r / max(b.g, 0.02), uFull, fill);
            c.b *= mix(c.r / max(c.g, 0.02), uFull, fill);
            float cov = i == 0 ? a.b * 0.94 + b.b * 0.10 : i == 1 ? a.b * 0.45 + b.b * 0.62 : b.b * 0.55 + c.b * 0.62 * uPower;
            float body = i == 0 ? smoothstep(0.26, 0.86, cov + (f - 0.5) * (1.10 - 0.62 * cov))
                                : smoothstep(0.24, 1.05, cov + (f - 0.5) * 1.15) * (0.62 - 0.14 * k);
            body *= smoothstep(0.0, 0.20, cov);
            float lit = clamp(0.5 + (f - g) * 1.7, 0.0, 1.0);
            float thin = 1.0 - smoothstep(0.25, 0.95, cov);
            vec3 col = uC2 * (0.10 + 0.35 * f) + uC1 * (0.012 + 0.20 * lit * lit * f + 0.42 * thin * f);
            float al = body * 0.93;
            C += T * al * col;
            T *= 1.0 - al;
        }
        float worn = clamp(n.a / max(n.g, 0.05), 0.0, 1.0);
        float A = (1.0 - T) * ahead * window * uShown * (1.0 - 0.78 * worn);
        if (A < 0.003) discard;
        vec3 col = pow(1.0 - exp(-C / max(1.0 - T, 1e-3) * 1.9), vec3(1.0 / 2.2));
        fragColor = vec4((col + grain() / 255.0) * A, A);
        return;
    }

    float around = 1.0 - n.g;
    float vis = clamp(n.r / max(n.g, 0.02), 0.0, 1.0);
    float rim = 4.0 * n.g * around;
    vec2 turn = q * 0.95 + uSeed;
    float drift = uKind == 0 && m.g + w.g < 0.002 ? 0.5 : vn(turn - vec2(0.0, uTime * 0.30)) * 0.6 + vn(turn * 2.1 + vec2(uTime * 0.12, -uTime * 0.46)) * 0.4;
    float near = smoothstep(0.0, 0.5, m.g + w.g);
    float hue = drift;
    drift = mix(0.5, drift, near);
    vec3 glow, body = vec3(0.0);
    float solid = 0.0;
    if (uKind == 0) {
        float flare = smoothstep(0.22, 0.78, drift);
        float lead = 0.55 + 0.45 * smoothstep(-0.9, 0.9, dot(q, vec2(0.45, 0.80)));
        float light = m.r * (0.16 + 0.16 * flare) + w.r * (0.20 + 0.24 * flare);
        glow = mix(uC1, uC2, 0.45 * (1.0 - near)) * light * clear * around * 1.15;
        glow += uC1 * pow(rim, 3.0) * vis * (0.16 + 0.34 * flare) * lead;
        glow += mix(vec3(1.0), uC1, 0.42) * pow(rim, 18.0) * vis * (0.08 + 0.60 * flare) * lead;
        float worn = clamp(n.a / max(n.g, 0.05), 0.0, 1.0);
        solid = smoothstep(0.30, 0.66, n.r) * (1.0 - 0.92 * worn) * ahead;
        if (solid > 0.003) {
            body = vec3(0.0012, 0.0011, 0.0018) + uC1 * 0.0035;
            for (int i = 0; i < 2; i++) {
                float k = float(i);
                vec2 s = q * (2.6 + 0.9 * k) + vec2(uSeed + k * 4.1, -uTime * (0.11 + 0.05 * k));
                float e = vn(s + (vn(s * 1.7 + 3.0) - 0.5) * 0.7);
                float vein = pow(1.0 - abs(2.0 * e - 1.0), 12.0);
                body += mix(uC1, uC2, 0.35) * vein * smoothstep(0.45, 0.80, vn(s * 0.6 + 8.0)) * (0.16 - 0.06 * k);
            }
        }
    } else {
        vec3 tint = mix(uC2, uC1, smoothstep(0.20, 0.80, hue + q.y * 0.08 / (1.0 + abs(q.y) * 0.5)));
        glow = tint * (m.r * 0.18 + w.r * (0.14 + 0.18 * drift)) * clear * (0.25 + 0.75 * around);
        float worn = clamp(n.a / max(n.g, 0.05), 0.0, 1.0);
        solid = smoothstep(0.20, 0.86, n.r) * 0.90 * (1.0 - 0.80 * worn) * ahead;
        if (solid > 0.003) {
            body = uC2 * 0.030 + uC1 * 0.010 + vec3(0.002, 0.004, 0.010);
            for (int i = 0; i < 5; i++) {
                float k = float(i);
                vec2 s = q * (1.0 + 0.10 * k) + vec2(uSeed * 0.7 + k * 0.63, k * 0.37);
                float wave = (vn(vec2(s.x * 1.5 + k * 3.1, s.y * 0.8 - uTime * 0.16)) - 0.5) * 1.5;
                float x = s.x * 2.1 + wave + uTime * 0.05 * (k - 2.0);
                float sheet = pow(1.0 - abs(2.0 * vn(vec2(x, k * 7.7 + uTime * 0.07)) - 1.0), 3.5);
                float rays = 0.40 + 0.85 * vn(vec2(x * 9.0 + uTime * 0.35, s.y * 0.5 + k * 4.0));
                float high = vn(vec2(x * 0.8 + k, s.y * 1.15 - uTime * 0.22 + k * 5.0));
                body += mix(uC1, uC2, smoothstep(0.28, 0.74, high + q.y * 0.13)) * sheet * rays * smoothstep(0.10, 0.62, high) * (0.62 - 0.07 * k);
            }
            body += tint * rim * 0.14;
        }
    }
    glow *= uPower;
    glow = lift(glow) * uShown;
    float top = max(glow.r, max(glow.g, glow.b));
    solid *= uShown;
    body = pow(1.0 - exp(-body * 1.9), vec3(1.0 / 2.2)) * solid;
    vec3 col = body + glow * (1.0 - 0.55 * solid) + grain() / 255.0;
    fragColor = vec4(col, clamp(1.0 - (1.0 - solid) * (1.0 - top * 0.80), 0.0, 1.0));
}

#endif
