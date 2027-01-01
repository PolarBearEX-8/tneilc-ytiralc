#version 330
#extension GL_ARB_separate_shader_objects : require
#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>
#include <minecraft:globals.glsl>

#ifndef CH_OUTLINE_PX
#define CH_OUTLINE_PX 2.0
#endif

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
layout(location = 5) flat out vec4 vEnt;
layout(location = 6) flat out int vStyle;
layout(location = 7) flat out int vPass;
layout(location = 8) flat out float vFlash;
layout(location = 9) flat out vec3 vC2;

void main() {
    int u = UV1.x & 0xFFFF, v = UV1.y & 0xFFFF;
    vEnt = vec4(float((u >> 11) & 31) / 31.0, float((u >> 5) & 63) / 63.0, float(u & 31) / 31.0, float(v & 127) / 127.0);
    vStyle = (v >> 7) & 15;
    vPass = (v >> 11) & 3;
    vFlash = float((v >> 13) & 7) / 7.0;
    int lx = UV2.x & 0xFFFF, ly = UV2.y & 0xFFFF;
    vC2 = vec3(float((lx & 15) | (((lx >> 8) & 15) << 4)), float((((lx >> 12) & 15) << 4) | (ly & 15)), float((ly >> 8) & 255)) / 255.0;

    vec4 view = ModelViewMat * vec4(Position, 1.0);
    vec3 n = normalize(mat3(ModelViewMat) * Normal);
    if (vPass == 2) {
        float perPx = 2.0 / max(ScreenSize.y, 1.0) / ProjMat[1][1];
        view.xyz += n * CH_OUTLINE_PX * perPx * max(-view.z, 0.05);
    }
    gl_Position = ProjMat * view;
    vColor = Color;
    vUV = UV0;
    vNormal = n;
    vView = view.xyz;
    vLight = texelFetch(Sampler2, (UV2 >> 4) & 15, 0);
}
