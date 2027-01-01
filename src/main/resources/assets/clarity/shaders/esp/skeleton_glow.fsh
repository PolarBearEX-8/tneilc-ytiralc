#version 330 core
in vec2 uv;
out vec4 outColor;

uniform sampler2D Glow;
uniform float intensity;
uniform int   useOverride;
uniform vec3  overrideColor;

void main() {
    vec4 g = textureLod(Glow, uv, 0.0);
    if (g.a < 0.002) discard;

    vec3 c = useOverride == 1 ? overrideColor : g.rgb / max(g.a, 1e-4);
    float mx = max(max(c.r, c.g), c.b);
    c = mx > 1e-3 ? c / mx : vec3(1.0);

    float x = clamp(g.a * 2.0, 0.0, 1.0);
    float s = (0.50 * x * x * x + 0.32 * pow(x, 1.4) + 0.30 * pow(x, 0.7) * smoothstep(0.0, 0.5, x)) * min(1.5, intensity);
    c += (vec3(1.0) - c) * pow(x, 5.0) * 0.5;
    outColor = vec4(c * s, s * 0.12);
}
