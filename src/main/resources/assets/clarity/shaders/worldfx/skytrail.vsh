#version 330 core
// SKY TRAIL MESHES: Mirror Path (a ribbon on the floor) and Glass Echo (the limbs of a past pose). Built on the CPU.
layout(location = 0) in vec3 Position;
layout(location = 1) in vec2 UV;       // path: x = blocks travelled, y = -1..1 across. echo: 0..1 over the face
layout(location = 2) in vec4 Color;    // rgb = way it faces, 0..1
layout(location = 3) in vec2 Aux;      // x = age 0..1, y = 1 where there is ground underneath (path) or the face size (echo)
uniform mat4 uViewProj;
out vec3 vPos, vN;
out vec2 vUV, vAux;
void main() { vPos = Position; vUV = UV; vN = Color.rgb * 2.0 - 1.0; vAux = Aux; gl_Position = uViewProj * vec4(Position, 1.0); }
