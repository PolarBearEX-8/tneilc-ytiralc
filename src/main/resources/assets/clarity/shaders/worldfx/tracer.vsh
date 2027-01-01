#version 330 core
uniform mat4  uViewProj;
uniform vec2  uStart;
uniform vec2  uScreen;
uniform float uWidth;
uniform vec4  uPos[64];
uniform vec4  uCol[64];

flat out vec2 vA;
flat out vec2 vB;
flat out vec4 vCol;

void main() {
    int i = gl_InstanceID;
    vec4 clip = uViewProj * vec4(uPos[i].xyz, 1.0);
    vec2 a = uStart, b;
    if (clip.w > 1e-3) b = clip.xy / clip.w;
    else b = a + normalize(clip.xy + vec2(1e-6, 0.0)) * 4.0;
    vec2 d = b - a;
    float L = length(d);
    if (L > 4.0) b = a + d / L * 4.0;

    vec2 A = (a * 0.5 + 0.5) * uScreen;
    vec2 B = (b * 0.5 + 0.5) * uScreen;
    vec2 dir = B - A;
    float len = length(dir);
    dir = len > 1e-4 ? dir / len : vec2(1.0, 0.0);
    vec2 nrm = vec2(-dir.y, dir.x);
    float hw = uWidth * 0.5 + 1.5;

    vec2 c = vec2((gl_VertexID & 1) == 0 ? -1.0 : 1.0, (gl_VertexID & 2) == 0 ? -1.0 : 1.0);
    vec2 P = (c.x < 0.0 ? A - dir * hw : B + dir * hw) + nrm * (c.y * hw);
    gl_Position = vec4(P / uScreen * 2.0 - 1.0, 0.0, 1.0);
    vA = A; vB = B; vCol = uCol[i];
}
