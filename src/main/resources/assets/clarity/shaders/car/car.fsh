#version 330 core
in vec3 vWorld;
in vec3 vN;
in vec3 vLocal;
in vec3 vLocalN;
in vec3 vWheel;
flat in float vMat;
in vec2 vAB;
in float vAO;
out vec4 fragColor;

uniform vec3  uPaint;
uniform vec3  uAccent;
uniform vec3  uSun;
uniform float uDay;
uniform float uLight;
uniform float uLamps;
uniform float uBrake;
uniform float uPass;
uniform vec4  uFoot;
uniform vec4  uWheel[4];
uniform float uOpacity;
uniform float uInside;
uniform sampler2D uScreen;
uniform float uScreenOn;
uniform float uScreenFlip;

const int M_PAINT = 0, M_BLACK = 1, M_TIRE = 2, M_RIM = 3, M_LEATHER = 4, M_CALIPER = 5, M_DISC = 6, M_CARBON = 7,
          M_UNDER = 8, M_CHROME = 9, M_LAMP = 10, M_LED = 11, M_TAIL = 12, M_GRILLE = 13, M_SCREEN = 14, M_SHADOW = 15,
          M_ALCANTARA = 16, M_STITCH = 17, M_AMBER = 18, M_RIM_DARK = 19, M_GLASS = 20, M_TAIL_LED = 21, M_PLATE = 22,
          M_TRIM_INT = 23, M_SATIN = 24, M_BEAM = 25;

vec3 lin(vec3 c) { return pow(max(c, 0.0), vec3(2.2)); }
float sat(float x) { return clamp(x, 0.0, 1.0); }
float hash12(vec2 p) { vec3 p3 = fract(vec3(p.xyx) * 0.1031); p3 += dot(p3, p3.yzx + 33.33); return fract((p3.x + p3.y) * p3.z); }
float vnoise(vec2 p) {
    vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash12(i), hash12(i + vec2(1, 0)), f.x), mix(hash12(i + vec2(0, 1)), hash12(i + vec2(1, 1)), f.x), f.y);
}

vec3 skyTop()  { return mix(vec3(0.008, 0.011, 0.024), vec3(0.24, 0.42, 0.82), uDay); }
vec3 skyHor()  { return mix(vec3(0.018, 0.022, 0.040), vec3(0.78, 0.85, 0.94), uDay); }
vec3 groundC() { return mix(vec3(0.004, 0.005, 0.004), vec3(0.11, 0.13, 0.08), uDay); }
vec3 sunC()    { return mix(vec3(0.09, 0.11, 0.18), vec3(1.30, 1.20, 1.05), uDay); }

vec3 env(vec3 d, float rough) {
    float y = d.y;
    vec3 c;
    if (y > 0.0) c = mix(skyHor(), skyTop(), pow(sat(y), 0.5));
    else c = mix(skyHor() * 0.5, groundC(), sat(-y * 6.0));
    float band = smoothstep(-0.02 - rough, 0.0, y) * smoothstep(0.06 + rough, 0.0, y);
    float hills = 0.55 + 0.45 * vnoise(vec2(atan(d.z, d.x) * 9.0, 0.0));
    c = mix(c, groundC() * 0.7 + skyHor() * 0.1, band * hills * 0.85);
    float s = max(dot(d, uSun), 0.0);
    float sharp = mix(1600.0, 60.0, sat(rough * 4.0));
    c += sunC() * (pow(s, sharp) * mix(40.0, 2.0, sat(rough * 4.0)) + pow(s, 30.0) * 0.3) * (0.3 + 0.7 * uDay);
    return c;
}

vec3 aces(vec3 x) { return clamp(x * (2.51 * x + 0.03) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0); }

vec2 planeUV(vec3 p, vec3 n) {
    vec3 a = abs(n);
    if (a.x > a.y && a.x > a.z) return p.zy;
    if (a.y > a.z) return p.xz;
    return p.xy;
}

float hexMesh(vec2 p, float scale) {
    p *= scale;
    vec2 r = vec2(1.0, 1.732);
    vec2 h = r * 0.5;
    vec2 a = mod(p, r) - h, b = mod(p - h, r) - h;
    vec2 g = dot(a, a) < dot(b, b) ? a : b;
    vec2 q = abs(g);
    float d = max(dot(q, normalize(vec2(1.0, 1.732))), q.x);
    return d;
}

void main() {
    int mat = int(vMat + 0.5);
    vec3 N = normalize(vN);
    vec3 V = normalize(-vWorld);
    bool backFace = dot(N, V) < 0.0;
    if (backFace) N = -N;
    vec3 Ln = normalize(uSun);
    vec3 p = vLocal, nl = normalize(vLocalN);
    float ao = clamp(vAO, 0.0, 1.0);

    if (mat == M_SHADOW) {
        if (uPass < 0.5) discard;
        vec2 q = vAB;
        float hw = uFoot.x, zc = (uFoot.y + uFoot.z) * 0.5, hz = (uFoot.z - uFoot.y) * 0.5;
        vec2 d = abs(vec2(q.x, q.y - zc)) - vec2(hw - 0.35, hz - 0.35);
        float sd = length(max(d, 0.0)) + min(max(d.x, d.y), 0.0) - 0.25;
        float a = (1.0 - smoothstep(-0.35, 0.40, sd)) * 0.55 + (1.0 - smoothstep(-0.6, 0.05, sd)) * 0.3;
        for (int i = 0; i < 4; i++) {
            vec2 w = vec2(uWheel[i].x, uWheel[i].z);
            vec2 e = (q - w) / vec2(0.20, 0.34);
            a += 0.5 * (1.0 - smoothstep(0.3, 1.2, length(e)));
        }
        a = clamp(a, 0.0, 0.9) * mix(0.55, 1.0, uDay) * uOpacity;
        fragColor = vec4(0.0, 0.0, 0.0, a);
        return;
    }

    if (mat == M_BEAM) {
        if (uPass < 0.5) discard;
        float d = abs(vAB.y), across = abs(vAB.x);
        bool front = vAB.y >= 0.0;
        float on = front ? uLamps : max(uLamps * 0.35, uBrake);
        float spread = front ? 0.55 + d * 0.38 : 0.6 + d * 0.5;
        float lobe = 0.0;
        for (int k = -1; k <= 1; k += 2) lobe += exp(-pow((vAB.x * (front ? 1.0 : -1.0) - float(k) * 0.62) / spread, 2.0));
        float fall = front ? smoothstep(0.0, 0.8, d) * exp(-d * 0.45) : exp(-d * 1.8);
        float w = front ? 1.0 + 2.2 * d / 7.2 : 1.0 + 0.6 * d / 1.8;
        float edge = smoothstep(w, w * 0.55, across) * (front ? smoothstep(7.2, 4.0, d) : 1.0);
        vec3 c = front ? vec3(1.0, 0.95, 0.85) * 0.40 : vec3(0.9, 0.05, 0.02) * 0.30;
        fall *= edge;
        float night = 1.0 - smoothstep(0.2, 0.7, uDay);
        fragColor = vec4(c * lobe * fall * on * night * uOpacity, 0.0);
        return;
    }

    int m = mat;
    bool glass = mat == M_GLASS;
    float frit = 0.0, gEdge = 1.0;
    if (mat == M_PAINT) {
        float g = vAB.x;
        float fw = max(fwidth(g), 1e-4);
        if (g > 0.0) {
            glass = true;
            float fwg = max(fwidth(g), 1e-4);
            frit = 1.0 - smoothstep(0.022 - fwg, 0.022 + fwg, g);
            vec2 cell = fract(p.xz * 160.0 + p.y * 37.0) - 0.5;
            float rad = 0.5 * (1.0 - smoothstep(0.022, 0.040, g));
            float dotSz = fwidth(p.x * 160.0) + fwidth(p.z * 160.0);
            if (dotSz < 0.35) frit = max(frit, 1.0 - smoothstep(rad - 0.08, rad + 0.08, length(cell)));
            else frit = max(frit, (1.0 - smoothstep(0.022, 0.040, g)) * 0.5);
        }
        gEdge = smoothstep(0.0, fw * 1.5, abs(g));
    }
    if (uPass > 0.5 && !glass) discard;
    if (uPass < 0.5 && glass && frit < 0.5) discard;
    if (uPass > 0.5 && glass && frit >= 0.5) discard;

    float lit = 0.18 + 0.82 * uLight;
    float ndl = max(dot(N, Ln), 0.0);
    vec3 R = reflect(-V, N);
    vec3 H = normalize(Ln + V);
    float nh = max(dot(N, H), 0.0);
    float nv = max(dot(N, V), 0.0);
    float fres = pow(1.0 - nv, 5.0);
    vec3 amb = mix(groundC() * 1.4 + skyHor() * 0.15, skyTop() * 0.75 + skyHor() * 0.45, N.y * 0.5 + 0.5) * lit * (0.25 + 0.75 * ao);
    float sunVis = mix(0.35, 1.0, ao) * (0.2 + 0.8 * uDay);
    vec3 dif = sunC() * ndl * lit * sunVis;
    if (uInside > 0.5 && mat >= M_LEATHER) { }

    vec3 col;
    float alpha = 1.0;
    float specOcc = mix(0.2, 1.0, ao);

    if (glass && frit < 0.5) {
        float f = 0.04 + 0.96 * fres;
        vec3 tint = vec3(0.010, 0.013, 0.016);
        col = tint * lit + env(R, 0.0) * f * lit * specOcc + sunC() * pow(nh, 900.0) * 6.0 * uDay;
        alpha = mix(0.55, 0.96, f);
        if (backFace) alpha *= 0.35;
    } else if (glass) {
        col = vec3(0.012) * (amb + dif) + env(R, 0.02) * (0.04 + 0.6 * fres) * lit * specOcc;
    } else if (m == M_PAINT || m == M_CALIPER) {
        vec3 base = lin(m == M_CALIPER ? uAccent : uPaint);
        float fl = hash12(floor(p.xz * 400.0 + p.y * 151.0));
        float flake = smoothstep(0.82, 1.0, fl) * pow(nh, 20.0);
        vec3 d = base * (amb + dif);
        float f = 0.04 + 0.96 * fres;
        vec3 coat = env(R, 0.0) * f * lit * specOcc;
        float spec = pow(nh, 400.0) * 8.0 + pow(nh, 40.0) * 0.15;
        col = d * (1.0 - f * 0.9) + coat + sunC() * (spec + flake * 1.2 * base) * ndl * lit * sunVis;
        if (m == M_PAINT) {
            float pl = abs(vAB.y), pw = max(fwidth(vAB.y), 1e-4);
            float lw = max(0.0011, pw * 0.6);
            float gap = (1.0 - smoothstep(lw, lw + pw, pl)) * min(1.0, 0.0022 / (lw + pw * 0.5) + 0.3);
            float shade = 1.0 - smoothstep(lw, 0.006 + pw, pl);
            col *= 1.0 - 0.35 * shade;
            col = mix(col, vec3(0.004), gap);
            col = mix(vec3(0.01), col, gEdge);
        }
        if (backFace) col = vec3(0.012) * (amb + dif * 0.2);
    } else if (m == M_RIM || m == M_RIM_DARK || m == M_CHROME) {
        vec3 base = m == M_RIM ? vec3(0.70, 0.71, 0.73) : m == M_CHROME ? vec3(0.92) : vec3(0.10, 0.10, 0.11);
        float rough = m == M_CHROME ? 0.0 : m == M_RIM ? 0.06 : 0.04;
        vec3 e = env(R, rough);
        float f = mix(0.6, 1.0, fres);
        col = base * (amb * 0.25 + dif * 0.35) + e * base * f * lit * specOcc + sunC() * pow(nh, m == M_CHROME ? 600.0 : 90.0) * 2.0 * lit * sunVis;
        if (m == M_RIM_DARK) col += e * 0.05 * fres * lit;
    } else if (m == M_TIRE) {
        float sw = smoothstep(0.55, 0.9, abs(nl.x));
        vec3 base = vec3(0.020 + 0.010 * sw);
        float grain = vnoise(p.xy * 300.0 + p.z * 300.0) * 0.006;
        col = (base + grain) * (amb + dif) + env(R, 0.3) * (0.015 + 0.12 * fres) * lit * specOcc + sunC() * pow(nh, 25.0) * 0.04 * lit * sunVis;
    } else if (m == M_DISC) {
        vec2 w = vWheel.yz;
        float r = length(w), a = atan(w.y, w.x);
        float holes = 0.0;
        for (int k = 0; k < 3; k++) {
            float rr = 0.17 + 0.03 * float(k);
            float aa = a * 24.0 / 6.2832 + float(k) * 0.33;
            vec2 c = vec2((fract(aa) - 0.5) * 6.2832 * rr / 24.0, r - rr);
            holes = max(holes, 1.0 - smoothstep(0.0045, 0.0065, length(c)));
        }
        float ring = smoothstep(0.13, 0.14, r);
        vec3 base = mix(vec3(0.06), vec3(0.17, 0.165, 0.16), ring) * (0.9 + 0.1 * sin(r * 900.0));
        col = base * (amb + dif) + env(R, 0.3) * 0.06 * lit * ring;
        col *= 1.0 - holes * 0.9;
    } else if (m == M_CARBON) {
        vec2 uv = planeUV(p, nl) * 260.0;
        vec2 cell = floor(uv), f = fract(uv);
        float dir = mod(cell.x + floor(cell.y * 0.5) * 2.0, 4.0) < 2.0 ? 0.0 : 1.0;
        float weave = dir > 0.5 ? f.x : f.y;
        vec3 base = vec3(0.012 + 0.012 * sin(weave * 3.1416));
        float an = dir > 0.5 ? abs(N.x) : abs(N.z);
        col = base * (amb + dif) + env(R, 0.02) * (0.035 + 0.45 * fres) * lit * specOcc + sunC() * pow(nh, 200.0) * (0.6 + an) * lit * sunVis;
    } else if (m == M_GRILLE) {
        vec2 uv = planeUV(p, nl);
        float d = hexMesh(uv, 55.0);
        float wire = smoothstep(0.42, 0.47, d);
        vec3 base = mix(vec3(0.004), vec3(0.03), wire);
        col = base * (amb + dif) + env(R, 0.2) * 0.12 * fres * wire * lit;
    } else if (m == M_LAMP) {
        float f = 0.06 + 0.94 * fres;
        col = vec3(0.02) * (amb + dif) + env(R, 0.03) * (0.15 + 0.6 * f) * lit + env(reflect(-V, normalize(N + vec3(0.3 * sin(p.x * 60.0), 0.0, 0.0))), 0.0) * 0.08 * lit;
        col += vec3(1.0, 0.97, 0.92) * uLamps * 0.35;
    } else if (m == M_LED) {
        vec3 e = vec3(1.0, 0.98, 0.95);
        col = e * (1.6 + 4.5 * uLamps) + env(R, 0.0) * 0.05;
    } else if (m == M_TAIL_LED) {
        vec3 e = vec3(1.0, 0.04, 0.02);
        col = e * (0.9 + 2.6 * max(uLamps, uBrake) + 2.0 * uBrake);
    } else if (m == M_TAIL) {
        vec3 base = vec3(0.35, 0.012, 0.01);
        col = base * (0.05 + uLamps * 0.6) + env(R, 0.0) * (0.05 + 0.6 * fres) * lit;
    } else if (m == M_AMBER) {
        col = vec3(1.0, 0.45, 0.04) * 0.35 + env(R, 0.0) * 0.2 * fres * lit;
    } else if (m == M_SCREEN) {
        vec3 s = texture(uScreen, vec2(vAB.x, uScreenFlip > 0.5 ? 1.0 - vAB.y : vAB.y)).rgb;
        col = s * (0.15 + 1.2 * uScreenOn) + env(R, 0.0) * (0.02 + 0.3 * fres) * lit;
    } else if (m == M_LEATHER || m == M_ALCANTARA || m == M_TRIM_INT) {
        vec3 base = m == M_LEATHER ? vec3(0.030, 0.028, 0.027) : m == M_ALCANTARA ? vec3(0.022) : vec3(0.015);
        float grain = vnoise(planeUV(p, nl) * 700.0);
        base *= 0.85 + 0.3 * grain;
        float sh = m == M_LEATHER ? 0.10 : m == M_TRIM_INT ? 0.05 : 0.0;
        col = base * (amb + dif) * 1.2 + env(R, 0.25) * sh * (0.1 + fres) * lit * specOcc + sunC() * pow(nh, 30.0) * sh * 0.3 * lit * sunVis;
    } else if (m == M_STITCH) {
        col = lin(uAccent) * (amb + dif);
    } else if (m == M_UNDER) {
        col = vec3(0.010) * (amb + dif * 0.3);
    } else if (m == M_SATIN) {
        col = vec3(0.022) * (amb + dif) + env(R, 0.15) * (0.03 + 0.25 * fres) * lit * specOcc;
    } else if (m == M_PLATE) {
        col = vec3(0.75) * (amb + dif);
    } else {
        col = vec3(0.010) * (amb + dif) + env(R, 0.0) * (0.04 + 0.85 * fres) * lit * specOcc + sunC() * pow(nh, 300.0) * 3.0 * lit * sunVis;
    }
    col = aces(col * 0.95);
    col = pow(max(col, 0.0), vec3(1.0 / 2.2));
    col += (hash12(gl_FragCoord.xy) - 0.5) / 255.0;
    fragColor = vec4(col * alpha * uOpacity, alpha * uOpacity);
}
