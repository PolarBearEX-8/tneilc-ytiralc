#version 330
#extension GL_ARB_separate_shader_objects : require
layout(location = 0) in vec3 Position; layout(location = 1) in vec2 UV0; layout(location = 2) in vec3 Normal;
layout(std140) uniform GothicScene {
    mat4 Proj; mat4 View;
    vec4 DirDir[2]; vec4 DirCol[2];
    vec4 PointPos[4]; vec4 PointCol[4];
    vec4 Misc;
    vec4 Fog;
    vec4 Paint[10];
};
layout(location = 0) out vec3 vPos; layout(location = 2) out vec2 vUv; layout(location = 4) out vec3 vExtra;
void main() {
    vec3 p = Position; vPos = p; vUv = UV0; vExtra = Normal;
#ifdef GOTHIC_PRINT
    p *= 0.997;
#endif
#ifdef GOTHIC_RIBBON
    if (Normal.y > 0.5) p *= 0.997;
#endif
    gl_Position = Proj * (View * vec4(p, 1.0));
}
