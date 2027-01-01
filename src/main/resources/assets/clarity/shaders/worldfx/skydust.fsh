#version 330 core
in vec2  vUv;
flat in float vSoft;
flat in float vAlpha;
out vec4 fragColor;
uniform vec3 uColor1;                  // linear

void main() {
    float r = length(vUv);
    if (r > 1.0 || vAlpha < 0.002) discard;
    float a = mix(exp(-r * r * 4.5), smoothstep(1.0, 0.86, r) * (0.70 + 0.45 * r * r), vSoft) * vAlpha;
    fragColor = vec4(pow(mix(uColor1, vec3(1.0), 0.40) * a * 0.85, vec3(1.0 / 2.2)), 0.0);   // alpha 0 = pure light
}
