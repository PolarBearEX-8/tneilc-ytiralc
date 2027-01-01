#version 330
#extension GL_ARB_separate_shader_objects : require
layout(location = 2) in vec2 vUv; layout(location = 0) out vec4 fragColor; uniform sampler2D GlowLayer;
float dith(vec2 p) { return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715)))) - 0.5; }
#ifdef GOTHIC_8BIT
const float FX = 8.0;
#else
const float FX = 1.0;
#endif
#ifdef GOTHIC_8BIT
const float HDR_MAX = 8.0;
vec3 enc(vec3 c, vec2 p) { return sqrt(sqrt(clamp(c / HDR_MAX, 0.0, 1.0))) + dith(p) / 255.0; }
vec3 dec(vec3 v) { v *= v; return v * v * HDR_MAX; }
#else
vec3 enc(vec3 c, vec2 p) { return c; }
vec3 dec(vec3 v) { return v; }
#endif
void main() { vec3 c = texture(GlowLayer, vUv).rgb * FX; fragColor = vec4(enc(c * smoothstep(1.0, 1.01, dot(c, vec3(0.2126729, 0.7151522, 0.0721750))), gl_FragCoord.xy), 1.0); }
