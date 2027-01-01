uniform sampler2D uScene;
uniform sampler2D uBright;
uniform sampler2D uDepth;
uniform sampler2D uSaved;
uniform sampler3D uNoise;
uniform mat4  uInvViewProj;
uniform vec2  uTexel;

uniform float uStart;
uniform float uRange;
uniform float uSigma;
uniform float uMaxA;
uniform float uCamH;
uniform float uFalloff;
uniform float uSkyK;
uniform float uNoiseK;
uniform float uNoiseF;
uniform vec3  uOff0, uOff1, uOff2;
uniform int   uSteps;
uniform vec3  uFogCol;
uniform vec3  uSunDir;
uniform vec3  uSunCol;
uniform float uGlowK;
uniform float uGlowCut;
uniform float uFade;

in vec2 uv;
layout(location = 0) out vec4 fragColor;
#if !defined(CL_COSMETIC) && !defined(CL_BRIGHT)
layout(location = 1) out vec4 savedDepth;
#endif

float ign(vec2 p) { return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715)))); }

vec3 toLin(vec3 c) { return pow(max(c, vec3(0.0)), vec3(2.2)); }
vec3 toSrgb(vec3 c) { return pow(max(c, vec3(0.0)), vec3(1.0 / 2.2)); }

float dens(float y) { return exp(-uFalloff * max(y + uCamH, 0.0)); }

float heightIntegral(float a, float b, float dy) {
    if (b <= a) return 0.0;
    float y0 = uCamH, k = uFalloff;
    if (k < 1e-5) return b - a;
    if (abs(dy) < 1e-4) return (b - a) * exp(-k * max(y0 + dy * 0.5 * (a + b), 0.0));
    float t0 = -y0 / dy;
    float lo = a, hi = b, below = 0.0;
    if (dy > 0.0) { below = clamp(t0, a, b) - a; lo = max(a, t0); }
    else          { below = b - clamp(t0, a, b); hi = min(b, t0); }
    float above = 0.0;
    if (hi > lo) {
        float kd = k * dy;
        float yl = max(y0 + dy * lo, 0.0), yh = max(y0 + dy * hi, 0.0);
        float x = kd * (hi - lo);
        if (abs(x) < 1e-3) above = (hi - lo) * exp(-k * yl) * (1.0 - 0.5 * x);
        else above = (exp(-k * yl) - exp(-k * yh)) / kd;
    }
    return below + max(above, 0.0);
}

float fbm(vec3 p) {
    float n = texture(uNoise, p * uNoiseF + uOff0).r * 0.55;
    n += texture(uNoise, p * (uNoiseF * 2.0) + uOff1).r * 0.30;
    n += texture(uNoise, p * (uNoiseF * 4.0) + uOff2).r * 0.15;
    return n;
}

vec2 fogAlong(vec3 rd, float d, bool sky) {
    float a = uStart;
    float b = sky ? 1e5 : d;
    if (b <= a) return vec2(0.0, 0.5);
    float tau = uSigma * heightIntegral(a, b, rd.y);

    float m = 1.0, nAvg = 0.5;
    if (uNoiseK > 0.001 && uSteps > 0) {
        float b2 = min(b, a + uRange * 1.6);
        const float j = 0.5;
        float sw = 0.0, sn = 0.0, sm = 0.0, T = 1.0, prevT = a;
        float fs = float(uSteps);
        for (int i = 0; i < 12; i++) {
            if (i >= uSteps) break;
            float u = (float(i) + j) / fs;
            float t = a + (b2 - a) * u;
            float dt = max(t - prevT, 1e-3); prevT = t;
            vec3 p = rd * t;
            float n = fbm(p);
            float nn = clamp((n - 0.5) * 2.4 + 0.5, 0.0, 1.0);
            float md = 1.0 + uNoiseK * (nn * 2.0 - 1.0) * 0.8;
            float de = uSigma * dens(p.y) * dt;
            float w = de * T;
            sw += w; sm += w * md; sn += w * nn;
            T *= exp(-de * md);
        }
        if (sw > 1e-6) { m = sm / sw; nAvg = sn / sw; }
    }
    float alpha = 1.0 - exp(-tau * m);
    alpha = min(alpha, uMaxA);
    if (sky) alpha *= uSkyK;
    return vec2(alpha * uFade, nAvg);
}

vec3 fogLight(vec3 rd, float nAvg) {
    float c = max(dot(rd, uSunDir), 0.0);
    float glow = pow(c, 5.0) * 0.45 + pow(c, 28.0) * 0.9 + pow(c, 300.0) * 1.6;
    vec3 col = uFogCol * (1.0 + uNoiseK * (nAvg - 0.5) * 0.7);
    return col + uSunCol * glow;
}

vec3 wide(vec2 p, float lod) {
    vec2 o = uTexel * 2.0 * exp2(lod) * 0.75;
    vec3 c = textureLod(uBright, p, lod).rgb * 2.0;
    c += textureLod(uBright, p + vec2( o.x,  o.y), lod).rgb;
    c += textureLod(uBright, p + vec2(-o.x,  o.y), lod).rgb;
    c += textureLod(uBright, p + vec2( o.x, -o.y), lod).rgb;
    c += textureLod(uBright, p + vec2(-o.x, -o.y), lod).rgb;
    return c / 6.0;
}

void main() {
#ifdef CL_BRIGHT
    vec3 c = vec3(0.0);
    for (int i = 0; i < 4; i++) {
        vec2 q = uv + uTexel * vec2(i == 0 || i == 2 ? -0.5 : 0.5, i < 2 ? -0.5 : 0.5);
        if ((1.0 - texture(uDepth, q).r) < 0.99999) c = max(c, toLin(texture(uScene, q).rgb));
    }
    float l = dot(c, vec3(0.2126, 0.7152, 0.0722));
    fragColor = vec4(c * smoothstep(uGlowCut, uGlowCut * 1.8, l), 1.0);
    return;
#else
    float d0 = (1.0 - texture(uDepth, uv).r);
    vec4 w = uInvViewProj * vec4(uv * 2.0 - 1.0, d0 * 2.0 - 1.0, 1.0);
    vec3 P = w.xyz / w.w;
    bool sky = d0 >= 0.99999;
    vec3 rd;
    if (sky) {
        vec4 f = uInvViewProj * vec4(uv * 2.0 - 1.0, 1.0, 1.0);
        rd = normalize(f.xyz / f.w);
    } else rd = normalize(P);
    float dist = sky ? 1e9 : length(P);

    float r1 = fract(sin(dot(gl_FragCoord.xy, vec2(12.9898, 78.233))) * 43758.5453);
    float r2 = ign(gl_FragCoord.xy + 17.0);
    vec3 dither = vec3((r1 + r2 - 1.0) / 255.0);

#ifdef CL_COSMETIC
    float saved = texture(uSaved, uv).r;
    if (abs(saved - d0) < 1e-7 || sky) discard;
    vec2 fa = fogAlong(rd, dist, false);
    if (fa.x < 0.002) discard;
    vec3 fc = toSrgb(fogLight(rd, fa.y));
    fragColor = vec4(fc + dither, fa.x);
#else
    savedDepth = vec4(d0, 0.0, 0.0, 1.0);
    vec3 scene = toLin(texture(uScene, uv).rgb);
    vec2 fa = fogAlong(rd, dist, sky);
    vec3 col = mix(scene, fogLight(rd, fa.y), fa.x);

    if (uGlowK > 0.001 && fa.x > 0.01) {
        vec3 g = textureLod(uBright, uv, 1.5).rgb * 0.6 + wide(uv, 3.0) * 2.5 + wide(uv, 4.5) * 6.0 + wide(uv, 5.5) * 8.0;
        g *= uGlowK;
        g = g / (1.0 + g);
        col += g * (0.25 + 0.75 * fa.x);
    }
    fragColor = vec4(toSrgb(col) + dither, 1.0);
#endif
#endif
}
