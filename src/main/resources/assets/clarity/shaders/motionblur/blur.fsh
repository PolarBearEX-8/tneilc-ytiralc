#version 330 core

uniform sampler2D uScene;
uniform mat3  uDelta;
uniform vec2  uFocal;
uniform float uScale;
uniform float uMaxLen;
uniform vec2  uSize;
uniform int   uSamples;

in vec2 uv;
out vec4 fragColor;

float ign(vec2 p) {
    return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715))));
}

void main() {
    vec2 ndc = uv * 2.0 - 1.0;
    vec3 p = uDelta * vec3(ndc / uFocal, -1.0);
    if (p.z > -1e-3) { fragColor = texture(uScene, uv); return; }
    vec2 prev = p.xy * uFocal / -p.z;

    vec2 vel = (ndc - prev) * (0.5 * uScale);
    float len = length(vel);
    if (len > uMaxLen) { vel *= uMaxLen / len; len = uMaxLen; }
    float px = len * max(uSize.x, uSize.y);
    if (px < 1.0) { fragColor = texture(uScene, uv); return; }

    int n = int(clamp(ceil(px / 2.5), 3.0, float(uSamples)));
    float inv = 1.0 / float(n);
    float j = ign(gl_FragCoord.xy) - 0.5;
    vec3 acc = vec3(0.0);
    float wsum = 0.0;
    for (int i = 0; i < 32; i++) {
        if (i >= n) break;
        float t = (float(i) + 0.5 + j) * inv - 0.5;
        float w = 1.0 - abs(t) * 0.6;
        acc += texture(uScene, uv + vel * t).rgb * w;
        wsum += w;
    }
    fragColor = vec4(acc / wsum, texture(uScene, uv).a);
}
