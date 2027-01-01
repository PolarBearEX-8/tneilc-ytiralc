#version 330
#extension GL_ARB_separate_shader_objects : require
#include <minecraft:globals.glsl>
#define CL_TIME (GameTime * 1200.0)

uniform sampler2D Sampler0;
#ifdef CLARITY_ENV
uniform sampler2D ClarityEnv;
#endif

layout(location = 0) in vec4 vColor;
layout(location = 1) in vec2 vUV;
layout(location = 2) in vec3 vNormal;
layout(location = 3) in vec3 vView;
layout(location = 4) in vec4 vLight;
layout(location = 5) in vec3 vWorldN;
layout(location = 6) in vec3 vWorldP;
layout(location = 7) in float vPersp;
layout(location = 8) in vec3 vCamF;

layout(location = 0) out vec4 fragColor;

float hash12(vec2 p) { vec3 p3 = fract(vec3(p.xyx) * 0.1031); p3 += dot(p3, p3.yzx + 33.33); return fract((p3.x + p3.y) * p3.z); }
vec2 hash22(vec2 p) { vec3 p3 = fract(vec3(p.xyx) * vec3(0.1031, 0.1030, 0.0973)); p3 += dot(p3, p3.yzx + 33.33); return fract((p3.xx + p3.yz) * p3.zy); }
float vnoise(vec2 p) { vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash12(i), hash12(i + vec2(1, 0)), f.x), mix(hash12(i + vec2(0, 1)), hash12(i + vec2(1, 1)), f.x), f.y); }
float fbm(vec2 p) { return vnoise(p) * 0.5 + vnoise(p * 2.03 + 7.1) * 0.3 + vnoise(p * 4.07 + 3.3) * 0.2; }
float luma(vec3 c) { return dot(c, vec3(0.2126, 0.7152, 0.0722)); }
vec3 hue(float h) { return clamp(abs(fract(h + vec3(0.0, 2.0 / 3.0, 1.0 / 3.0)) * 6.0 - 3.0) - 1.0, 0.0, 1.0); }

#ifdef CLARITY_ENV
vec2 octUV(vec3 r) {
    vec3 d = r / (abs(r.x) + abs(r.y) + abs(r.z));
    vec2 p = d.xz;
    if (d.y < 0.0) p = (1.0 - abs(p.yx)) * vec2(p.x >= 0.0 ? 1.0 : -1.0, p.y >= 0.0 ? 1.0 : -1.0);
    return p * 0.5 + 0.5;
}
#endif

float seams(vec2 uv) {
    vec2 ts = 1.0 / vec2(textureSize(Sampler0, 0));
    float l = luma(texture(Sampler0, uv - vec2(ts.x, 0.0)).rgb), r = luma(texture(Sampler0, uv + vec2(ts.x, 0.0)).rgb);
    float d = luma(texture(Sampler0, uv - vec2(0.0, ts.y)).rgb), u = luma(texture(Sampler0, uv + vec2(0.0, ts.y)).rgb);
    return smoothstep(0.18, 0.4, abs(r - l) + abs(u - d));
}

void main() {
    vec4 tex = texture(Sampler0, vUV);
    if (tex.a < 0.1) discard;
    vec3 c1 = vColor.rgb;
    float opacity = vColor.a;
    float T = CL_TIME;
    vec3 N = normalize(vNormal);
    vec3 V = normalize(-vView);
    if (dot(N, V) < 0.0) N = -N;
    float ndv = clamp(dot(N, V), 0.0, 1.0);
    float fres = pow(1.0 - ndv, 3.0);
    vec3 L = normalize(vec3(-0.35, 0.8, 0.45));
    float diff = 0.5 + 0.5 * clamp(dot(N, L), 0.0, 1.0);
    vec3 R = reflect(-V, N);
    float spec = pow(clamp(dot(R, L), 0.0, 1.0), 40.0);
    float lum = luma(tex.rgb);
    vec2 px = vUV * vec2(textureSize(Sampler0, 0));
    vec3 light = max(vLight.rgb, vec3(0.1));
    vec3 col; float a;
    float up = R.y;
    vec3 skyC = mix(vec3(0.85, 0.9, 1.0), mix(c1, vec3(0.35, 0.55, 0.95), 0.5), smoothstep(0.0, 0.8, up));
    vec3 groundC = mix(vec3(0.22, 0.2, 0.18), vec3(0.06, 0.06, 0.07), smoothstep(0.0, -0.6, up));
    vec3 env = up > 0.0 ? skyC : groundC;
    env += vec3(1.0) * smoothstep(0.02, 0.0, abs(up)) * 0.6;
    env *= mix(vec3(1.0), light, 0.5);
    vec3 glint = vec3(1.0, 0.95, 0.85) * pow(clamp(dot(R, L), 0.0, 1.0), 120.0) * 3.0 * mix(vec3(1.0), light, 0.5);
#ifdef CLARITY_ENV
    if (vPersp > 0.5) {
        vec3 Nw = normalize(vWorldN);
        vec3 Vw = normalize(-vWorldP);
        if (dot(Nw, Vw) < 0.0) Nw = -Nw;
        vec3 Rw = reflect(-Vw, Nw);
        vec2 t = octUV(Rw);
        vec4 pr = textureLod(ClarityEnv, t, 0.0);
        vec4 pn = textureLod(ClarityEnv, t, 5.5);
        vec2 hz = Rw.xz / max(length(Rw.xz), 1e-4);
        vec4 pm = textureLod(ClarityEnv, octUV(vec3(hz.x * 0.82, clamp(Rw.y, -0.57, 0.57), hz.y * 0.82)), 4.5);
        vec2 hf = vCamF.xz / max(length(vCamF.xz), 1e-4);
        vec4 pf = textureLod(ClarityEnv, octUV(vec3(hf.x * 0.82, clamp(Rw.y, -0.57, 0.57), hf.y * 0.82)), 3.5);
        vec4 pg = textureLod(ClarityEnv, t, 9.0);
        vec3 far = pg.rgb / max(pg.a, 1e-4) * mix(0.65, 1.2, smoothstep(-0.35, 0.45, Rw.y));
        far = mix(far, pf.rgb / max(pf.a, 1e-4), smoothstep(0.0, 0.15, pf.a));
        far = mix(far, pm.rgb / max(pm.a, 1e-4), smoothstep(0.0, 0.15, pm.a));
        vec3 fill = mix(far, pn.rgb / max(pn.a, 1e-4), smoothstep(0.0, 0.15, pn.a));
        float cov = smoothstep(0.0, 0.04, pg.a);
        vec3 real = pr.rgb + (1.0 - pr.a) * fill * cov;
        float w = pr.a + (1.0 - pr.a) * cov;
        vec3 tint = mix(c1, vec3(1.0), 0.75 + 0.25 * fres) * mix(0.95, 1.0, fres);
        env = real * tint + env * (1.0 - w);
    }
#endif
    col = (env + glint) * (0.85 + 0.15 * lum) - seams(vUV) * 0.18;
    a = 1.0;
    fragColor = vec4(col, clamp(a * opacity, 0.0, 1.0));
}
