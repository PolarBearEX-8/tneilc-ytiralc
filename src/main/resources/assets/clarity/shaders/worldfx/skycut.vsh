#version 330 core
// LIGHT CUT: one stroke of light through the point you hit. The quad faces the camera, tilted to uTilt.
uniform mat4  uViewProj;
uniform vec3  uRight, uUp, uFwd, uOrigin;
uniform float uTilt, uSize;
out vec2 vQ;
void main() {
    vec2 q = vec2((gl_VertexID & 1) == 1 ? 1.0 : -1.0, gl_VertexID >= 2 ? 1.0 : -1.0);
    float c = cos(uTilt), s = sin(uTilt);
    vec3 a = uRight * c + uUp * s, b = uUp * c - uRight * s;
    vQ = q * vec2(1.0, 0.5);
    gl_Position = uViewProj * vec4(uOrigin - uFwd * 0.42 + (a * vQ.x + b * vQ.y) * 1.35 * uSize, 1.0);
}
