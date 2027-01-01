#version 330 core
in vec3 vPos;
in vec3 vN;
in vec2 vUV;
out vec4 fragColor;

uniform sampler2D uTex;
uniform vec3  uSun;
uniform float uDay, uLight;
uniform float uStudio;
uniform float uShine;
uniform float uMetal;
uniform float uFull;
uniform float uOpacity;
uniform vec3  uTint;
uniform float uTintAmt;
uniform vec3  uRight, uUp, uFwd;
uniform sampler2D uEnv;
uniform float uEnvOn;

const float PI = 3.14159265;
float sat(float x) { return clamp(x, 0.0, 1.0); }

vec3 fromView(vec3 v) { return uRight * v.x + uUp * v.y + uFwd * v.z; }
vec3 toView(vec3 w) { return vec3(dot(w, uRight), dot(w, uUp), dot(w, uFwd)); }

vec3 gSky, gGnd;

vec2 octUV(vec3 r) {
    vec3 d = r / (abs(r.x) + abs(r.y) + abs(r.z));
    vec2 p = d.xz;
    if (d.y < 0.0) p = (1.0 - abs(p.yx)) * vec2(p.x >= 0.0 ? 1.0 : -1.0, p.y >= 0.0 ? 1.0 : -1.0);
    return p * 0.5 + 0.5;
}

vec4 probe(vec3 r, float lod) {
    if (uEnvOn < 0.5) return vec4(0.0);
    vec2 t = octUV(r);
    vec4 e = textureLod(uEnv, t, lod);
    vec4 n = textureLod(uEnv, t, 5.5);
    vec2 h = r.xz / max(length(r.xz), 1e-4);
    vec4 m = textureLod(uEnv, octUV(vec3(h.x * 0.82, clamp(r.y, -0.57, 0.57), h.y * 0.82)), 4.5);
    vec2 hf = uFwd.xz / max(length(uFwd.xz), 1e-4);
    vec4 f = textureLod(uEnv, octUV(vec3(hf.x * 0.82, clamp(r.y, -0.57, 0.57), hf.y * 0.82)), 3.5);
    vec4 g = textureLod(uEnv, t, 9.0);
    vec3 far = g.rgb / max(g.a, 1e-4) * mix(0.65, 1.2, smoothstep(-0.35, 0.45, r.y));
    far = mix(far, f.rgb / max(f.a, 1e-4), smoothstep(0.0, 0.15, f.a));
    far = mix(far, m.rgb / max(m.a, 1e-4), smoothstep(0.0, 0.15, m.a));
    vec3 fill = mix(far, n.rgb / max(n.a, 1e-4), smoothstep(0.0, 0.15, n.a));
    float cov = smoothstep(0.0, 0.04, g.a);
    return vec4(e.rgb + (1.0 - e.a) * fill * cov, e.a + (1.0 - e.a) * cov);
}

vec3 worldEnv(vec3 r, vec3 sunDir, vec3 sunCol, vec4 pr) {
    vec3 c = mix(gGnd, gSky * 1.25, smoothstep(-0.30, 0.45, r.y));
    c += sunCol * pow(sat(dot(r, sunDir)), 90.0) * 3.0;
    return pr.rgb + c * (1.0 - pr.a);
}

vec3 studioEnv(vec3 rv, vec4 pr) {
    return pr.rgb + mix(vec3(0.05, 0.05, 0.07), vec3(0.24, 0.27, 0.34), smoothstep(-0.5, 0.6, rv.y)) * (1.0 - pr.a);
}

vec3 studioLights(vec3 rv) {
    vec3 c = vec3(1.00, 0.96, 0.90) * smoothstep(0.55, 0.85, dot(rv, normalize(vec3(-0.45, 0.75, -0.35)))) * 1.0;
    c += vec3(0.75, 0.85, 1.00) * smoothstep(0.80, 0.95, dot(rv, normalize(vec3(0.85, 0.25, -0.2)))) * 0.9;
    c += vec3(1.00, 0.70, 0.50) * smoothstep(0.80, 0.97, dot(rv, normalize(vec3(0.30, 0.55, 0.78)))) * 0.8;
    return c;
}

void main() {
    vec4 tx = texture(uTex, vUV);
    vec3 alb = pow(tx.rgb, vec3(1.0));
    float lum = dot(alb, vec3(0.30, 0.59, 0.11));
    alb = mix(vec3(lum), alb, 1.12);
    if (uTintAmt > 0.001) {
        float mx = max(alb.r, max(alb.g, alb.b)), mn = min(alb.r, min(alb.g, alb.b));
        float metal = 1.0 - smoothstep(0.12, 0.40, (mx - mn) / (mx + 0.02));
        vec3 base = uTint * clamp(lum * 2.6, 0.04, 1.4);
        vec3 steel = vec3(lum * 1.4) * mix(vec3(1.0), uTint, 0.25);
        alb = mix(alb, mix(base, steel, metal * 0.75), uTintAmt);
    }

    vec3 V = normalize(-vPos);
    vec3 N = normalize(vN);
    if (dot(N, V) < 0.0) N = -N;
    vec3 R = reflect(-V, N);
    float ndv = sat(dot(N, V));

    float k = mix(0.30, 1.0, uLight);
    vec3 sunCol = mix(vec3(0.30, 0.36, 0.55), vec3(1.0, 0.95, 0.86), uDay) * mix(0.45, 1.0, uDay) * k;
    gSky = mix(vec3(0.10, 0.12, 0.21), vec3(0.46, 0.56, 0.76), uDay) * k + 0.05;
    gGnd = mix(vec3(0.05, 0.05, 0.06), vec3(0.28, 0.25, 0.21), uDay) * k + 0.03;
    vec3 Lw = normalize(uSun);

    vec3 ambW = mix(gGnd, gSky, N.y * 0.5 + 0.5);
    vec3 diffW = sunCol * sat((dot(N, Lw) + 0.2) / 1.2) * 0.9 + ambW * 0.9;

    vec3 L1 = fromView(normalize(vec3(-0.45, 0.75, -0.40)));
    vec3 L2 = fromView(normalize(vec3(0.85, 0.20, -0.20)));
    vec3 L3 = fromView(normalize(vec3(0.30, 0.55, 0.78)));
    vec3 diffS = vec3(1.00, 0.96, 0.90) * sat(dot(N, L1) * 0.8 + 0.2) * 0.95
               + vec3(0.65, 0.78, 1.00) * sat(dot(N, L2)) * 0.35
               + vec3(1.00, 0.72, 0.52) * sat(dot(N, L3)) * 0.45
               + vec3(0.16, 0.17, 0.21) * (N.y * 0.5 + 0.5) + 0.07;

    vec3 diff = mix(diffW, diffS, uStudio);
    diff = max(diff, vec3(0.20));

    float rough = mix(0.34, 0.16, sat(uShine - 0.5));
    float a = max(rough * rough, 0.004);
    vec3 F0 = mix(vec3(0.05), alb, 0.25 + 0.2 * sat(uShine));
    vec3 F = F0 + (1.0 - F0) * pow(1.0 - ndv, 5.0);

    vec4 pr = probe(R, rough * 14.0 + 1.0);
    vec3 sb = texture(uTex, vUV, 2.5).rgb;
    float amx = max(sb.r, max(sb.g, sb.b)), amn = min(sb.r, min(sb.g, sb.b));
    float steelK = (1.0 - smoothstep(0.08, 0.45, (amx - amn) / (amx + 0.03))) * pr.a;
    if (uMetal < 0.99) steelK *= uMetal * smoothstep(0.10, 0.50, lum);
    vec3 F0e = mix(F0, vec3(0.50, 0.51, 0.52), steelK);
    vec3 Fe = F0e + (1.0 - F0e) * pow(1.0 - ndv, 5.0);
    vec3 envW = worldEnv(R, Lw, sunCol, pr);
    vec3 envS = studioEnv(toView(R), pr);
    vec3 env = mix(envW, envS, uStudio);
    vec3 hl = studioLights(toView(R)) * uStudio;
    if (uMetal < 0.99) {
        diff *= 0.72;
        env *= 0.45 + 0.55 * uMetal;
        hl *= 0.40 + 0.60 * uMetal;
    }

    vec3 spec = vec3(0.0);
    vec3 Ls[4] = vec3[4](Lw, L1, L2, L3);
    vec3 Lc[4] = vec3[4](sunCol * 2.0 * (1.0 - uStudio), vec3(1.0, 0.96, 0.90) * 2.2 * uStudio,
                         vec3(0.65, 0.78, 1.0) * 1.0 * uStudio, vec3(1.0, 0.72, 0.52) * 1.2 * uStudio);
    for (int i = 0; i < 4; i++) {
        vec3 H = normalize(Ls[i] + V);
        float ndh = sat(dot(N, H));
        float d = ndh * ndh * (a * a - 1.0) + 1.0;
        float D = min(a * a / (PI * d * d), 60.0);
        spec += Lc[i] * D * sat(dot(N, Ls[i])) * 0.25;
    }
    vec3 c = alb * diff * (1.0 - 0.15 * sat(uShine)) * (1.0 - 0.7 * steelK);
    c += spec * F;
    float envK = 0.38 + 0.30 * sat(uShine);
    c += env * Fe * mix(envK, 1.0, steelK) + hl * F * envK;

    c += mix(gSky, vec3(0.55, 0.60, 0.72), uStudio) * pow(1.0 - ndv, 3.0) * 0.22;

    if (uFull > 0.5) c = alb * 1.12 + (spec * F + hl * F) * 0.12;
    c = c / (1.0 + 0.18 * c);
    c = clamp(c * 1.06, 0.0, 1.0);
    fragColor = vec4(c * uOpacity, uOpacity);
}
