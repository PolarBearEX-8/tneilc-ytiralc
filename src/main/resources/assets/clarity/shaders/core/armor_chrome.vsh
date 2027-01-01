#version 330
#extension GL_ARB_separate_shader_objects : require
#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;
layout(location = 2) in vec2 UV0;
layout(location = 3) in ivec2 UV1;
layout(location = 4) in ivec2 UV2;
layout(location = 5) in vec3 Normal;

uniform sampler2D Sampler2;

layout(location = 0) out vec4 vColor;
layout(location = 1) out vec2 vUV;
layout(location = 2) out vec3 vNormal;
layout(location = 3) out vec3 vView;
layout(location = 4) out vec4 vLight;
layout(location = 5) out vec3 vWorldN;
layout(location = 6) out vec3 vWorldP;
layout(location = 7) out float vPersp;
layout(location = 8) out vec3 vCamF;

void main() {
    vec4 view = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * view;
    vColor = Color;
    vUV = UV0;
    vNormal = normalize(mat3(ModelViewMat) * Normal);
    vView = view.xyz;
    vLight = texelFetch(Sampler2, UV2 / 16, 0);
    vWorldN = Normal;
    vWorldP = Position;
    vPersp = ProjMat[2][3] < -0.5 ? 1.0 : 0.0;
    vCamF = -vec3(ModelViewMat[0][2], ModelViewMat[1][2], ModelViewMat[2][2]);
}
