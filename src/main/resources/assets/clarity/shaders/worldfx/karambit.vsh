#version 330 core
layout(location = 0) in vec3 Position;
layout(location = 1) in vec2 UV;
layout(location = 2) in vec3 Normal;

uniform mat4 uViewProj;
uniform mat4 uModel;

out vec3 vPos;
out vec3 vN;
out vec2 vUV;

void main() {
    vec4 wp = uModel * vec4(Position, 1.0);
    gl_Position = uViewProj * wp;
    vPos = wp.xyz;
    vN = mat3(uModel) * Normal;
    vUV = UV;
}
