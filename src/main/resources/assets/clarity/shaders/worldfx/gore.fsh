#version 330 core
in vec3 vPos;
in vec3 vN;
in vec2 vUV;
in vec2 vAux;
flat in float vMat;
out vec4 fragColor;

uniform sampler2D uTex;
uniform vec3  uSun;
uniform float uDay, uLight, uTime;
uniform vec3  uBlood;
uniform vec3  uGlow;
uniform float uOpacity;
uniform float uStainFade;
uniform float uGlowAmt;

const float PI = 3.14159265;
float hash12(vec2 p) { vec3 p3 = fract(vec3(p.xyx) * 0.1031); p3 += dot(p3, p3.yzx + 33.33); return fract((p3.x + p3.y) * p3.z); }
float vnoise(vec2 p) {
    vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash12(i), hash12(i + vec2(1, 0)), f.x), mix(hash12(i + vec2(0, 1)), hash12(i + vec2(1, 1)), f.x), f.y);
}
float fbm(vec2 p) { float s = 0.0, a = 0.5; for (int i = 0; i < 4; i++) { s += a * vnoise(p); p = p * 2.07 + 5.3; a *= 0.5; } return s / 0.9375; }
float sat(float x) { return clamp(x, 0.0, 1.0); }

vec3 gSun, gSky, gGnd;
void lights() {
    float k = mix(0.18, 1.0, uLight);
    gSun = mix(vec3(0.26, 0.31, 0.50), vec3(1.0, 0.95, 0.86), uDay) * mix(0.35, 1.0, uDay) * k;
    gSky = mix(vec3(0.07, 0.09, 0.17), vec3(0.44, 0.54, 0.72), uDay) * k + 0.03;
    gGnd = mix(vec3(0.04, 0.04, 0.05), vec3(0.30, 0.27, 0.22), uDay) * k + 0.02;
}
vec3 env(vec3 r, vec3 L) {
    vec3 c = mix(gGnd, gSky * 1.2, smoothstep(-0.25, 0.4, r.y));
    return c + gSun * pow(max(dot(r, L), 0.0), 60.0) * 2.0;
}
vec3 shade(vec3 alb, float rough, float metal, float wet, vec3 N, vec3 V, vec3 L) {
    float ndl = dot(N, L);
    vec3 amb = mix(gGnd, gSky, N.y * 0.5 + 0.5);
    vec3 c = alb * (1.0 - metal) * (gSun * sat((ndl + 0.25) / 1.25) * 0.9 + amb * 0.85);
    vec3 H = normalize(L + V);
    float a = max(rough * rough, 0.003);
    float ndh = sat(dot(N, H)), ndv = sat(dot(N, V));
    float d = ndh * ndh * (a * a - 1.0) + 1.0;
    vec3 F0 = mix(vec3(0.04), alb, metal);
    vec3 F = F0 + (1.0 - F0) * pow(1.0 - ndv, 5.0);
    c += gSun * F * min(a * a / (PI * d * d), 40.0) * sat(ndl) * 0.3;
    c += env(reflect(-V, N), L) * F * (1.0 - rough) * mix(0.4, 1.0, metal);
    c += alb * metal * amb * 0.5;
    if (wet > 0.0) {
        float aw = 0.08;
        float dw = ndh * ndh * (aw * aw - 1.0) + 1.0;
        float Fw = 0.03 + 0.47 * pow(1.0 - ndv, 5.0);
        c += gSun * min(aw * aw / (PI * dw * dw), 14.0) * sat(ndl) * 0.05 * wet;
        c += env(reflect(-V, N), L) * Fw * wet * 0.3;
    }
    return c;
}

void main() {
    lights();
    int mat = int(vMat + 0.5);
    vec3 V = normalize(-vPos);
    vec3 L = normalize(uSun);
    vec3 N = normalize(vN);
    if (dot(N, V) < 0.0) N = -N;
    vec2 uv = vUV;
    vec4 o;

    if (mat == 0 || mat == 16) {
        vec4 t = texture(uTex, uv);
        if (t.a < 0.1) discard;
        float al = abs(vAux.y);
        float sh = 0.62 + 0.38 * max(N.y, 0.0) - 0.12 * max(-N.y, 0.0) + 0.08 * abs(N.x);
        vec3 c = t.rgb * sh * mix(0.22, 1.0, uLight) * mix(0.55, 1.0, uDay);
        c += t.rgb * gSun * max(dot(N, L), 0.0) * 0.18;
        if (mat == 16) {
            float gl = pow(0.5 + 0.5 * sin((vPos.x + vPos.y * 1.3 + vPos.z) * 9.0 - uTime * 2.6), 6.0) + 0.35 * pow(0.5 + 0.5 * sin((vPos.x - vPos.y + vPos.z * 0.7) * 14.0 + uTime * 1.9), 8.0);
            c += vec3(0.50, 0.28, 0.85) * gl * 0.55;
        }
        if (vAux.x > 1.5) {
            float ch = clamp(vAux.x - 2.0, 0.0, 1.0);
            float nz = vnoise(uv * 64.0) * 0.6 + vnoise(uv * 160.0 + 3.0) * 0.4;
            float burnt = smoothstep(nz - 0.25, nz + 0.05, ch * 1.3);
            float crack = smoothstep(0.08, 0.0, abs(nz - ch * 1.1 + 0.05)) * (1.0 - ch);
            c = mix(c, vec3(0.012, 0.010, 0.016), burnt);
            c += uGlow * crack * 1.4 * uGlowAmt;
            o = vec4(c * al, al);
        } else if (vAux.x > 0.5) {
            float lum = dot(c, vec3(0.3, 0.5, 0.2));
            c = mix(c, uGlow * (0.35 + lum * 1.4), 0.65);
            o = vec4(c * al, al * 0.6);
        } else
        o = vec4(c * al, al);
    } else if (mat == 1) {
        float rf = vAux.x;
        vec2 g = uv * vec2(18.0, 140.0);
        float fib = vnoise(g) * 0.5 + vnoise(g * 2.3 + 4.0) * 0.5;
        float clot = smoothstep(0.62, 0.8, fbm(uv * 30.0 + 3.0));
        vec3 muscle = mix(vec3(0.42, 0.04, 0.05), vec3(0.62, 0.10, 0.10), fib);
        muscle = mix(muscle, uBlood * 0.55, clot * 0.7);
        vec3 col = muscle;
        float rim = rf + (vnoise(uv * 90.0) - 0.5) * 0.04;
        col = mix(col, vec3(0.80, 0.62, 0.42), smoothstep(0.86, 0.89, rim) * (1.0 - smoothstep(0.92, 0.95, rim)) * 0.85);
        col = mix(col, vec3(0.62, 0.30, 0.27), smoothstep(0.94, 0.97, rim));
        int part = int(floor((vMat - 1.0) / 0.05 + 0.5));
        float bone = 0.0;
        if (part == 0) {
            float skull = smoothstep(0.74, 0.77, rim) * (1.0 - smoothstep(0.85, 0.88, rim));
            vec2 w = uv * 34.0 + vec2(vnoise(uv * 22.0), vnoise(uv * 22.0 + 5.0)) * 2.6;
            float gy = abs(sin(w.x + sin(w.y * 1.3) * 1.7));
            vec3 brain = mix(vec3(0.38, 0.12, 0.14), mix(vec3(0.66, 0.40, 0.41), vec3(0.76, 0.52, 0.50), vnoise(uv * 90.0)), smoothstep(0.12, 0.5, gy));
            brain = mix(brain, uBlood * 0.5, smoothstep(0.65, 0.9, fbm(uv * 16.0 + 7.0)) * 0.55);
            col = mix(col, brain, 1.0 - smoothstep(0.72, 0.76, rim));
            col = mix(col, vec3(0.88, 0.84, 0.74) * (0.88 + 0.12 * vnoise(uv * 260.0)), skull);
            bone = skull;
        } else if (part == 1) {
            float org = smoothstep(0.52, 0.7, fbm(uv * 11.0 + 2.7)) * (1.0 - smoothstep(0.6, 0.82, rim));
            col = mix(col, mix(vec3(0.30, 0.06, 0.08), vec3(0.55, 0.32, 0.30), vnoise(uv * 45.0)), org * 0.75);
        } else {
            vec2 bq = (uv - vec2(0.006, -0.004)) * vec2(1.0, 1.32);
            float ang = atan(bq.y, bq.x);
            float rb = length(bq) * (1.0 + 0.10 * sin(ang * 3.0 + 1.3) + 0.06 * sin(ang * 5.0)) + (vnoise(uv * 160.0) - 0.5) * 0.008;
            float boneR = 0.03;
            bone = 1.0 - smoothstep(boneR - 0.003, boneR + 0.003, rb);
            float marrow = (1.0 - smoothstep(boneR * 0.40, boneR * 0.66, rb + (vnoise(uv * 400.0) - 0.5) * 0.010));
            bone *= 1.0 - marrow;
            float ring = smoothstep(boneR * 0.95, boneR * 1.15, rb) * (1.0 - smoothstep(boneR * 1.2, boneR * 1.9, rb));
            col = mix(col, uBlood * 0.45, ring * 0.8);
            col = mix(col, vec3(0.86, 0.80, 0.68) * (0.85 + 0.15 * vnoise(uv * 300.0)), bone);
            col = mix(col, mix(vec3(0.62, 0.36, 0.30), vec3(0.75, 0.55, 0.45), vnoise(uv * 520.0)), marrow);
        }
        float wet = 1.0 - bone * 0.6;
        vec3 c = shade(col, mix(0.45, 0.6, bone), 0.0, wet, N, V, L);
        float al = abs(vAux.y);
        o = vec4(c * al, al);
    } else if (mat == 2) {
        float age = vAux.x;
        float head = uv.y * 0.5 + 0.5;
        vec2 q = vec2(uv.x / mix(0.35, 1.0, smoothstep(0.0, 0.8, head)), uv.y);
        float r = length(q);
        float a = (1.0 - smoothstep(0.6, 1.0, r)) * (1.0 - smoothstep(0.8, 1.0, age));
        a *= smoothstep(0.35, 1.4, length(vPos));
        if (a < 0.01) discard;
        vec3 c = mix(uBlood * 1.25 + vec3(0.05, 0.0, 0.0), uBlood * 0.8, smoothstep(0.1, 0.9, r)) * mix(0.35, 1.0, uLight) * mix(0.55, 1.0, uDay);
        c += (gSun + gSky * 0.5) * 0.7 * smoothstep(0.28, 0.0, length(q - vec2(-0.32, 0.36)));
        o = vec4(c * a, a * 0.9);
    } else if (mat == 3) {
        float seed = vAux.x, age = vAux.y;
        vec2 q = uv;
        float ang = atan(q.y, q.x);
        float r = length(q);
        float lump = 0.56 + 0.16 * (vnoise(vec2(ang * 1.6 + seed * 13.0, seed * 3.0)) - 0.5) + 0.10 * (vnoise(vec2(ang * 4.7, seed * 7.0)) - 0.5)
                   + 0.06 * (vnoise(q * 5.0 + seed * 9.0) - 0.5);
        float blob = 1.0 - smoothstep(lump - 0.04, lump + 0.02, r);
        float sat_ = 0.0;
        for (int i = 0; i < 6; i++) {
            float fi = float(i);
            float an = seed * 40.0 + fi * 1.2;
            if (hash12(vec2(fi, seed * 3.0)) < 0.4) continue;
            vec2 c = vec2(cos(an), sin(an)) * (0.66 + 0.28 * hash12(vec2(seed, fi)));
            sat_ = max(sat_, 1.0 - smoothstep(0.04, 0.07, length(q - c) / (0.5 + 0.6 * hash12(vec2(fi, seed)))));
        }
        float a = max(blob, sat_);
        if (a < 0.01) discard;
        float thick = smoothstep(lump, 0.0, r) * (1.0 - 0.5 * (1.0 - blob));
        float dry = smoothstep(5.0, 22.0, age + (1.0 - thick) * 6.0);
        vec3 fresh = mix(uBlood * 1.3 + vec3(0.04, 0.0, 0.0), uBlood * 0.62, thick);
        vec3 dried = mix(uBlood * vec3(0.62, 0.42, 0.36), uBlood * vec3(0.36, 0.22, 0.19), thick);
        vec3 col = mix(fresh, dried, dry);
        vec3 c = shade(col, mix(0.06, 0.8, dry), 0.0, (1.0 - dry) * mix(0.6, 1.0, thick), N, V, L);
        float fade = (1.0 - smoothstep(22.0, 30.0, age)) * (1.0 - uStainFade);
        a *= mix(0.62, 0.95, thick) * mix(1.0, 0.82, dry) * fade;
        o = vec4(c * a, a);
    } else if (mat == 4) {
        float bev = smoothstep(0.70, 0.74, uv.y);
        float scr = vnoise(vec2(uv.x * 400.0, uv.y * 6.0)) * 0.5 + vnoise(vec2(uv.x * 90.0 + uv.y * 30.0, uv.y * 2.0)) * 0.5;
        vec3 alb = mix(vec3(0.16, 0.16, 0.18), vec3(0.78, 0.80, 0.84), bev) * (0.85 + 0.25 * scr);
        if (uv.y < 0.0) alb = vec3(0.12, 0.12, 0.13);
        vec3 c = shade(alb, mix(0.38, 0.12, bev), 1.0, 0.0, N, V, L);
        float glow = vAux.x;
        float rune = step(0.72, vnoise(vec2(floor(uv.x * 26.0) * 3.1, floor(uv.y * 4.0) * 1.7))) * step(0.2, uv.y) * step(uv.y, 0.55)
                   * step(0.25, fract(uv.x * 26.0)) * step(fract(uv.x * 26.0), 0.85);
        c += uGlow * (bev * bev * 0.8 + rune * 0.6) * glow * (0.8 + 0.2 * sin(uTime * 7.0 + uv.x * 20.0));
        float al = vAux.y;
        o = vec4(c * al, al);
    } else if (mat == 15) {
        float sA = uv.x, v = abs(uv.y);
        float fuller = (1.0 - smoothstep(0.10, 0.22, v)) * (1.0 - smoothstep(0.55, 0.72, sA));
        float bev = smoothstep(0.72, 0.9, v);
        float scr = vnoise(vec2(sA * 520.0, v * 5.0)) * 0.6 + vnoise(vec2(sA * 70.0, v * 30.0)) * 0.4;
        vec3 alb = mix(vec3(0.62, 0.64, 0.68), vec3(0.86, 0.88, 0.91), bev) * (0.88 + 0.18 * scr);
        alb = mix(alb, vec3(0.30, 0.31, 0.34), fuller * 0.7);
        float rough = mix(mix(0.16, 0.10, bev), 0.3, fuller);
        float bk = vAux.x;
        float streak = vnoise(vec2(v * 9.0 + floor(uv.y * 3.0) * 1.7, sA * 2.2)) * 0.55 + vnoise(vec2(uv.y * 23.0, sA * 7.0)) * 0.45;
        float reach = 1.0 - bk * (0.55 + 0.75 * streak);
        float coat = smoothstep(reach - 0.04, reach + 0.04, sA) * step(0.001, bk);
        coat = max(coat, step(0.001, bk) * smoothstep(0.25, 0.0, vnoise(vec2(sA * 40.0, uv.y * 12.0)) - bk * 0.25) * 0.8 * bk);
        vec3 c = shade(alb, rough, 1.0, 0.0, N, V, L);
        vec3 bl = shade(uBlood * 0.55, 0.12, 0.0, 1.0, N, V, L);
        c = mix(c, bl, clamp(coat, 0.0, 1.0));
        float al = vAux.y;
        o = vec4(c * al, al);
    } else if (mat == 6) {
        float across = abs(uv.y);
        float fl = fbm(vec2(uv.x * 9.0 - uTime * 1.2, uv.y * 1.5 + uTime * 0.6));
        float core = exp(-across * across * 3.0) * (1.0 - smoothstep(0.6, 1.0, across));
        float ends = smoothstep(0.0, 0.14, uv.x) * (1.0 - smoothstep(0.86, 1.0, uv.x));
        float k = core * ends * (0.6 + 0.5 * fl) * vAux.x * vAux.y * uGlowAmt;
        vec3 c = uGlow * k * 0.32;
        o = vec4(c, 0.0);
    } else if (mat == 5) {
        float grain = vnoise(vec2(uv.x * 60.0, uv.y * 4.0)) * 0.6 + vnoise(vec2(uv.x * 220.0, uv.y * 9.0)) * 0.4;
        vec3 alb = mix(vec3(0.12, 0.07, 0.04), vec3(0.24, 0.15, 0.09), grain);
        vec3 c = shade(alb, 0.7, 0.0, 0.0, N, V, L);
        o = vec4(c * vAux.y, vAux.y);
    } else if (mat == 7) {
        vec3 alb = mix(vec3(0.75, 0.30, 0.30), vec3(0.55, 0.10, 0.12), vnoise(uv * vec2(40.0, 3.0)));
        vec3 c = shade(alb, 0.35, 0.0, 0.8, N, V, L);
        o = vec4(c, 1.0);
    } else if (mat == 9) {
        o = vec4(0.0, 0.0, 0.0, vAux.y);
        fragColor = o;
        return;
    } else if (mat == 10) {
        float sA = uv.x, v = clamp(uv.y, 0.0, 1.0);
        float bevel = smoothstep(0.78, 0.86, v);
        float ham = vnoise(uv * vec2(60.0, 14.0)) * 0.6 + vnoise(uv * vec2(160.0, 40.0)) * 0.4;
        float grind = vnoise(vec2(sA * 900.0, v * 6.0));
        vec3 alb = vec3(0.05, 0.048, 0.058) * (0.8 + 0.4 * ham);
        alb = mix(alb, vec3(0.18, 0.18, 0.20) * (0.85 + 0.3 * grind), bevel);
        float rough = mix(0.38 + 0.12 * ham, 0.25, bevel);
        vec3 c = shade(alb, rough, 0.7, 0.0, N, V, L);
        float glowK = abs(vAux.x) * uGlowAmt;
        float edgeG = smoothstep(0.72, 1.0, v) * (0.78 + 0.22 * sin(uTime * 2.6 + sA * 17.0));
        float rimG = pow(1.0 - max(dot(N, V), 0.0), 3.0);
        c += uGlow * (edgeG * 0.45 + rimG * 0.18) * glowK;
        o = vec4(c * vAux.y, vAux.y);
    } else if (mat == 11) {
        float grain = vnoise(vec2(uv.x * 340.0, uv.y * 7.0)) * 0.6 + vnoise(vec2(uv.x * 90.0, uv.y * 3.0 + 4.0)) * 0.4;
        vec3 alb = mix(vec3(0.030, 0.022, 0.018), vec3(0.075, 0.052, 0.040), grain);
        vec3 c = shade(alb, mix(0.42, 0.3, grain), 0.0, 0.0, N, V, L);
        c += uGlow * pow(1.0 - max(dot(N, V), 0.0), 4.0) * 0.08 * uGlowAmt;
        o = vec4(c * vAux.y, vAux.y);
    } else if (mat == 14) {
        float pit = vnoise(uv * vec2(120.0, 60.0));
        vec3 alb = vec3(0.10, 0.10, 0.11) * (0.75 + 0.4 * pit);
        vec3 c = shade(alb, 0.42 + 0.15 * pit, 1.0, 0.0, N, V, L);
        o = vec4(c * vAux.y, vAux.y);
    } else if (mat == 12) {
        float seed = vN.x * 0.5 + 0.5, age = vAux.x;
        float r = length(uv);
        float nz = vnoise(uv * 1.7 + seed * 31.0 + age * 1.2) * 0.6 + vnoise(uv * 4.1 - seed * 17.0 - age * 1.9) * 0.4;
        float d = 1.0 - smoothstep(0.0, 1.0, r * (0.85 + (nz - 0.5) * 0.5));
        d = d * d * (0.55 + 0.45 * nz);
        d *= 1.0 - smoothstep(0.72, 0.98, max(abs(uv.x), abs(uv.y)));
        float a = d * vAux.y;
        if (a < 0.003) discard;
        float rimK = smoothstep(0.2, 0.65, r) * (1.0 - smoothstep(0.65, 1.0, r));
        vec3 c = vec3(0.010, 0.008, 0.014) * a + uGlow * rimK * a * 0.45 * uGlowAmt * (1.0 - age);
        o = vec4(c, a * 0.85);
        fragColor = o * uOpacity;
        return;
    } else if (mat == 13) {
        float r = length(uv);
        float k = exp(-r * r * 6.0) * (1.0 - smoothstep(0.7, 1.0, vAux.x)) * vAux.y;
        if (k < 0.003) discard;
        o = vec4(mix(uGlow, vec3(1.0), 0.35 * exp(-r * r * 30.0)) * k * 1.6 * uGlowAmt, 0.0);
        fragColor = o * uOpacity;
        return;
    } else {
        float wrap = smoothstep(0.35, 0.5, abs(fract(uv.x * 9.0 + uv.y * 1.0) - 0.5));
        vec3 alb = mix(vec3(0.035, 0.025, 0.022), vec3(0.085, 0.060, 0.048), wrap) * (0.85 + 0.25 * vnoise(uv * 80.0));
        vec3 c = shade(alb, 0.6, 0.0, 0.0, N, V, L);
        o = vec4(c * vAux.y, vAux.y);
    }
    o *= uOpacity;
    if (o.a < 0.004 && dot(o.rgb, vec3(1.0)) < 0.004) discard;
    fragColor = o;
}
