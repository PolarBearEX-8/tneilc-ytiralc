#version 330 core
// Dust in the air, one instanced draw through WorldFx.drawInstanced. No CPU particles: every speck comes from its
// instance number and repeats in a box around the camera. Close specks fall out of focus like they would on a lens.
uniform mat4  uViewProj;
uniform vec3  uRight, uUp;
uniform float uTime, uAmount, uFocal;  // uFocal = screen pixels per radian
uniform vec3  uCamMod;                 // camera position mod (uBox.x, uBox.y, uBox.x)
uniform vec2  uBox;

out vec2  vUv;
flat out float vSoft;
flat out float vAlpha;

vec4 hash41(float p) { vec4 p4 = fract(vec4(p) * vec4(0.1031, 0.1030, 0.0973, 0.1099)); p4 += dot(p4, p4.wzxy + 33.33); return fract((p4.xxyz + p4.yzzw) * p4.zywx); }

void main() {
    vUv = vec2((gl_VertexID & 1) == 1 ? 1.0 : -1.0, gl_VertexID >= 2 ? 1.0 : -1.0);
    float id = float(gl_InstanceID);
    vec4 h = hash41(id * 1.7 + 11.0), g = hash41(id * 3.3 + 77.0);
    vSoft = 0.0; vAlpha = 0.0;
    gl_Position = vec4(2.0, 2.0, 2.0, 1.0);
    if (h.w > uAmount) return;

    vec3 b = vec3(uBox.x, uBox.y, uBox.x);
    float R = uBox.x * 0.5, t = uTime * 0.12;
    vec3 c = mod((h.xyz + vec3(uTime * 0.0022, uTime * 0.0011 * (g.x - 0.35), uTime * 0.0016)) * b - uCamMod, b) - b * 0.5;
    c += vec3(sin(t * 2.1 + g.x * 40.0), 0.7 * sin(t * 1.7 + g.y * 40.0), cos(t * 1.9 + g.z * 40.0)) * 0.55;
    float dd = length(c);
    float real = 0.008 + 0.018 * g.x * g.x;
    float blur = 0.011 * abs(1.0 - dd / 9.0) * smoothstep(9.0, 1.0, dd);
    float s = max(real + blur, 1.15 * dd / uFocal);
    float tw = 0.45 + 0.55 * pow(0.5 + 0.5 * sin(uTime * (0.5 + g.w) + g.y * 50.0), 2.0);
    vSoft = clamp(blur / s * 1.3, 0.0, 1.0);
    vAlpha = tw * min(1.0, (real * real) / (s * s) * 2.4 + 0.02) * smoothstep(R, R * 0.55, dd) * smoothstep(0.35, 1.1, dd);
    gl_Position = uViewProj * vec4(c + (uRight * vUv.x + uUp * vUv.y) * s, 1.0);
}
