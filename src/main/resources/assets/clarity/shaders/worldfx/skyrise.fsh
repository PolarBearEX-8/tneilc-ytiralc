#version 330 core
in float vS;
in vec3 vCol;
out vec4 fragColor;
// Light on its way to nothing. sRGB lifts faint light a lot, so without this the last sliver of a glow ends in a visible line.
vec3 fade(vec3 c) { float m = max(c.r, max(c.g, c.b)); return pow(max(c, vec3(0.0)), vec3(1.0 / 2.2)) * (m / (m + 0.010)); }

void main() {
    vec3 c = vCol * exp(-vS * vS * 3.0) * smoothstep(1.0, 0.6, abs(vS));
    vec3 o = fade(c);
    if (max(o.r, max(o.g, o.b)) < 0.0012) discard;
    fragColor = vec4(o, max(o.r, max(o.g, o.b)) * 0.35);
}
