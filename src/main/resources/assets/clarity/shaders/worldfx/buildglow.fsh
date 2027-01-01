#version 330 core
in vec2 uv;
out vec4 fragColor;

uniform sampler2D uTex;
uniform sampler2D uGlow;
uniform vec2 uTexel;
uniform float uGain;

float hash(vec2 p) { vec3 q = fract(vec3(p.xyx) * 0.1031); q += dot(q, q.yzx + 33.33); return fract((q.x + q.y) * q.z); }

vec3 at(float x, float y) { return texture(uTex, uv + vec2(x, y) * uTexel).rgb; }

void main() {
#if VARIANT == 0
    vec3 c = at(0.0, 0.0) * 0.125;
    c += (at(-1.0, -1.0) + at(1.0, -1.0) + at(-1.0, 1.0) + at(1.0, 1.0)) * 0.125;
    c += (at(-2.0, 0.0) + at(2.0, 0.0) + at(0.0, -2.0) + at(0.0, 2.0)) * 0.0625;
    c += (at(-2.0, -2.0) + at(2.0, -2.0) + at(-2.0, 2.0) + at(2.0, 2.0)) * 0.03125;
    fragColor = vec4(c, 1.0);
#elif VARIANT == 1
    vec3 c = at(0.0, 0.0) * 4.0;
    c += (at(-1.0, 0.0) + at(1.0, 0.0) + at(0.0, -1.0) + at(0.0, 1.0)) * 2.0;
    c += at(-1.0, -1.0) + at(1.0, -1.0) + at(-1.0, 1.0) + at(1.0, 1.0);
    fragColor = vec4(c / 16.0 * uGain, 1.0);
#else
    vec3 core = at(0.0, 0.0) * 0.5 + (at(-0.6, -0.6) + at(0.6, -0.6) + at(-0.6, 0.6) + at(0.6, 0.6)) * 0.125;
    vec3 glow = texture(uGlow, uv).rgb;
    vec3 raw = core * 1.25 + glow * uGain;
    float top = max(raw.r, max(raw.g, raw.b));
    if (top < 0.003) discard;
    float m = 1.0 - exp(-top);
    vec3 c = mix(raw / top * m, vec3(m), 0.7 * smoothstep(1.4, 5.5, top));
    c += (hash(gl_FragCoord.xy) - 0.5) / 255.0;
    fragColor = vec4(max(c, 0.0), m * (0.5 + 0.45 * m));
#endif
}
