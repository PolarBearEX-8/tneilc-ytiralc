#version 330 core
in vec3 vN;
in vec3 vPos;
in float vS;
in vec3 vCol;
in vec2 vLight;
in float vVar;
out vec4 fragColor;

uniform vec3  uSun;
uniform float uDay;

float lm(float l) { return l / (4.0 - 3.0 * l); }

void main() {
    vec3 V = normalize(-vPos);
    vec3 N = normalize(vN);
    if (dot(N, V) < 0.0) N = -N;
    vec3 L = normalize(uSun);
    vec3 c = vCol * mix(0.55, 0.86, pow(vS, 0.75));
    c = mix(c, c * vec3(1.18, 1.06, 0.62), smoothstep(0.55, 1.0, vS) * smoothstep(0.72, 1.0, vVar));
    c *= mix(0.88, 1.08, fract(vVar * 7.31));
    float sky = lm(vLight.x) * mix(0.10, 1.0, uDay);
    vec3 amb = vec3(0.70, 0.76, 0.86) * sky * 0.92 + vec3(1.0, 0.82, 0.58) * lm(vLight.y) * 0.95;
    float sunVis = smoothstep(0.55, 1.0, vLight.x) * uDay * smoothstep(-0.05, 0.12, L.y);
    float ndl = dot(N, L);
    float through = pow(max(dot(-V, L), 0.0), 4.0) * (1.0 - abs(ndl)) * 0.55;
    vec3 sunC = vec3(1.0, 0.95, 0.86) * sunVis;
    vec3 col = c * (amb + sunC * (max(ndl, 0.0) * 0.55 + through));
    col += sunC * pow(max(dot(reflect(-V, N), L), 0.0), 24.0) * 0.06;
    col *= mix(0.78, 1.0, smoothstep(0.0, 0.35, vS));
    fragColor = vec4(col, 1.0);
}
