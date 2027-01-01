#version 330
#extension GL_ARB_separate_shader_objects : require
layout(location = 2) in vec2 vUv; layout(location = 0) out vec4 fragColor; uniform sampler2D Source; layout(std140) uniform GothicBlur { vec4 Blur; };
#ifdef GOTHIC_8BIT
const float HDR_MAX = 8.0;
float dith(vec2 p) { return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715)))) - 0.5; }
vec3 enc(vec3 c, vec2 p) { return sqrt(sqrt(clamp(c / HDR_MAX, 0.0, 1.0))) + dith(p) / 255.0; }
vec3 dec(vec3 v) { v *= v; return v * v * HDR_MAX; }
const float FX = 8.0;
#else
float dith(vec2 p) { return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715)))) - 0.5; }
vec3 enc(vec3 c, vec2 p) { return c; }
vec3 dec(vec3 v) { return v; }
const float FX = 1.0;
#endif
void main() {
    float s = Blur.z, w0 = 0.39894 / s, sum = w0; vec3 c = dec(texture(Source, vUv).rgb) * w0; int n = int(s + 0.5);
    for (int i = 1; i < n; i++) { float x = float(i), w = 0.39894 * exp(-0.5 * x * x / (s * s)) / s; c += (dec(texture(Source, vUv + Blur.xy * x).rgb) + dec(texture(Source, vUv - Blur.xy * x).rgb)) * w; sum += 2.0 * w; }
    fragColor = vec4(enc(c / sum, gl_FragCoord.xy), 1.0);
}
