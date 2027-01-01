#version 330 core
in vec2 vLocal;
in vec2 vSrc;
in vec3 vCol;
in vec3 vGlow;
in float vA;
flat in int vShape;
flat in float vSeed;
out vec4 fragColor;

uniform sampler2D uTex;
uniform vec3 uColor1;

float hash11(float p) { p = fract(p * 0.1031); p *= p + 33.33; p *= p + p; return fract(p); }

void main() {
    vec2 l = vLocal;
    float m;
    vec3 col = vCol;
    float cov = 1.0;
    if (vShape == 1) {
        float d2 = dot(l, l);
        m = exp(-d2 * 2.8) * step(d2, 1.0);
    } else if (vShape == 2) {
        m = exp(-l.y * l.y * 6.0) * smoothstep(1.0, 0.2, abs(l.x)) * smoothstep(-1.0, 0.4, l.x);
    } else if (vShape == 3) {
        float a0 = hash11(vSeed * 31.0) * 6.283;
        vec2 n1 = vec2(cos(a0), sin(a0)), n2 = vec2(cos(a0 + 2.2), sin(a0 + 2.2)), n3 = vec2(cos(a0 + 4.1), sin(a0 + 4.1));
        float k = max(dot(l, n1), max(dot(l, n2), dot(l, n3)));
        m = 1.0 - smoothstep(0.62, 0.7, k);
        vec4 t = texture(uTex, vSrc);
        cov = clamp(t.a * 1.4, 0.0, 1.0);
        col = mix(t.a > 0.01 ? t.rgb / t.a : vCol, vCol, 0.5);
        col += vec3(1.0) * smoothstep(0.5, 0.68, k) * 0.6;
    } else if (vShape == 4) {
        vec4 t = texture(uTex, vSrc);
        cov = clamp(t.a * 1.6, 0.0, 1.0);
        vec3 src = t.a > 0.01 ? t.rgb / t.a : vCol;
        col = mix(src, vCol, 0.55) ;
        m = smoothstep(1.0, 0.85, max(abs(l.x), abs(l.y)));
    } else if (vShape == 5) {
        m = step(max(abs(l.x), abs(l.y)), 0.9);
    } else {
        m = smoothstep(1.0, 0.55, max(abs(l.x), abs(l.y)));
    }
    float a = m * vA * cov;
    if (a < 0.002 && m * vA * dot(vGlow, vec3(1.0)) < 0.002) discard;
    fragColor = vec4(col * a + vGlow * m * vA, a);
}
