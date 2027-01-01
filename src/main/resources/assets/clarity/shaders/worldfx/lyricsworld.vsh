#version 330 core
layout(location = 0) in vec3 Position;
layout(location = 1) in vec2 UV;
layout(location = 2) in vec4 Color;
layout(location = 3) in vec2 Aux;

uniform mat4 uViewProj;

out vec2 vUV;
out float vA;

void main() {
    vec4 p = uViewProj * vec4(Position, 1.0);
#ifdef CL_ZO
    if (Aux.x > 0.5) p.z = p.w * 0.000005;
#else
    if (Aux.x > 0.5) p.z = p.w * -0.99999;
#endif
    gl_Position = p;
    vUV = UV;
    vA = Color.a;
}
