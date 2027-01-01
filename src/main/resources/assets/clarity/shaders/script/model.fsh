in vec3 vWorld;
in vec3 vLocal;
in vec3 vNormal;
in vec3 vLocalNormal;
in vec2 vUv;
in vec4 vColor;
in vec4 vMat;
out vec4 fragColor;

uniform sampler2D uTex;
uniform sampler2D uEnv;
uniform float uTexOn, uEnvOn, uDay, uLight, uFull, uOpacity, uGlow, uCut;
uniform vec3 uSun, uTint, uFwd;

struct Surface { vec3 pos; vec3 world; vec3 normal; vec3 view; vec2 uv; vec3 color; float alpha; float glow; float metal; float rough; float shade; };

//@CODE

float cl_sat(float x) { return clamp(x, 0.0, 1.0); }
vec3 cl_lin(vec3 c) { return pow(max(c, 0.0), vec3(2.2)); }

vec2 cl_oct(vec3 r) {
    vec3 d = r / (abs(r.x) + abs(r.y) + abs(r.z));
    vec2 p = d.xz;
    if (d.y < 0.0) p = (1.0 - abs(p.yx)) * vec2(p.x >= 0.0 ? 1.0 : -1.0, p.y >= 0.0 ? 1.0 : -1.0);
    return p * 0.5 + 0.5;
}

vec4 cl_probe(vec3 r, float lod) {
    if (uEnvOn < 0.5) return vec4(0.0);
    vec2 t = cl_oct(r);
    vec4 e = textureLod(uEnv, t, lod), n = textureLod(uEnv, t, 5.5), g = textureLod(uEnv, t, 9.0);
    vec2 h = r.xz / max(length(r.xz), 1e-4), k = uFwd.xz / max(length(uFwd.xz), 1e-4);
    vec4 m = textureLod(uEnv, cl_oct(vec3(h.x * 0.82, clamp(r.y, -0.57, 0.57), h.y * 0.82)), 4.5);
    vec4 f = textureLod(uEnv, cl_oct(vec3(k.x * 0.82, clamp(r.y, -0.57, 0.57), k.y * 0.82)), 3.5);
    vec3 far = g.rgb / max(g.a, 1e-4) * mix(0.65, 1.2, smoothstep(-0.35, 0.45, r.y));
    far = mix(far, f.rgb / max(f.a, 1e-4), smoothstep(0.0, 0.15, f.a));
    far = mix(far, m.rgb / max(m.a, 1e-4), smoothstep(0.0, 0.15, m.a));
    vec3 fill = mix(far, n.rgb / max(n.a, 1e-4), smoothstep(0.0, 0.15, n.a));
    float cov = smoothstep(0.0, 0.04, g.a);
    return vec4(e.rgb + (1.0 - e.a) * fill * cov, e.a + (1.0 - e.a) * cov);
}

void main() {
    vec4 tex = uTexOn > 0.5 ? texture(uTex, vUv) : vec4(1.0);
    vec3 V = normalize(-vWorld), N = normalize(vNormal);
    if (dot(N, V) < 0.0) N = -N;
    Surface s = Surface(vLocal, vWorld, N, V, vUv, tex.rgb * vColor.rgb * uTint, tex.a * vColor.a, vMat.r, vMat.g, vMat.b, vMat.a);
#ifdef CL_SURFACE
    surface(s);
    N = normalize(s.normal);
#endif
    if (s.alpha < uCut) discard;
    float alpha = cl_sat(s.alpha) * uOpacity;
    if (alpha < 0.004) discard;

    vec3 alb = cl_lin(s.color);
    float metal = cl_sat(s.metal), rough = clamp(s.rough, 0.03, 1.0), ao = mix(0.30, 1.0, cl_sat(s.shade));
    vec3 R = reflect(-V, N), L = normalize(uSun);
    float ndv = cl_sat(dot(N, V)), ndl = dot(N, L), k = mix(0.22, 1.0, uLight);
    vec3 sunCol = mix(vec3(0.16, 0.20, 0.34), vec3(1.0, 0.94, 0.84), uDay) * k;
    vec3 sky = mix(vec3(0.045, 0.06, 0.12), vec3(0.42, 0.55, 0.80), uDay) * k + 0.015;
    vec3 gnd = mix(vec3(0.02, 0.02, 0.025), vec3(0.22, 0.20, 0.16), uDay) * k + 0.010;
    vec3 amb = mix(gnd, sky, N.y * 0.5 + 0.5), F0 = mix(vec3(0.045), alb, metal);
    vec3 F = F0 + (max(vec3(1.0 - rough), F0) - F0) * pow(1.0 - ndv, 5.0);
    vec3 diff = alb * (1.0 - metal) * (amb * ao * 1.05 + sunCol * cl_sat(ndl) * mix(0.55, 1.0, ao) * 1.45);

    vec3 H = normalize(L + V);
    float a = max(rough * rough, 0.02), a2 = a * a, ndh = cl_sat(dot(N, H)), d = ndh * ndh * (a2 - 1.0) + 1.0;
    vec3 spec = sunCol * min(a2 / (3.14159265 * d * d), 30.0) * F * cl_sat(ndl) * 0.9 / (4.0 * mix(0.35, 1.0, ndv));
    float spread = 0.15 + 0.6 * rough;
    vec3 er = mix(gnd, sky * 1.2, smoothstep(-spread, spread, R.y));
    er += sunCol * pow(cl_sat(dot(R, L)), mix(160.0, 6.0, sqrt(rough))) * (1.0 - rough) * 1.6;
    if (metal > 0.4 || rough < 0.3) {
        vec4 pr = cl_probe(R, rough * 9.0 + 1.5);
        er = mix(er, er * 0.35 + cl_lin(pr.rgb) * 0.9, pr.a * 0.75);
    }
    vec3 env = er * F * ao * (1.0 - rough * 0.45);

    vec3 c = diff + spec + env;
    if (uFull > 0.5) c = alb * (0.62 + 0.38 * ao) * (0.9 + 0.25 * cl_sat(N.y * 0.5 + 0.5)) + spec * 0.15 + env * 0.25;
    float g = max(s.glow, 0.0) * uGlow;
    c = mix(c, alb * 1.15, min(g, 1.0)) + alb * max(g - 1.0, 0.0);
    c = c / (1.0 + 0.16 * c);
    c = pow(clamp(c, 0.0, 1.0), vec3(1.0 / 2.2));
    float shine = alpha < 0.999 ? cl_sat(dot(spec + env, vec3(0.333)) * 1.6) * uOpacity : 0.0;
    fragColor = vec4(c * alpha + (alpha < 0.999 ? pow(clamp(spec + env, 0.0, 1.0), vec3(1.0 / 2.2)) * shine * 0.5 : vec3(0.0)), min(1.0, alpha + shine * 0.5));
}
