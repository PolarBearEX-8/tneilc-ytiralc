#version 330 core
in vec2 uv;
out vec4 outColor;

uniform sampler2D Mask;
uniform vec3 uSkip;

void main() {
    vec4 c = texture(Mask, uv);
    float m = c.a * step(0.002, max(max(c.r, c.g), c.b)) * step(0.03, distance(c.rgb, uSkip));
    outColor = vec4(m > 0.5 ? 1.0 : 0.0, 0.0, 0.0, 1.0);
}
