#version 330 core
in vec2 uv;
out vec4 outColor;

uniform sampler2D uBgA;
uniform sampler2D uBgB;
uniform float uMix;
uniform vec2  uShift;
uniform float uInvSpan;
uniform vec2  uRes;
uniform float uTime;
uniform float uGrain;
uniform float uFade;
uniform vec3  uSpot;
uniform vec3  uTint;
uniform vec3  uTint2;

void main() {
    vec2 b = (uv - 0.5) * uInvSpan + 0.5 + uShift;
    float v = mix(textureLod(uBgA, b, 0.0).r, textureLod(uBgB, b, 0.0).r, uMix);

    float aspect = uRes.x / uRes.y;
    vec2 dv = (uv - vec2(0.5, 0.52)) * vec2(aspect * 0.8, 1.0);
    float d2 = dot(dv, dv);
    v *= mix(0.30, 1.0, clamp(1.45 - d2 * 1.25, 0.0, 1.0));
    v *= mix(0.40, 1.0, clamp(d2 * 4.2, 0.0, 1.0));

    vec2 sd = (uv - uSpot.xy) * vec2(aspect, 1.0);
    float s = 1.0 / (1.0 + dot(sd, sd) * 14.0);
    v *= 1.0 + uSpot.z * 1.4 * s * s;

    vec2 fc = gl_FragCoord.xy + fract(uTime * 7.31) * vec2(113.0, 271.0);
    vec3 p3 = fract(vec3(fc.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    float n = fract((p3.x + p3.y) * p3.z) - 0.5;
    v += n * (uGrain * (0.4 + v) + 1.0 / 255.0);

    float e = uFade * uFade * (3.0 - 2.0 * uFade);
    v = clamp(v, 0.0, 1.0);
    vec3 col = mix(uTint2 * 0.22, uTint, v);
    col += vec3(v * v * v * 0.18);
    outColor = vec4(clamp(col * e, 0.0, 1.0), 1.0);
}
