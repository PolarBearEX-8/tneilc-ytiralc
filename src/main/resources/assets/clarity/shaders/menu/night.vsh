#version 330 core
layout(location = 0) in vec3 Position;
layout(location = 1) in vec2 Tex;
layout(location = 2) in vec4 Colour;
layout(location = 3) in vec4 Data;

uniform mat4 uModel;
uniform vec4 uLens;
uniform vec4 uScreen;
uniform vec2 uRange;

out vec3 vPos;
centroid out vec2 vTex;
out vec3 vColour;
out vec2 vLight;
flat out vec3 vNormal;

const vec3 NORMALS[7] = vec3[7](vec3(0, -1, 0), vec3(0, 1, 0), vec3(0, 0, -1), vec3(0, 0, 1), vec3(-1, 0, 0), vec3(1, 0, 0), vec3(0));

void main() {
    vec4 p = uModel * vec4(Position, 1.0);
    vPos = p.xyz;
    vTex = Tex;
    vColour = Colour.rgb;
    vLight = Data.xy / 255.0;
    vNormal = mat3(uModel) * NORMALS[int(Data.z + 0.5)];
    float w = uLens.z - p.z;
    float x = ((p.x - uLens.x) * uLens.z + uLens.x * w) * uScreen.x;
    float y = ((p.y - uLens.y) * uLens.z + uLens.y * w) * uScreen.y + uScreen.z * w;
    float n = uRange.x, f = uRange.y;
    gl_Position = vec4(x, y, (f + n) / (f - n) * w - 2.0 * f * n / (f - n), w);
#ifdef CL_ZO
    gl_Position.z = (gl_Position.z + w) * 0.5;
#endif
}
