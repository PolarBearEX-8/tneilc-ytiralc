#version 330 core
in vec2 vUV;
in vec4 vColor;
in vec2 vAux;
in vec3 vPos;
out vec4 fragColor;

uniform float uTime;
uniform float uGlow;

float hash12(vec2 p) { vec3 p3 = fract(vec3(p.xyx) * 0.1031); p3 += dot(p3, p3.yzx + 33.33); return fract((p3.x + p3.y) * p3.z); }
float vnoise(vec2 p) { vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash12(i), hash12(i + vec2(1, 0)), f.x), mix(hash12(i + vec2(0, 1)), hash12(i + vec2(1, 1)), f.x), f.y); }
float fbm(vec2 p) { float s = 0.0, a = 0.5; for (int i = 0; i < 3; i++) { s += a * vnoise(p); p = p * 2.07 + 5.3; a *= 0.5; } return s / 0.875; }
vec2 rot(vec2 p, float a) { float c = cos(a), s = sin(a); return vec2(c * p.x - s * p.y, s * p.x + c * p.y); }
float voronoiEdge(vec2 p) {
    vec2 g = floor(p), f = fract(p);
    float d1 = 8.0, d2 = 8.0;
    for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) {
        vec2 b = vec2(float(i), float(j));
        vec2 o = vec2(hash12(g + b), hash12(g + b + 17.3));
        float d = length(b + o - f);
        if (d < d1) { d2 = d1; d1 = d; } else if (d < d2) d2 = d;
    }
    return d2 - d1;
}
vec3 tone(vec3 e) {
    float m = max(max(e.r, e.g), e.b);
    e = mix(e, vec3(m), smoothstep(1.2, 4.0, m) * 0.5);
    float k = m < 0.6 ? 1.0 : (0.6 + 0.4 * (1.0 - exp(-(m - 0.6) / 0.4))) / m;
    return e * k;
}

void main() {
    float kind = floor(vAux.x + 0.0005);
    float seed = fract(vAux.x) / 0.999;
    float age = vAux.y;
    vec2 p = vUV;
    vec3 c = vColor.rgb;
    float op = vColor.a * smoothstep(0.3, 1.1, length(vPos));
    int k = int(kind + 0.5);
    float r2 = dot(p, p);
    float win = clamp(1.0 - r2, 0.0, 1.0); win *= win;

    if (k == 0 || k == 1 || k == 3) {
        float r = sqrt(r2);
        vec2 q = rot(p, seed * 6.283 + age * (seed - 0.5) * 1.6) * 1.25 + seed * 17.0;
        vec2 wp = vec2(vnoise(q * 0.8 + age * 0.5), vnoise(q * 0.8 + 7.7 - age * 0.4)) - 0.5;
        float n = fbm(q + wp * 1.8 + vec2(0.0, -age * 0.9));
        float n2 = vnoise(q * 2.4 + wp * 2.0 + vec2(age * 0.9, 0.0));
        float field = (1.0 - r * 1.25) + (n - 0.5) * 1.15;
        if (k == 1) {
            float core = smoothstep(-0.15, 1.05, field) * win;
            float shadow = smoothstep(-0.4, 0.25, field) * win * 0.14;
            float thin = smoothstep(-0.14, 0.1, field) * (1.0 - smoothstep(0.1, 0.42, field)) * win;
            float lit = clamp(dot(p / max(r, 1e-3), vec2(0.3, 0.95)) * 0.5 + 0.5, 0.0, 1.0);
            float rim = thin * (0.25 + 0.75 * smoothstep(0.15, 0.8, age)) * smoothstep(0.35, 0.75, n2 + 0.25 * lit) * (0.35 + 0.65 * lit);
            float al = clamp(core * 0.6 + shadow * (1.0 - core), 0.0, 1.0) * op;
            vec3 rgb = vec3(0.008, 0.007, 0.014) * al + tone(c * rim * 1.15 * uGlow) * op;
            fragColor = vec4(rgb, al);
            return;
        }
        if (k == 3) {
            float dens = smoothstep(0.0, 0.75, field) * win;
            float al = dens * op * 0.38;
            fragColor = vec4(c * (0.8 + 0.25 * n) * al + c * dens * op * 0.06 * uGlow, al);
            return;
        }
        float dens = smoothstep(0.02, 0.62, field) * win;
        float lit = 0.72 + 0.28 * clamp(p.y * 0.9 + 0.2, -1.0, 1.0) + (n - 0.5) * 0.25;
        float al = dens * op * 0.62;
        fragColor = vec4(c * lit * al, al);
        return;
    }
    if (k == 2) {
        float r = sqrt(r2);
        vec2 q = vec2(p.x * 1.5 + seed * 9.0, p.y * 1.3 - age * 2.6 - uTime * 0.6);
        float n = fbm(q);
        float field = (1.0 - r * 1.35) + (n - 0.5) * 1.0 + p.y * 0.15;
        float dens = smoothstep(0.02, 0.6, field) * win;
        float T = dens * pow(1.0 - age, 0.75) * 1.35;
        vec3 deep = vec3(0.45, 0.05, 0.01);
        vec3 col = mix(deep, c, smoothstep(0.1, 0.5, T));
        col = mix(col, vec3(1.0, 0.86, 0.55), smoothstep(0.6, 1.1, T));
        vec3 e = col * T * 1.9;
        float soot = dens * smoothstep(0.55, 1.0, age) * 0.18;
        float al = (dens * 0.12 + soot) * op;
        fragColor = vec4(tone(e * uGlow) * op, al);
        return;
    }
    if (k == 4 || k == 5) {
        float L = max(age, 1.0);
        float dx = max(abs(p.x) - (L - 1.0), 0.0);
        float d2 = dx * dx + p.y * p.y;
        float w2 = clamp(1.0 - d2, 0.0, 1.0); w2 *= w2;
        float core = exp(-d2 * 26.0);
        float glow = exp(-d2 * 4.5) * w2;
        vec3 e;
        if (k == 4) {
            float flick = 0.82 + 0.18 * sin(uTime * 31.0 + seed * 60.0);
            e = (mix(c, vec3(1.0), 0.45) * core * 2.0 + c * glow * 0.55) * flick;
        } else {
            float tw = 0.5 + 0.5 * sin(uTime * (4.0 + 7.0 * seed) + seed * 60.0);
            vec2 sp = rot(p, seed * 3.0 + uTime * 0.4);
            float flare = (exp(-abs(sp.x) * 18.0) * exp(-sp.y * sp.y * 4.0) + exp(-abs(sp.y) * 18.0) * exp(-sp.x * sp.x * 4.0)) * w2;
            e = mix(c, vec3(1.0), 0.4) * (core * 1.5 + flare * 0.9 * tw) * (0.6 + 0.4 * tw) + c * glow * 0.35;
        }
        fragColor = vec4(tone(e * uGlow) * op, (core * 0.3 + glow * 0.06) * op);
        return;
    }
    if (k == 6) {
        float r = sqrt(r2);
        float ang = atan(p.y, p.x);
        float edge = 0.6 + 0.22 * vnoise(vec2(ang * 2.5, seed * 9.0)) + 0.14 * pow(abs(cos(ang * 3.0 + seed * 6.0)), 8.0);
        float m = smoothstep(edge, edge - 0.3, r) * win;
        float crystal = 1.0 - smoothstep(0.0, 0.07, voronoiEdge(p * 4.2 + seed * 11.0));
        float fern = pow(abs(cos(ang * 6.0 + seed)), 24.0) * smoothstep(edge, 0.05, r);
        float glint = pow(hash12(floor(p * 9.0) + seed * 7.0), 18.0) * (0.5 + 0.5 * sin(uTime * 5.0 + seed * 40.0 + p.x * 9.0));
        float al = m * (0.38 + crystal * 0.38 + fern * 0.3) * op;
        vec3 col = mix(c * 0.75, vec3(0.94, 0.98, 1.0), crystal * 0.6 + fern * 0.5);
        fragColor = vec4(col * al + tone(c * (crystal * 0.25 + glint * 1.4) * uGlow) * m * op, al);
        return;
    }
    if (k == 7) {
        vec2 q = vec2(p.y, -p.x);
        float sole = length((q - vec2(0.0, -0.15)) * vec2(2.6, 1.25)) - 0.55;
        float heel = length((q - vec2(0.0, 0.55)) * vec2(2.4, 2.6)) - 0.42;
        float toes = 1e3;
        for (int i = 0; i < 4; i++) {
            float fi = float(i);
            vec2 tc = vec2((fi - 1.5) * 0.17 * (seed < 0.5 ? 1.0 : -1.0), -0.82 + abs(fi - 1.5) * 0.06);
            toes = min(toes, length(q - tc) - (0.085 - fi * 0.008));
        }
        float sd = min(min(sole, heel), toes);
        float fill = smoothstep(0.05, -0.05, sd);
        float rim = exp(-abs(sd) * 22.0);
        float bloom = exp(-max(sd, 0.0) * 6.0) * 0.25;
        float cool = 1.0 - age;
        vec3 e = c * (fill * 0.9 * cool + rim * 1.8 * (0.4 + 0.6 * cool) + bloom * 1.4 * cool);
        fragColor = vec4(tone(e * uGlow) * op * win, (fill * 0.22 + rim * 0.1) * op * win);
        return;
    }
    if (k == 8) {
        float r = sqrt(r2);
        float n = vnoise(p * 3.5 + seed * 9.0);
        float m = smoothstep(0.85, 0.25, r + (n - 0.5) * 0.45) * win;
        float ring = exp(-abs(r - 0.32 - n * 0.22) * 12.0) * m;
        float hot = pow(max(0.0, 1.0 - age * 1.6), 2.0);
        vec3 e = c * ring * hot * 1.4 + vec3(1.0, 0.55, 0.2) * ring * hot * hot * 0.6;
        float al = m * 0.42 * op;
        fragColor = vec4(vec3(0.018, 0.012, 0.01) * al + tone(e * uGlow) * op, al);
        return;
    }
    if (k == 9 || k == 10) {
        float u = p.x, v = p.y;
        float along = smoothstep(0.0, 0.35, u) * smoothstep(1.0, 0.85, u);
        float wv = clamp(1.0 - v * v, 0.0, 1.0);
        if (k == 10) {
            float fade = smoothstep(0.0, 0.4, u) * smoothstep(1.0, 0.6, u);
            float n = vnoise(vec2(u * 2.2 + seed * 13.0, age * 1.5 + v * 0.7));
            float dens = exp(-v * v * 3.2) * wv * (0.45 + 0.65 * n);
            float rim = (exp(-v * v * 1.0) - exp(-v * v * 4.0)) * wv * smoothstep(0.25, 0.7, n);
            float al = clamp(dens * 0.3, 0.0, 1.0) * fade * op;
            fragColor = vec4(vec3(0.008, 0.007, 0.014) * al + tone(c * rim * 0.7 * uGlow) * fade * op, al);
            return;
        }
        float core = exp(-v * v * 7.0), glow = exp(-v * v * 1.6) * wv;
        vec3 e = mix(c, vec3(1.0), 0.3) * core * 0.85 + c * glow * 0.45;
        fragColor = vec4(tone(e * uGlow) * along * op, (core * 0.12) * along * op);
        return;
    }
    float pulse = 0.85 + 0.15 * sin(uTime * 6.0 + seed * 30.0);
    vec3 e = mix(c, vec3(1.0), 0.6) * exp(-r2 * 14.0) * 2.2 * pulse + c * exp(-r2 * 3.0) * 0.7 * win;
    fragColor = vec4(tone(e * uGlow) * op, exp(-r2 * 8.0) * 0.3 * op);
}
