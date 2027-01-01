uniform sampler2D uScene;
uniform sampler2D uDepth;
uniform sampler2D uSaved;
uniform sampler3D uNoise;
uniform mat4  uInvViewProj;
uniform vec2  uTexel;

uniform float uRadius;
uniform float uMaxA;
uniform float uFade;
uniform float uTime;
uniform float uLit;
uniform float uGround;
uniform vec3  uC1, uC2;
uniform vec3  uSunDir, uSunCol;

in vec2 uv;
layout(location = 0) out vec4 fragColor;
#ifndef CL_COSMETIC
layout(location = 1) out vec4 savedDepth;
#endif

float ign(vec2 p) { return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715)))); }
vec3 toLin(vec3 c) { return pow(max(c, vec3(0.0)), vec3(2.2)); }
vec3 toSrgb(vec3 c) { return pow(max(c, vec3(0.0)), vec3(1.0 / 2.2)); }
vec3 film(vec3 c) { c = max(c, 0.0) * 0.92; return clamp(c * (2.51 * c + 0.03) / (c * (2.43 * c + 0.59) + 0.14), 0.0, 1.0); }
float luma(vec3 c) { return dot(c, vec3(0.2126, 0.7152, 0.0722)); }

vec3 worldAt(vec2 p, float d) {
    vec4 w = uInvViewProj * vec4(p * 2.0 - 1.0, d * 2.0 - 1.0, 1.0);
    return w.xyz / w.w;
}

float cell(vec3 p) {
    vec3 i = floor(p), f = p - i;
    f = f * f * (3.0 - 2.0 * f);
    return texture(uNoise, (i + f + 0.5) / 32.0).r;
}

float haze(float d) {
    float x = max(d / uRadius - 0.12, 0.0);
    return 1.05 * x * x;
}

vec4 silk(vec3 rd, float t) {
    float flatLen = max(length(rd.xz), 0.12);
    vec2 dir = rd.xz / max(length(rd.xz), 1e-3);
    float an = atan(rd.z, rd.x);
    float T = 1.0, past = 0.0;
    vec3 C = vec3(0.0), last = uC2 * 0.10;
    for (int i = 0; i < 7; i++) {
        float k = float(i);
        float tc = uRadius * (0.62 + 0.27 * k + 0.02 * k * k) / flatLen;
        float y = rd.y * tc + uGround;
        float s = mod(k, 2.0) * 2.0 - 1.0;
        float turn = k * 1.7;
        float sway = (cell(vec3(dir * 3.0 + turn, y * 0.10 - uTime * 0.1 + k * 4.0)) - 0.5) * 1.1 + sin(y * 0.22 + uTime * 0.6 + k * 2.0) * 0.03;
        float rate = 5.5 + k * 1.3;
        float a = an + sway * 2.2 / rate + turn;
        float cyc = rate * 1.25, stepA = 0.17 / rate;
        float zc = k * 9.0 + y * 0.035;
        float f = cell(vec3(cos(a) * cyc, sin(a) * cyc, zc));
        float g = cell(vec3(cos(a + stepA) * cyc, sin(a + stepA) * cyc, zc));
        float lit = smoothstep(-0.05, 1.05, 0.5 + (g - f) * 2.5);
        float gap = smoothstep(0.08, 0.62, cell(vec3(dir * 1.7 + turn * 3.0, k * 5.0 + y * 0.02 + uTime * 0.03 * s)) + 0.05 * k);
        vec3 c = mix(uC2, uC1, clamp(lit * 0.85 + f * 0.3 - 0.12, 0.0, 1.0)) * (0.07 + 0.72 * lit * lit) + uC1 * pow(lit, 5.0) * 0.55;
        c += uSunCol * pow(max(dot(rd, uSunDir), 0.0), 6.0) * 0.22 * (0.3 + lit);
        c *= uLit * (0.55 + 0.45 * exp(-k * 0.25));
        float reach = min(t, tc) * flatLen;
        float low = exp(-max(rd.y * min(t, tc) + uGround, 0.0) * 0.38);
        float thick = haze(reach), air = 1.0 - exp((past - thick) * mix(0.10, 1.0, low));
        past = thick;
        last = i == 0 ? c * 0.6 : mix(last, c, 0.45);
        C += T * air * (last * 0.72 + uC2 * 0.05);
        T *= 1.0 - air;
        float behind = max(t - tc, 0.0) * flatLen / uRadius;
        float al = gap * (0.46 + 0.07 * k) * (1.0 - exp(-behind * behind * 2.6)) * mix(0.30, 1.0, smoothstep(-0.5, 4.5, y));
        C += T * al * c;
        T *= 1.0 - al;
        if (tc >= t) break;
    }
    float rest = 1.0 - exp(-max(haze(t * flatLen) * 1.7 - past, 0.0));
    rest = max(rest, smoothstep(2.0, 3.4, t / uRadius));
    C += T * rest * (last * 0.5 + uC2 * 0.06);
    T *= 1.0 - rest;
    return vec4(C, 1.0 - T);
}

void main() {
    float d0 = texture(uDepth, uv).r;
    bool sky = d0 >= 0.99999;
#ifdef CL_COSMETIC
    float saved = texture(uSaved, uv).r;
    if (abs(saved - d0) < 1e-7 || sky) discard;
#else
    savedDepth = vec4(d0, 0.0, 0.0, 1.0);
#endif
    vec3 P = worldAt(uv, sky ? 0.5 : d0);
    vec3 rd = normalize(P);
    float t = sky ? 1e5 : length(P);
    vec4 v = silk(rd, t);
    float a = v.a * uFade * uMaxA;
    float r1 = fract(sin(dot(gl_FragCoord.xy, vec2(12.9898, 78.233))) * 43758.5453);
    vec3 dither = vec3((r1 + ign(gl_FragCoord.xy + 17.0) - 1.0) / 255.0);
    vec3 fog = film(v.rgb / max(v.a, 1e-3));
#ifdef CL_COSMETIC
    if (a < 0.002) discard;
    fragColor = vec4(toSrgb(fog) + dither, a);
#else
    vec3 scene = toLin(texture(uScene, uv).rgb);
    fragColor = vec4(toSrgb(mix(scene, fog, a)) + dither, 1.0);
#endif
}
