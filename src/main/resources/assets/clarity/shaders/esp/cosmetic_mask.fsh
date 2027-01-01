#version 330 core
in vec2 uv;
out vec4 outColor;
uniform sampler2D Side;
uniform vec3 uTag;

void main() {
    float a = texelFetch(Side, ivec2(gl_FragCoord.xy), 0).a;
    if (a < 0.3) discard;
    outColor = vec4(uTag, 1.0);
}
