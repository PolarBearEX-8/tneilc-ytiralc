#version 330 core
layout(location = 0) in vec3 Position;
layout(location = 1) in vec2 UV;
layout(location = 2) in vec3 Normal;

uniform mat4 uViewProj;
uniform mat4 uModel;
uniform float uCloth;
uniform vec4 uSize;
uniform float uTime;
uniform float uWind;

out vec3 vPos;
out vec3 vN;
out vec3 vLocal;
out vec2 vArt;
out float vAo;
flat out int vMat;

vec3 sail(vec2 p) {
    float w = mix(uSize.x, uSize.y, p.y);
    float u = p.x * 2.0 - 1.0;
    float edge = pow(max(sin(3.14159 * p.x), 0.0), 0.75);
    float body = pow(max(sin(3.14159 * min(1.0, p.y * 0.90 + 0.05)), 0.0), 0.9);
    float ripple = sin(p.y * 11.0 - uTime * 3.1 + p.x * 4.0) * 0.012 + sin(p.x * 17.0 + uTime * 2.3) * 0.008 * p.y;
    float z = (0.10 + 0.30 * uWind) * edge * body + ripple * (0.35 + 0.65 * uWind) * p.y;
    float sag = 0.10 * edge * p.y * p.y;
    return vec3(u * w * (1.0 - 0.05 * body * uWind), -p.y * uSize.z + sag, z);
}

vec3 flag(vec2 p) {
    float t = p.x;
    float amp = (0.05 + 0.10 * t) * t;
    float ph = t * 7.5 - uTime * (3.2 + 4.0 * uWind) + p.y * 0.9;
    float droop = (1.0 - uWind) * 0.30 * t * t;
    return vec3(sin(ph) * amp + sin(ph * 1.9 + 1.3) * amp * 0.28, -p.y * uSize.z - droop + 0.02 * sin(ph * 0.7) * t, -t * uSize.x * (1.0 - 0.10 * (1.0 - uWind)));
}

vec3 shape(vec2 p) { return uCloth < 1.5 ? sail(p) : flag(p); }

void main() {
    vec3 p = Position, n = Normal;
    vArt = vec2(0.0);
    if (uCloth > 0.5) {
        vec2 q = Position.xy;
        p = shape(q);
        vec3 a = shape(q + vec2(0.01, 0.0)) - shape(q - vec2(0.01, 0.0));
        vec3 b = shape(q + vec2(0.0, 0.01)) - shape(q - vec2(0.0, 0.01));
        n = normalize(cross(b, a));
        vArt = q;
    }
    vec4 wp = uModel * vec4(p, 1.0);
    gl_Position = uViewProj * wp;
    vPos = wp.xyz;
    vN = mat3(uModel) * n;
    vLocal = p;
    vMat = int(UV.x + 0.5);
    vAo = UV.y;
}
