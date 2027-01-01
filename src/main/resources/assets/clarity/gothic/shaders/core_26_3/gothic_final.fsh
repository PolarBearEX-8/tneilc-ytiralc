#version 330
#extension GL_ARB_separate_shader_objects : require

layout(location = 2) in vec2 vUv; layout(location = 0) out vec4 fragColor; uniform sampler2D World; uniform sampler2D WeaponLayer; uniform sampler2D FxLayer; uniform sampler2D Bloom0; uniform sampler2D Bloom1; uniform sampler2D Bloom2; uniform sampler2D Bloom3; uniform sampler2D Bloom4;
const float STRENGTH = 0.42, RADIUS = 0.55;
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
vec3 toLin(vec3 c) { return mix(c / 12.92, pow((c + 0.055) / 1.055, vec3(2.4)), step(0.04045, c)); }
const float EXPOSURE = 1.5, S = 0.76, D = 0.15;
vec3 toSrgb(vec3 c) { c = clamp(c, 0.0, 1.0); return mix(c * 12.92, 1.055 * pow(c, vec3(1.0 / 2.4)) - 0.055, step(0.0031308, c)); }
vec3 neutral(vec3 c) { c *= EXPOSURE; float x = min(c.r, min(c.g, c.b)); c -= x < 0.08 ? x - 6.25 * x * x : 0.04; float p = max(c.r, max(c.g, c.b)); if (p < S) return c; float d = 1.0 - S, np = 1.0 - d * d / (p + d - S); c *= np / p; return mix(c, vec3(np), 1.0 - 1.0 / (D * (p - np) + 1.0)); }
vec3 unNeutral(vec3 c) { float np = max(c.r, max(c.g, c.b)); if (np >= S) { np = min(np, 0.985); float d = 1.0 - S, p = d * d / (1.0 - np) - d + S, g = 1.0 - 1.0 / (D * (p - np) + 1.0); c = max((min(c, vec3(np)) - np * g) / (1.0 - g), 0.0) * p / np; } float x = min(c.r, min(c.g, c.b)); return (c + (x < 0.04 ? sqrt(max(x, 0.0) / 6.25) - x : 0.04)) / EXPOSURE; }
float f(float a) { return mix(a, 1.2 - a, RADIUS); }
void main() {
    vec4 world = texture(World, vUv), a = texture(WeaponLayer, vUv), x = texture(FxLayer, vUv);
    vec3 b = STRENGTH * (f(1.0) * dec(texture(Bloom0, vUv).rgb) + f(0.8) * dec(texture(Bloom1, vUv).rgb) + f(0.6) * dec(texture(Bloom2, vUv).rgb) + f(0.4) * dec(texture(Bloom3, vUv).rgb) + f(0.2) * dec(texture(Bloom4, vUv).rgb));
    if (a.a < 0.5 && x.a <= 0.0 && max(x.r, max(x.g, x.b)) <= 0.0 && max(b.r, max(b.g, b.b)) < 1e-6) { fragColor = world; return; }
    vec3 under = toLin(world.rgb) * (1.0 - x.a), back = a.a < 0.5 ? unNeutral(under) : dec(a.rgb) * (1.0 - x.a), o = toSrgb(neutral(back + x.rgb * FX + b));
    if (a.a < 0.5) o += toSrgb(under) - toSrgb(neutral(back));
    fragColor = vec4(o + dith(gl_FragCoord.xy) / 255.0, 1.0);
}
