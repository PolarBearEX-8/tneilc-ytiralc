#version 330 core
in vec2 vUV;
in vec4 vData;
out vec4 fragColor;

uniform vec3  uColor;
uniform float uOpacity, uLight;

void main() {
    float fade = vData.z;
    if (vData.x < 0.5) {
        float across = exp(-vUV.x * vUV.x * 5.0);
        float along = smoothstep(1.0, 0.55, abs(vUV.y)) * (0.55 + 0.45 * (vUV.y * 0.5 + 0.5));
        float a = across * along * uOpacity * fade * 0.55;
        vec3 c = mix(uColor, vec3(1.0), 0.35 * across) * uLight;
        fragColor = vec4(c * a, a);
        return;
    }
    float age = vData.y, seed = vData.w;
    if (vData.x > 1.5) {
        float r = length(vUV * vec2(1.0, 0.65));
        float bead = exp(-r * r * 5.0) * (1.0 - age);
        float a = bead * uOpacity * fade * 0.8;
        fragColor = vec4(mix(uColor, vec3(1.0), 0.6) * uLight * a, a);
        return;
    }
    float r = length(vUV);
    float R = 0.25 + age * 0.7;
    float ring = exp(-pow((r - R) / (0.035 + 0.06 * age), 2.0));
    float crown = 0.0;
    for (int i = 0; i < 6; i++) {
        float an = float(i) * 1.0472 + seed * 6.2831;
        vec2 dp = vec2(cos(an), sin(an)) * (0.2 + age * 0.85);
        crown += exp(-dot(vUV - dp, vUV - dp) * 260.0);
    }
    float k = (1.0 - age) * (1.0 - age);
    float a = (ring * 0.7 + crown * 0.9) * k * uOpacity * fade * 0.6;
    vec3 c = mix(uColor, vec3(1.0), 0.5) * uLight;
    fragColor = vec4(c * a, a);
}
