#version 330 core
in vec2 vUV;
in vec4 vColor;
in vec2 vAux;
out vec4 fragColor;

uniform float uSeed;

float hash(float p) { p = fract(p * 0.1031); p *= p + 33.33; return fract(p * (p + p)); }
float vn(float x) { float i = floor(x), f = fract(x); f = f * f * (3.0 - 2.0 * f); return mix(hash(i), hash(i + 1.0), f); }

void main() {
    float k = vAux.x, e;
    if (vAux.y < 0.5) {
        float r = length(vUV), a = atan(vUV.y, vUV.x) / 6.2831853 + 0.5;
        float spikes = mix(vn(a * 7.0 + uSeed), vn(fract(a) * 7.0 + uSeed - 7.0), a);
        float reach = 0.20 + 0.46 * spikes * spikes;
        e = exp(-r / (reach * 0.42)) * 1.9;
        e *= smoothstep(1.0, 0.25, r);
    } else {
        float x = vUV.x * 0.5 + 0.5, w = 0.30 * (1.0 - x) * (0.7 + 0.6 * vn(x * 6.0 + uSeed + k * 5.0)) + 0.02;
        e = exp(-abs(vUV.y) / w * 1.5) * smoothstep(0.0, 0.15, x) * smoothstep(1.0, 0.2, x) * smoothstep(1.0, 0.5, abs(vUV.y)) * 1.5;
    }
    e *= vColor.a;
    vec3 c = vColor.rgb * min(e, 1.4) + vec3(1.0, 0.97, 0.88) * smoothstep(0.55, 1.5, e);
    fragColor = vec4(c, clamp(e * 0.35, 0.0, 0.6));
}
