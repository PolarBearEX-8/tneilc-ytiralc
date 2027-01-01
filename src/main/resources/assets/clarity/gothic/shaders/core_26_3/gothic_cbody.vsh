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
layout(std140) uniform GothicPart {
    mat4 Model;
    vec4 Mat;
    vec4 Skin[10];
};
layout(location = 0) out vec3 vPos; layout(location = 1) out vec3 vNormal; layout(location = 2) out vec2 vUv; layout(location = 3) out vec3 vLocal;
void main() { vec4 p = Model * vec4(Position, 1.0); vPos = p.xyz; vNormal = transpose(inverse(mat3(Model))) * Normal; vUv = UV0; vLocal = Position; gl_Position = Proj * (View * vec4(p.xyz, 1.0)); }
