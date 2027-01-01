#version 330 core
layout(location = 0) in vec3 Position;
layout(location = 1) in vec2 UV;
layout(location = 2) in vec3 Normal;
uniform mat4 uViewProj;
out vec2 vUv;
out vec3 vNormal;
out vec3 vPos;
void main() {
    vUv = UV;
    vNormal = Normal;
    vPos = Position;
    gl_Position = uViewProj * vec4(Position, 1.0);
}
