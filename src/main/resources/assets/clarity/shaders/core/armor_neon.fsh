#version 330
#extension GL_ARB_separate_shader_objects : require
#include <minecraft:globals.glsl>
#define CL_TIME (GameTime * 1200.0)

uniform sampler2D Sampler0;

layout(location = 0) in vec4 vColor;
layout(location = 1) in vec2 vUV;
layout(location = 2) in vec3 vNormal;
layout(location = 3) in vec3 vView;
layout(location = 4) in vec4 vLight;

layout(location = 0) out vec4 fragColor;

float hash12(vec2 p) { vec3 p3 = fract(vec3(p.xyx) * 0.1031); p3 += dot(p3, p3.yzx + 33.33); return fract((p3.x + p3.y) * p3.z); }
vec2 hash22(vec2 p) { vec3 p3 = fract(vec3(p.xyx) * vec3(0.1031, 0.1030, 0.0973)); p3 += dot(p3, p3.yzx + 33.33); return fract((p3.xx + p3.yz) * p3.zy); }
float vnoise(vec2 p) { vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash12(i), hash12(i + vec2(1, 0)), f.x), mix(hash12(i + vec2(0, 1)), hash12(i + vec2(1, 1)), f.x), f.y); }
float fbm(vec2 p) { return vnoise(p) * 0.5 + vnoise(p * 2.03 + 7.1) * 0.3 + vnoise(p * 4.07 + 3.3) * 0.2; }
float luma(vec3 c) { return dot(c, vec3(0.2126, 0.7152, 0.0722)); }
vec3 hue(float h) { return clamp(abs(fract(h + vec3(0.0, 2.0 / 3.0, 1.0 / 3.0)) * 6.0 - 3.0) - 1.0, 0.0, 1.0); }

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
    vec2 g = px / 4.0;
    vec2 cell = floor(g), f = fract(g);
    float h = hash12(cell);
    float trace = h < 0.5 ? smoothstep(0.1, 0.0, abs(f.y - 0.5)) : smoothstep(0.1, 0.0, abs(f.x - 0.5));
    trace *= step(0.35, hash12(cell + 9.0));
    float pulse = smoothstep(0.85, 1.0, fract((h < 0.5 ? f.x : f.y) * 0.5 + h * 3.0 - T * 0.8));
    float s = seams(vUV);
    vec3 body = tex.rgb * 0.05 * light;
    col = body + c1 * (s * 1.4 + trace * 0.55 + trace * pulse * 1.4) + c1 * fres * 0.5;
    a = 1.0;
    fragColor = vec4(col, clamp(a * opacity, 0.0, 1.0));
}
