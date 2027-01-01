#version 330 core
in vec3 vPos;
in vec2 vUV;
in vec4 vCol;
in vec2 vAux;
out vec4 fragColor;

uniform sampler2D uTex;
uniform int uMode;
uniform float uSeam, uGlow, uR, uCrack, uHurt, uLight, uDay, uTime;
uniform vec3 uSun;

float h3(vec3 p) { p = fract(p * vec3(0.1031, 0.1030, 0.0973)); p += dot(p, p.yxz + 33.33); return fract((p.x + p.y) * p.z); }
float vn3(vec3 p) {
    vec3 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(h3(i), h3(i + vec3(1, 0, 0)), f.x), mix(h3(i + vec3(0, 1, 0)), h3(i + vec3(1, 1, 0)), f.x), f.y),
               mix(mix(h3(i + vec3(0, 0, 1)), h3(i + vec3(1, 0, 1)), f.x), mix(h3(i + vec3(0, 1, 1)), h3(i + vec3(1, 1, 1)), f.x), f.y), f.z);
}
vec2 vor(vec3 p) {
    vec3 i = floor(p), f = fract(p); float a = 8.0, b = 8.0;
    for (int z = -1; z <= 1; z++) for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) {
        vec3 g = vec3(x, y, z); vec3 o = vec3(h3(i + g), h3(i + g + 17.1), h3(i + g + 41.7));
        float d = length(g + o - f); if (d < a) { b = a; a = d; } else if (d < b) b = d;
    }
    return vec2(a, b);
}
float lumOf(vec3 c) { return dot(c, vec3(0.299, 0.587, 0.114)); }

vec3 env(vec3 r) {
    vec3 sky = mix(vec3(0.62, 0.72, 0.88), vec3(0.28, 0.46, 0.86), smoothstep(0.0, 0.55, r.y));
    vec3 gnd = mix(vec3(0.34, 0.33, 0.29), vec3(0.13, 0.13, 0.11), smoothstep(0.0, -0.4, r.y));
    vec3 c = r.y > 0.0 ? sky : gnd;
    float band = 1.0 - smoothstep(0.0, 0.09, abs(r.y));
    c = mix(c, vec3(0.38, 0.44, 0.34), band * 0.6);
    return c * mix(0.32, 1.0, uDay) * (0.3 + 0.7 * uLight);
}

float shadeOf(vec3 N) { return 0.62 + 0.38 * max(N.y, 0.0) - 0.12 * max(-N.y, 0.0) + 0.1 * abs(N.x); }

float crackAt(vec3 rp, float sk) {
    float rr = length(rp.xy) + 0.0001;
    float ang = atan(rp.y, rp.x) / 6.2831853 + 0.5;
    float wob = (vn3(vec3(rr * 7.0, ang * 3.0, 1.7)) - 0.5) * 0.09 + (vn3(vec3(rr * 23.0, ang * 9.0, 4.1)) - 0.5) * 0.03;
    float a1 = ang * 11.0 + wob * 11.0; float i1 = floor(a1);
    float l1 = min(fract(a1), 1.0 - fract(a1)) * 6.2831853 * rr / 11.0;
    float w1 = mix(0.012, 0.004, smoothstep(0.0, 0.9, rr)) * step(0.15, h3(vec3(i1, 3.0, 7.0)));
    float a2 = ang * 23.0 + wob * 20.0 + 0.37; float i2 = floor(a2);
    float l2 = min(fract(a2), 1.0 - fract(a2)) * 6.2831853 * rr / 23.0;
    float w2 = 0.004 * step(0.55, h3(vec3(i2, 9.0, 1.0))) * smoothstep(0.18, 0.3, rr);
    vec2 v = vor(rp * 26.0);
    float web = (1.0 - smoothstep(0.02, 0.06, v.y - v.x)) * (1.0 - smoothstep(0.06, 0.13, length(rp)));
    float lines = max(1.0 - smoothstep(w1 * 0.5, w1, l1), 1.0 - smoothstep(w2 * 0.5, w2, l2));
    float grow = 1.0 - smoothstep(uCrack - 0.05, uCrack, length(rp) + wob);
    return max(lines, web) * grow * sk;
}

void main() {
    vec2 uv = vUV;
    vec3 V = normalize(-vPos);
    if (uv.x < -1.5 && uv.x > -4.5) {
        int m = int(-uv.x + 0.5);
        vec3 N = normalize(vCol.rgb * 2.0 - 1.0);
        if (dot(N, V) < 0.0) N = -N;
        float lit = shadeOf(N) * (0.25 + 0.75 * uLight) * mix(0.5, 1.0, uDay);
        vec2 lq = vAux;
        if (m != 4 && h3(floor(vPos * 48.0) + 0.37) < vCol.a) discard;
        vec3 c;
        if (m == 2) {
            float g = sin(lq.x * 90.0 + lq.y * 6.0 + vn3(vec3(lq * 30.0, 1.3)) * 4.0) * 0.5 + 0.5;
            c = vec3(0.52, 0.34, 0.2) * (0.72 + 0.22 * g + 0.08 * h3(vec3(floor(lq * 64.0), 2.0)));
            c *= lit;
        } else if (m == 3) {
            c = vec3(0.92, 0.88, 0.78) * lit;
        } else {
            vec2 cell = floor(lq * 16.0 + 0.001);
            vec2 fq = fract(lq * 16.0);
            float v = 0.18 + 0.05 * h3(vec3(cell, 4.0)) - ((fq.x < 0.06 || fq.y < 0.06) ? 0.04 : 0.0);
            c = vec3(v, v * 0.98, v * 1.06) * lit;
            c += env(reflect(-V, N)) * 0.05;
        }
        fragColor = vec4(c, 1.0);
        return;
    }
    if (uv.x < -4.5) {
        int m = int(-uv.x + 0.5);
        vec2 q = vAux;
        float r = length(q);
        float a = vCol.a;
        if (m == 5) {
            float k = (1.0 - smoothstep(0.35, 1.0, r)) * a;
            vec3 c = vCol.rgb * mix(0.4, 1.0, uDay) * (0.35 + 0.65 * uLight);
            fragColor = vec4(c * k, k);
        } else if (m == 6) {
            float core = exp(-r * r * 9.0);
            float star = max(0.0, 1.0 - abs(q.x) * 7.0) * max(0.0, 1.0 - abs(q.y) * 1.1) + max(0.0, 1.0 - abs(q.y) * 7.0) * max(0.0, 1.0 - abs(q.x) * 1.1);
            float k = (core + star * 0.55) * a;
            fragColor = vec4(mix(vCol.rgb, vec3(1.0, 0.95, 0.8), core * 0.3) * k, 0.0);
        } else if (m == 7) {
            float k = (1.0 - smoothstep(0.1, 1.0, r)) * a;
            fragColor = vec4(0.0, 0.0, 0.0, k * 0.7);
        } else if (m == 8) {
            vec3 N = normalize(vCol.rgb * 2.0 - 1.0);
            vec3 R = reflect(-V, N);
            vec3 c = env(R) * vec3(1.0, 0.66, 0.2) * 1.3 + vec3(1.0, 0.8, 0.4) * pow(max(dot(R, normalize(uSun)), 0.0), 40.0) * 0.8;
            fragColor = vec4(c, 1.0);
        } else {
            float k = exp(-r * r * 2.2) * a;
            fragColor = vec4(vCol.rgb * k, 0.0);
        }
        return;
    }

    bool inner = uv.x < -0.5;
    bool glint = uv.x > 1.5;
    if (glint) uv.x -= 2.0;
    vec4 t = inner ? vec4(0.42, 0.42, 0.42, 1.0) : texture(uTex, uv);
    if (t.a < 0.5) discard;
    vec3 N = normalize(vCol.rgb * 2.0 - 1.0);
    if (dot(N, V) < 0.0) N = -N;
    vec3 rest = vec3(vCol.a, vAux);
    float lum = lumOf(t.rgb);
    float lit = shadeOf(N) * (0.25 + 0.75 * uLight) * mix(0.55, 1.0, uDay);
    vec3 c = t.rgb * lit + t.rgb * max(dot(N, normalize(uSun)), 0.0) * 0.12 * uDay;
    if (glint) c += vec3(0.50, 0.28, 0.85) * (pow(0.5 + 0.5 * sin((rest.x + rest.y * 1.3 + rest.z) * 9.0 - uTime * 2.6), 6.0)) * 0.55;
    float hurt = uHurt;

    if (uMode == 0) {
        float gk = smoothstep(uSeam + 0.008, uSeam - 0.008, rest.y);
        vec3 F0 = vec3(1.0, 0.62, 0.15) * (0.3 + 0.95 * lum);
        float rough = 0.16 + 0.3 * smoothstep(0.5, 0.08, lum);
        vec3 R = reflect(-V, N);
        vec3 e = env(normalize(mix(R, N, rough * 0.8)));
        float fr = pow(1.0 - max(dot(N, V), 0.0), 5.0);
        vec3 spec = F0 + (1.0 - F0) * fr * 0.6;
        float sun = pow(max(dot(R, normalize(uSun)), 0.0), mix(160.0, 18.0, rough)) * (2.5 - rough * 3.0) * uDay;
        vec3 gold = e * spec * 1.45 + spec * sun;
        float seam = (1.0 - smoothstep(0.0, 0.05, uSeam - rest.y)) * gk * uGlow;
        c = mix(c, gold, gk) + vec3(1.0, 0.82, 0.48) * seam * 1.5;
        hurt *= 1.0 - gk;
    } else if (uMode == 1) {
        vec3 rp = rest;
        float d = length(rp);
        float sk = 1.0 - smoothstep(uR - 0.012, uR, d);
        float n = h3(floor((rest + 37.0) * 16.0 + 0.001) + 5.3);
        vec3 stone = vec3(0.5, 0.5, 0.485) * (0.84 + 0.22 * n) * (0.26 + 1.15 * lum);
        if (inner) stone = vec3(0.36, 0.36, 0.35) * (0.8 + 0.3 * n);
        stone *= lit;
        float rim = (1.0 - smoothstep(0.0, 0.06, abs(d - uR))) * step(d, uR + 0.06);
        c = mix(c, stone, sk);
        c *= 1.0 - 0.35 * rim * (1.0 - sk);
        float cr = inner ? 0.0 : crackAt(rp, sk);
        c = mix(c, vec3(0.08) * lit, cr * 0.95);
        hurt *= 1.0 - sk;
    }
    c = mix(c, c * vec3(1.0, 0.35, 0.35) + vec3(0.22, 0.0, 0.0), hurt);
    fragColor = vec4(c, 1.0);
}
