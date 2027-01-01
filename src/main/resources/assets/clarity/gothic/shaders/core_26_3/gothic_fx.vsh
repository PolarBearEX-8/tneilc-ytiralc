#version 330
#extension GL_ARB_separate_shader_objects : require
layout(location = 0) in vec3 Position; layout(location = 1) in vec2 UV0; layout(location = 2) in vec4 Color;
layout(std140) uniform GothicFrame {
    mat4 Proj; mat4 View;
    vec4 DirDir[2]; vec4 DirCol[2];
    vec4 PointPos[4]; vec4 PointCol[4];
    vec4 Misc;
    vec4 LensC; vec4 LensN;
    vec4 Paint[10];
};
layout(location = 1) out vec3 vViewPos; layout(location = 2) out vec2 vUv; layout(location = 3) out vec4 vColor;
void main() { vec4 p = View * vec4(Position, 1.0); vViewPos = p.xyz; vUv = UV0; vColor = vec4(Color.rgb * 4.0, Color.a); gl_Position = Proj * p; }
