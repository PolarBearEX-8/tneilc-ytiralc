#version 330 core
in vec3 vPos;
in vec3 vN;
in vec3 vLocal;
in vec2 vArt;
in float vAo;
flat in int vMat;
out vec4 fragColor;

uniform sampler2D uTex;
uniform sampler2D uEnv;
uniform float uEnvOn;
uniform float uCloth;
uniform vec3  uSun;
uniform float uDay, uLight;
uniform float uFull;
uniform float uOpacity;
uniform vec3  uTintA, uTintB, uGlow;
uniform float uGlowAmt;
uniform vec3  uRight, uUp, uFwd;

const float PI = 3.14159265;
float sat(float x) { return clamp(x, 0.0, 1.0); }
vec3 lin(vec3 c) { return pow(c, vec3(2.2)); }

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

float hash(vec3 p) { p = fract(p * 0.3183099 + 0.1); p *= 17.0; return fract(p.x * p.y * p.z * (p.x + p.y + p.z)); }

float vnoise(vec3 x) {
    vec3 i = floor(x), f = fract(x);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(hash(i), hash(i + vec3(1, 0, 0)), f.x), mix(hash(i + vec3(0, 1, 0)), hash(i + vec3(1, 1, 0)), f.x), f.y),
               mix(mix(hash(i + vec3(0, 0, 1)), hash(i + vec3(1, 0, 1)), f.x), mix(hash(i + vec3(0, 1, 1)), hash(i + vec3(1, 1, 1)), f.x), f.y), f.z);
}

void main() {
    vec3 alb;
    float metal, rough, glow, tint = 0.0, ao = vAo;
    vec3 N = normalize(vN), V = normalize(-vPos);
    if (dot(N, V) < 0.0) N = -N;
    float dist = length(vPos), detail = 1.0 - smoothstep(6.0, 16.0, dist);
    if (uCloth > 0.5) {
        vec4 t = texture(uTex, vArt);
        alb = lin(t.rgb); metal = 0.0; rough = 0.95; glow = 0.0; ao = 1.0;
    } else {
        vec4 m = texelFetch(uTex, ivec2(vMat, 1), 0);
        vec4 k = texelFetch(uTex, ivec2(vMat, 2), 0);
        alb = lin(texelFetch(uTex, ivec2(vMat, 0), 0).rgb);
        metal = m.r; rough = m.g; glow = m.b;
        int pattern = int(k.r * 255.0 / 16.0 + 0.5);
        tint = floor(k.g * 255.0 / 16.0 + 0.5);
        if (tint == 1.0) alb = lin(uTintA);
        else if (tint == 2.0) alb = lin(uTintB);
        else if (tint == 3.0) alb = lin(uGlow);
        if (pattern == 1) {
            float up = step(0.7, abs(N.y));
            float lane = mix(vLocal.y * 13.0, vLocal.x * 9.0, up);
            float id = floor(lane), e = abs(fract(lane) - 0.5) * 2.0;
            float g = vnoise(vec3(vLocal.z * 3.0 + id * 7.3, lane * 6.0, id)) * 0.6 + vnoise(vec3(vLocal.z * 11.0, lane * 22.0, id * 3.1)) * 0.4;
            alb *= mix(1.0, (0.80 + 0.30 * hash(vec3(id, 3.0, 7.0))) * (0.78 + 0.44 * g), 0.5 + 0.5 * detail);
            alb *= 1.0 - 0.55 * smoothstep(0.88, 1.0, e) * detail;
            rough = mix(rough, rough + 0.12 * (g - 0.5), detail);
        } else if (pattern == 2) {
            alb *= 0.90 + 0.20 * mix(0.5, vnoise(vLocal * 170.0), detail);
        } else if (pattern == 3) {
            float g = mix(0.4, hash(floor(vLocal * 420.0)), detail);
            alb *= 0.55 + 1.2 * g * g;
        }
    }

    vec3 R = reflect(-V, N);
    float ndv = sat(dot(N, V));
    float k = mix(0.22, 1.0, uLight);
    vec3 sunCol = mix(vec3(0.16, 0.20, 0.34), vec3(1.0, 0.94, 0.84), uDay) * k;
    vec3 sky = mix(vec3(0.045, 0.06, 0.12), vec3(0.42, 0.55, 0.80), uDay) * k + 0.015;
    vec3 gnd = mix(vec3(0.02, 0.02, 0.025), vec3(0.22, 0.20, 0.16), uDay) * k + 0.010;
    vec3 L = normalize(uSun);
    float ndl = dot(N, L);

    vec3 amb = mix(gnd, sky, N.y * 0.5 + 0.5);
    vec3 F0 = mix(vec3(0.045), alb, metal);
    vec3 F = F0 + (max(vec3(1.0 - rough), F0) - F0) * pow(1.0 - ndv, 5.0);
    vec3 diff = alb * (1.0 - metal) * (amb * ao * 1.05 + sunCol * sat(ndl) * mix(0.55, 1.0, ao) * 1.45);
    if (uCloth > 0.5) diff += alb * sunCol * sat(-ndl) * 0.55;

    vec3 H = normalize(L + V);
    float a = max(rough * rough, 0.02), a2 = a * a, ndh = sat(dot(N, H));
    float d = ndh * ndh * (a2 - 1.0) + 1.0;
    float D = min(a2 / (PI * d * d), 30.0);
    vec3 spec = sunCol * D * F * sat(ndl) * 0.9 / (4.0 * mix(0.35, 1.0, ndv));

    float spread = 0.15 + 0.6 * rough;
    vec3 er = mix(gnd, sky * 1.2, smoothstep(-spread, spread, R.y));
    er += sunCol * pow(sat(dot(R, L)), mix(160.0, 6.0, sqrt(rough))) * (1.0 - rough) * 1.6;
    if (metal > 0.5 || rough < 0.25) {
        vec4 pr = probe(R, rough * 9.0 + 1.5);
        er = mix(er, er * 0.35 + lin(pr.rgb) * 0.9, pr.a * 0.75);
    }
    vec3 env = er * F * mix(ao, 1.0, 0.25) * (1.0 - rough * 0.45);

    vec3 c = diff + spec + env;
    if (uFull > 0.5) c = alb * (0.62 + 0.38 * ao) * (0.9 + 0.25 * sat(N.y * 0.5 + 0.5)) + spec * 0.15 + env * 0.25;
    if (tint == 3.0) c = mix(c, alb * 1.25, glow * min(uGlowAmt, 1.0)) + alb * glow * 0.35 * max(uGlowAmt - 1.0, 0.0);
    else c += alb * glow * 1.7;
    c = c / (1.0 + 0.16 * c);
    c = pow(clamp(c, 0.0, 1.0), vec3(1.0 / 2.2));
    fragColor = vec4(c * uOpacity, uOpacity);
}
