#version 330 core
in vec2 vUv;
in vec3 vNormal;
in vec3 vPos;
out vec4 outColor;

uniform sampler2D Skin;
uniform float uLight;
uniform float uEnergy;
uniform float uTime;
uniform vec3  uC1;
uniform float uRim;
uniform float uFade;

float hash21(vec2 p) { vec3 p3 = fract(vec3(p.xyx) * 0.1031); p3 += dot(p3, p3.yzx + 33.33); return fract((p3.x + p3.y) * p3.z); }

void main() {
    vec4 s = texture(Skin, vUv);
    if (s.a < 0.1) discard;
    float cell = hash21(floor(vUv * 64.0));
    if (cell > uFade * 1.15) discard;

    vec3 n = normalize(vNormal);
    vec3 L = normalize(vec3(0.35, 1.0, 0.55));
    float diff = max(dot(n, L), 0.0);
    float shade = 0.62 + 0.38 * diff + 0.08 * n.y;
    float light = mix(0.22, 1.0, uLight);
    vec3 base = s.rgb * shade * light;

    float mx = max(max(s.r, s.g), s.b), mn = min(min(s.r, s.g), s.b);
    float sat = mx > 0.0 ? (mx - mn) / mx : 0.0;
    float emis = smoothstep(0.55, 0.85, mx) * smoothstep(0.35, 0.7, sat);
    float pulse = 0.75 + 0.25 * sin(uTime * 3.0);
    vec3 glow = s.rgb * emis * (0.9 + 1.6 * uEnergy) * pulse;

    vec3 V = normalize(-vPos);
    float rim = pow(1.0 - max(dot(n, V), 0.0), 3.0) * uRim;
    float scan = smoothstep(0.985, 1.0, sin(vPos.y * 9.0 - uTime * 2.4)) * 0.18 * uRim;

    vec3 col = max(base, s.rgb * emis) + glow + uC1 * (rim + scan);
    float edge = smoothstep(uFade * 1.15 - 0.12, uFade * 1.15, cell) * step(uFade, 0.999);
    col += uC1 * edge * 2.0;
    outColor = vec4(col, 1.0);
}
