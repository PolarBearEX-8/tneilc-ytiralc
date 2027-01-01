#version 330 core
in vec3 vPos;
in vec2 vUV;
in vec4 vColor;
in vec2 vAux;
out vec4 fragColor;

uniform float uTime;
uniform vec3  uA, uB;

void main() {
    float cube = floor(vColor.b + 0.5), k = vColor.a, ghost = vAux.x;
    vec3 N = normalize(cross(dFdx(vPos), dFdy(vPos)));
    vec3 V = normalize(-vPos);
    if (dot(N, V) < 0.0) N = -N;
    float ndv = clamp(dot(N, V), 0.0, 1.0);
    float fres = pow(1.0 - ndv, 2.5);

    vec2 uv = vUV;
    float e = min(min(uv.x, 1.0 - uv.x), min(uv.y, 1.0 - uv.y));
    float aa = max(fwidth(e), 1e-4);
    float w = cube < 0.5 ? 0.022 : 0.018;
    float line = 1.0 - smoothstep(w, w + aa * 1.5, e);
    float sheen = exp(-e * 14.0);

    vec3 L = normalize(vec3(0.3, 0.9, 0.2));
    vec3 col; float a;
    if (ghost > 0.0) {
        vec3 g = mix(uA, vec3(1.0), 0.35);
        col = g * (0.10 + fres * 0.8 + line * 0.75 + sheen * 0.12);
        a = clamp(0.10 + fres * 0.5 + line * 0.7, 0.0, 1.0) * 0.8;
        float f = 1.0 - ghost;
        col *= f * f; a *= f * f;
    } else if (cube > 1.5) {
        float lam = 0.5 + 0.5 * dot(N, L);
        float depth = smoothstep(0.0, 0.5, e);
        col = mix(uB * 0.35, uA * 0.9, lam) * (0.45 + 0.45 * lam) * (1.0 - 0.35 * depth)
            + mix(uA, vec3(1.0), 0.55) * (fres * 0.35 + sheen * 0.45);
        a = 1.0;
    } else {
        vec3 tint = mix(uA, uB, cube * 0.5);
        float body = 0.06 + 0.30 * fres;
        col = tint * body + mix(tint, vec3(1.0), 0.45) * (line * 1.05 + sheen * 0.10);
        a = clamp(body * 0.8 + line * 0.9 + sheen * 0.06, 0.0, 1.0);
    }
    col *= k; a *= k;
    if (a < 0.003) discard;
    fragColor = vec4(col, a);
}
