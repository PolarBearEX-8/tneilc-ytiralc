#version 330
in vec3 Position; in vec2 UV0; in vec4 Color;
layout(std140) uniform GothicFrame {
    mat4 Proj; mat4 View;
    vec4 DirDir[2]; vec4 DirCol[2];
    vec4 PointPos[4]; vec4 PointCol[4];
    vec4 Misc;
    vec4 LensC; vec4 LensN;
    vec4 Paint[10];
};
out vec3 vViewPos; out vec2 vUv; out vec4 vColor;
void main() { vec4 p = View * vec4(Position, 1.0); vViewPos = p.xyz; vUv = UV0; vColor = vec4(Color.rgb * 4.0, Color.a); gl_Position = Proj * p; }
