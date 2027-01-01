#version 330 core
layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aNrm;
layout(location = 2) in vec4 aAux;
layout(location = 3) in vec2 aAO;

uniform mat4  uViewProj;
uniform mat4  uModel;
uniform vec4  uWheel[4];
uniform float uSpin;
uniform float uSteer;
uniform vec4  uSW;
uniform float uSWTurn;
uniform vec4  uHinge;
uniform vec4  uHingeAxis;

out vec3 vWorld;
out vec3 vN;
out vec3 vLocal;
out vec3 vLocalN;
out vec3 vWheel;
flat out float vMat;
out vec2 vAB;
out float vAO;

vec3 turn(vec3 v, vec3 axis, float a) {
    float c = cos(a), s = sin(a);
    return v * c + cross(axis, v) * s + axis * dot(axis, v) * (1.0 - c);
}

void main() {
    vec3 p = aPos, n = aNrm;
    int part = int(aAux.y + 0.5);
    vWheel = vec3(0.0);
    if (part >= 1 && part <= 14) {
        int wi = part % 10 - 1;
        vec3 c = uWheel[wi].xyz;
        vec3 q = p - c, m = n;
        if (part < 10) {
            float cs = cos(uSpin), sn = sin(uSpin);
            mat2 r = mat2(cs, sn, -sn, cs);
            q.yz = r * q.yz; m.yz = r * m.yz;
        }
        vWheel = q;
        if (wi < 2) {
            float cs = cos(uSteer), sn = sin(uSteer);
            mat2 r = mat2(cs, -sn, sn, cs);
            q.xz = r * q.xz; m.xz = r * m.xz;
        }
        p = c + q; n = m;
    } else if (part == 30 || part == 31) {
        bool left = part == 30;
        vec3 h = left ? vec3(-uHinge.x, uHinge.yz) : uHinge.xyz;
        vec3 ax = normalize(left ? vec3(uHingeAxis.x, -uHingeAxis.y, -uHingeAxis.z) : uHingeAxis.xyz);
        float a = left ? uHingeAxis.w : uHinge.w;
        p = h + turn(p - h, ax, a);
        n = turn(n, ax, a);
    } else if (part == 20) {
        vec3 axis = normalize(vec3(0.0, sin(uSW.w), -cos(uSW.w)));
        p = uSW.xyz + turn(p - uSW.xyz, axis, uSWTurn);
        n = turn(n, axis, uSWTurn);
    }
    vec4 w = uModel * vec4(p, 1.0);
    vWorld = w.xyz;
    vN = mat3(uModel) * n;
    vLocal = p;
    vLocalN = n;
    vMat = aAux.x;
    vAB = aAux.zw;
    vAO = aAO.x;
    gl_Position = uViewProj * w;
}
