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
layout(std140) uniform GothicPart {
    mat4 Model;
    vec4 Mat;
    vec4 Skin[10];
};
out vec3 vPos; out vec3 vNormal; out vec2 vUv; out vec3 vLocal;
void main() { vec4 p = Model * vec4(Position, 1.0); vPos = p.xyz; vNormal = transpose(inverse(mat3(Model))) * Normal; vUv = UV0; vLocal = Position; gl_Position = Proj * (View * vec4(p.xyz, 1.0)); }
