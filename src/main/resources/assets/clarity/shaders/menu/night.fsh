#version 330 core
in vec3 vPos;
centroid in vec2 vTex;
in vec3 vColour;
in vec2 vLight;
flat in vec3 vNormal;
out vec4 fragColor;

uniform sampler2D uBlocks;
uniform sampler3D uLight;
uniform float uMoving;
uniform float uTime;
uniform vec4 uLens;
uniform vec3 uAccent;
uniform float uGrab;
uniform vec4 uFeet[32];
uniform int uFeetCount;

float curve(float l) { return l / (4.0 - 3.0 * l); }

vec3 lightmap(vec2 l) {
    float flick = 1.0 + 0.035 * sin(uTime * 5.3) * sin(uTime * 8.9 + 1.0);
    float b = curve(l.x) * 1.45 * flick, s = curve(l.y) * 0.24;
    vec3 c = vec3(b, b * ((b * 0.6 + 0.4) * 0.6 + 0.4), b * (b * b * 0.6 + 0.4)) + vec3(0.48, 0.48, 1.0) * s;
    c = clamp(mix(c, vec3(0.75), 0.04), 0.0, 1.0);
    vec3 r = 1.0 - c;
    return mix(c, 1.0 - r * r * r * r, 0.5);
}

void main() {
    vec4 tex = texture(uBlocks, vTex);
    if (tex.a < 0.5) discard;
    vec3 c = tex.rgb * vColour;
    vec3 n = vNormal, q = n * n;
    float len = dot(q, vec3(1.0));
    if (len > 0.01) c *= dot(q, vec3(0.6, n.y > 0.0 ? 1.0 : 0.5, 0.8)) / len;

    vec2 light = vLight;
    if (uMoving > 0.5) {
        vec3 at = vPos + vec3(0.5, 0.0, 0.5) + normalize(n + vec3(0.0001)) * 0.5;
        vec2 l = texture(uLight, (at + vec3(32.0, 0.0, 4.0)) / vec3(64.0, 16.0, 8.0)).rg;
        light = max(vec2(vLight.x, 0.0), l);
        c *= mix(0.78, 1.0, smoothstep(-0.1, 0.9, vPos.y + 0.5 * max(n.y, 0.0)));
    } else if (abs(vPos.z) < 2.2 && vPos.y < 0.9) {
        float dark = 0.0;
        for (int i = 0; i < uFeetCount; i++) {
            vec2 d = max(vec2(max(uFeet[i].x - vPos.x, vPos.x - uFeet[i].y), abs(vPos.z) - 0.5), 0.0);
            float gap = max(uFeet[i].z - vPos.y, 0.0);
            dark = max(dark, (1.0 - smoothstep(0.0, 0.6 + gap * 0.4, length(d))) * exp(-gap * 0.9));
        }
        c *= 1.0 - 0.36 * dark;
    }
    c *= lightmap(light);
    c += uAccent * uGrab * 0.10;

    float far = length(vPos - vec3(uLens.xy, uLens.z));
    float fog = smoothstep(34.0, 112.0, far);
    c = mix(c, vec3(0.045, 0.054, 0.098), fog * 0.92);
    fragColor = vec4(c, 1.0);
}
