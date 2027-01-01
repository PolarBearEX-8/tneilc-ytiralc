#version 330 core
in vec2 vUV;
in float vA;
out vec4 fragColor;

uniform sampler2D uTex;

void main() {
    vec4 c = texture(uTex, vUV) * vA;
    if (c.a < 0.002 && dot(c.rgb, vec3(1.0)) < 0.002) discard;
    fragColor = c;
}
