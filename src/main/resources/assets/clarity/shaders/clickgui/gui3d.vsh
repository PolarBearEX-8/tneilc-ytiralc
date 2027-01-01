#version 330 core
uniform mat4 uViewProj;
uniform vec3 uCenter;
uniform vec3 uRight;
uniform vec3 uUp;
out vec2 uv;
void main() {
    vec2 c = vec2(float(gl_VertexID & 1) * 2.0 - 1.0, float(gl_VertexID >> 1) * 2.0 - 1.0);
    vec3 p = uCenter + uRight * c.x + uUp * c.y;
    gl_Position = uViewProj * vec4(p, 1.0);
    uv = c * 0.5 + 0.5;
}
