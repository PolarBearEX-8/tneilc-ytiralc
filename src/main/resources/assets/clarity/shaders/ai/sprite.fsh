#version 330 core
in vec2 uv;
out vec4 outColor;
uniform sampler2D Sprite;
uniform float uAlpha;
void main() {
    vec4 c = texture(Sprite, uv);
    if (c.a < 0.002 && max(c.r, max(c.g, c.b)) < 0.002) discard;
    outColor = c * uAlpha;
}
