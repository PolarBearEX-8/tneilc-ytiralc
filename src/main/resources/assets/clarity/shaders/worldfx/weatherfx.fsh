#version 330 core
in vec2 vUV;
in vec4 vData;
out vec4 fragColor;

uniform int   uKind;
uniform int   uShape;
uniform vec3  uColor, uColor2;
uniform float uOpacity, uLight;
uniform float uTime;

void main() {
    float state = vData.x, age = vData.y, fade = vData.z, seed = vData.w;
    vec2 p = vUV;
    float r = length(p);

    if (state > 2.5) {
        float core = exp(-p.x * p.x * 60.0);
        float glow = exp(-p.x * p.x * 4.0) * 0.35;
        float k = fade * (state > 3.5 ? 0.55 : 1.0) * (0.75 + 0.25 * seed);
        vec3 c = mix(uColor, vec3(1.0), 0.6) * (core * 2.4 + glow) * k;
        fragColor = vec4(c, 0.0);
        return;
    }

    if (state > 1.5) {
        float g = exp(-r * r * 7.0);
        float fl = 0.6 + 0.4 * sin(uTime * (9.0 + seed * 7.0) + seed * 40.0);
        vec3 c = mix(uColor2, vec3(1.0, 0.92, 0.6), exp(-r * r * 30.0)) * g * fl * 1.6 * fade;
        fragColor = vec4(c, 0.0);
        return;
    }

    float a = 0.0;
    vec3 col = uColor;
    if (uKind == 1) {
        float soft = exp(-r * r * 4.5);
        bool star = uShape == 1 || (uShape == 2 && seed > 0.6);
        if (star) {
            float ang = atan(p.y, p.x);
            float arms = pow(abs(cos(ang * 3.0)), 18.0);
            float st = smoothstep(1.0, 0.2, r) * (arms * 0.85 + exp(-r * r * 14.0));
            a = max(st, soft * 0.35);
        } else a = soft;
        col = mix(uColor, vec3(1.0), 0.3 * exp(-r * r * 12.0));
    } else if (uKind == 2) {
        a = smoothstep(1.0, 0.7, r);
        col = mix(uColor * 0.85, vec3(1.0), smoothstep(0.6, 0.0, length(p - vec2(-0.3, 0.35))));
    } else if (uKind == 3) {
        float across = exp(-p.x * p.x * 4.0);
        float along = smoothstep(1.0, 0.3, abs(p.y));
        a = across * along * 0.7;
        col = uColor * (0.85 + 0.3 * seed);
    } else {
        float ang = atan(p.y, p.x);
        float edge = 0.75 + 0.18 * sin(ang * 5.0 + seed * 20.0) + 0.08 * sin(ang * 11.0 + seed * 9.0);
        a = smoothstep(edge, edge - 0.25, r);
        col = uColor * (0.7 + 0.5 * seed);
    }
    if (state > 0.5) a *= (1.0 - age) * (1.0 - age) * 0.9;
    a *= uOpacity * fade;
    if (a < 0.003) discard;
    vec3 c = col * uLight;
    fragColor = vec4(c * a, a);
}
