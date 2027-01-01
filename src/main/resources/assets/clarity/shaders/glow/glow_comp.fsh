#version 330 core
in vec2 uv;
out vec4 outColor;

uniform sampler2D Mask;
uniform sampler2D Glow;
uniform vec2  texel;
uniform float pxScale;
uniform float intensity;
uniform float fill;
uniform float outline;

float hash12(vec2 p) { vec3 p3 = fract(vec3(p.xyx) * 0.1031); p3 += dot(p3, p3.yzx + 33.33); return fract((p3.x + p3.y) * p3.z); }

float cov(vec2 p) { return texture(Mask, p).a; }

float edgeRing(float radiusPx) {
    float e = 0.0;
    for (int i = 0; i < 8; i++) {
        float a = float(i) * 0.7853982 + 0.3927;
        e += step(cov(uv + vec2(cos(a), sin(a)) * texel * radiusPx), 0.004);
    }
    return e * 0.125;
}

float outerGlow(float a) {
    float x = clamp(a * 2.0, 0.0, 1.0);
    return 0.50 * x * x * x + 0.32 * pow(x, 1.4) + 0.30 * pow(x, 0.7) * smoothstep(0.0, 0.5, x);
}

vec4 glowOut(vec3 c, float a) {
    float s = clamp(a * 4.0, 0.0, 1.0);
    c += (vec3(1.0) - clamp(c, 0.0, 1.0)) * pow(s, 5.0) * 0.5;
    a *= 0.4;
    float d = (hash12(gl_FragCoord.xy) - 0.5) * 0.9 / 255.0;
    return vec4(max(c + d, 0.0), max(a + d, 0.0));
}

vec3 tone(vec3 c) {
    float mx = max(max(c.r, c.g), c.b);
    return mx > 1e-3 ? c / mx * min(1.0, mx * 1.6 + 0.2) : vec3(1.0);
}

void main() {
    vec4 mk = texture(Mask, uv);
    float m = mk.a;
    vec4 g = textureLod(Glow, uv, 0.0);
    if (m < 0.004 && g.a < 0.002) discard;
    if (m > 0.004) {
        vec3 pc = tone(mk.rgb);
        float edge = edgeRing(1.6 * pxScale);
        float rim = smoothstep(0.0, 0.25, edge) * outline;
        float inner = (1.0 - smoothstep(0.5 * m, 0.95 * m, g.a)) * 0.35;
        float a = clamp(fill * (0.7 + inner) + rim, 0.0, 1.0) * m;
        outColor = vec4(pc * a, a);
    } else {
        vec3 pc = tone(g.rgb / max(g.a, 1e-4));
        float s = outerGlow(g.a) * intensity;
        outColor = glowOut(pc * s, clamp(s * 0.25, 0.0, 1.0));
    }
}
