#version 330 core
uniform mat4 uViewProj;
uniform vec4 uBox[24];
flat out int vPart;

const int IDX[36] = int[36](0, 2, 3, 0, 3, 1, 4, 5, 7, 4, 7, 6, 0, 1, 5, 0, 5, 4, 2, 6, 7, 2, 7, 3, 0, 4, 6, 0, 6, 2, 1, 3, 7, 1, 7, 5);

void main() {
    int part = gl_VertexID / 36, c = IDX[gl_VertexID % 36];
    vec3 s = vec3((c & 1) != 0 ? 1.0 : -1.0, (c & 2) != 0 ? 1.0 : -1.0, (c & 4) != 0 ? 1.0 : -1.0);
    vec4 o = uBox[part * 4], a = uBox[part * 4 + 1], b = uBox[part * 4 + 2], w = uBox[part * 4 + 3];
    vec3 p = o.xyz + a.xyz * s.x * (a.w + 0.09) + b.xyz * s.y * (b.w + 0.09) + w.xyz * s.z * (w.w + 0.09);
    vPart = part;
    gl_Position = uViewProj * vec4(p, 1.0);
}
