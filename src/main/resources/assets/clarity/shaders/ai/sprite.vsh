#version 330 core
layout(location = 0) in vec2 Corner;
uniform mat4 uViewProj;
uniform vec3 uCenter;
uniform vec3 uRight;
uniform vec3 uUp;
out vec2 uv;
void main() {
    uv = Corner * 0.5 + 0.5;
    vec3 p = uCenter + uRight * Corner.x + uUp * Corner.y;
    gl_Position = uViewProj * vec4(p, 1.0);
}
