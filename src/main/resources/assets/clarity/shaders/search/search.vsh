#version 330 core
layout(location = 0) in vec3 aCorner;
layout(location = 1) in vec3 aNrm;
layout(location = 2) in vec3 aOff;
layout(location = 3) in vec4 aCol;

uniform mat4  uViewProj;
uniform vec3  uAnchor;
uniform float uInflate;

out vec3 vLocal;
flat out vec3 vN;
flat out vec3 vCol;
flat out int vMask;
out float vDist;

int faceOf(vec3 n) {
    if (n.x > 0.5) return 0; if (n.x < -0.5) return 1;
    if (n.y > 0.5) return 2; if (n.y < -0.5) return 3;
    if (n.z > 0.5) return 4; return 5;
}

void main() {
    int mask = int(aCol.w + 0.5);
    vMask = mask;
    vN = aNrm;
    vCol = aCol.rgb;
    vLocal = aCorner;
    if (((mask >> faceOf(aNrm)) & 1) == 1) { gl_Position = vec4(2.0, 2.0, 2.0, 1.0); vDist = 0.0; return; }
    vec3 p = uAnchor + aOff + aCorner * (1.0 + 2.0 * uInflate) - uInflate;
    vDist = length(p);
    gl_Position = uViewProj * vec4(p, 1.0);
}
