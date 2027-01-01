#version 330 core
layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aLocal;
layout(location = 2) in vec3 aNrm;
layout(location = 3) in vec3 aSize;

uniform mat4 uViewProj;
out vec3 vLocal;
out vec3 vN;
out vec3 vSize;

void main() {
    vLocal = aLocal;
    vN = aNrm;
    vSize = aSize;
    gl_Position = uViewProj * vec4(aPos, 1.0);
}
