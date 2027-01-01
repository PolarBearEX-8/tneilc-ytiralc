#version 330 core
in vec2 vUV;
in vec4 vColor;
in vec2 vAux;
out vec4 fragColor;

uniform float uTime;
uniform int   uStyle;
uniform float uOpacity;
uniform float uFade;
uniform float uFlow;

void main() {
    int kind = int(vAux.x + 0.5);
    vec3 c = vColor.rgb;
    float a = vColor.a * uOpacity;

    if (kind == 0) {
        float t = clamp(vUV.x, 0.0, 1.0), y = vUV.y, d = vAux.y;
        float fade = mix(1.0, 1.0 - t * 0.92, uFade) * smoothstep(0.0, 0.015, t);
        float core = exp(-y * y * 30.0), glow = exp(-y * y * 3.2);
        vec3 hot = mix(c, vec3(1.0), 0.55);
        if (uStyle == 1) {
            float l = smoothstep(0.42, 0.28, abs(y));
            fragColor = vec4(c * l, l) * a * fade;
            return;
        }
        float k = 1.0;
        vec3 col;
        if (uStyle == 2) {
            float s = fract(d * 1.1 - uTime * uFlow * 2.2);
            k = smoothstep(0.0, 0.08, s) * smoothstep(0.62, 0.52, s);
            col = hot * core * 1.2 * k + c * glow * (0.12 + 0.35 * k);
        } else if (uStyle == 3) {
            float s = fract(d * 1.6 - uTime * uFlow * 2.0) - 0.5;
            float r = length(vec2(s * 2.4, y * 1.25));
            k = smoothstep(0.75, 0.45, r);
            col = hot * k * 1.3 + c * glow * 0.1;
        } else if (uStyle == 4) {
            float pulse = pow(0.5 + 0.5 * sin(d * 1.3 - uTime * uFlow * 7.0), 10.0);
            col = hot * core * (0.7 + 1.6 * pulse) + c * glow * (0.3 + 0.7 * pulse);
        } else {
            col = hot * core * 1.1 + c * glow * 0.42;
        }
        fragColor = vec4(col * a * fade, 0.0);
        return;
    }

    float r = length(vUV);
    if (kind == 1) {
        float seed = vAux.y;
        float ring = smoothstep(0.1, 0.0, abs(r - 0.62 - 0.05 * sin(uTime * 6.0 + seed)));
        float ripple = fract(uTime * 0.9 + seed);
        float wave = smoothstep(0.07, 0.0, abs(r - ripple)) * (1.0 - ripple);
        float centre = smoothstep(0.32, 0.0, r);
        float fill = smoothstep(1.0, 0.0, r) * 0.18;
        float ang = atan(vUV.y, vUV.x);
        float ticks = smoothstep(0.5, 1.0, cos(ang * 4.0)) * smoothstep(0.75, 0.85, r) * smoothstep(1.0, 0.9, r);
        vec3 col = mix(c, vec3(1.0), 0.45) * (ring * 1.3 + centre * 1.1 + ticks * 0.9) + c * (fill + wave * 0.9);
        fragColor = vec4(col * a * smoothstep(1.0, 0.94, r), 0.0);
        return;
    }
    if (kind == 2) {
        float ang = atan(vUV.y, vUV.x);
        float dash = smoothstep(0.35, 0.5, fract(ang / 6.2831853 * 28.0 + uTime * 0.25));
        float rim = smoothstep(0.035, 0.0, abs(r - 0.965)) * (0.45 + 0.55 * dash);
        float fill = smoothstep(1.0, 0.0, r) * 0.09 * (0.8 + 0.2 * sin(uTime * 3.0));
        fragColor = vec4(c * (rim * 1.4 + fill) * a * step(r, 1.0), 0.0);
        return;
    }
    float dm = abs(vUV.x) + abs(vUV.y);
    float k = smoothstep(1.0, 0.55, dm);
    fragColor = vec4(mix(c, vec3(1.0), 0.6) * k * a, 0.0);
}
