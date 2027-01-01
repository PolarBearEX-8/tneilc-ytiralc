#version 330
in vec3 Position; in vec2 UV0; in vec3 Normal;
layout(std140) uniform GothicScene {
    mat4 Proj; mat4 View;
    vec4 DirDir[2]; vec4 DirCol[2];
    vec4 PointPos[4]; vec4 PointCol[4];
    vec4 Misc;
    vec4 Fog;
    vec4 Paint[10];
};
out vec3 vPos; out vec2 vUv; out vec3 vExtra;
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
