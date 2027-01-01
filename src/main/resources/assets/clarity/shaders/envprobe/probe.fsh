#version 330 core
in vec2 uv;
out vec4 fragColor;

uniform sampler2D uPrev;
uniform sampler2D uScene;
uniform mat4 uVP;
uniform float uK, uDecay, uLod;

vec3 octDir(vec2 t) {
    vec2 p = t * 2.0 - 1.0;
    vec3 d = vec3(p.x, 1.0 - abs(p.x) - abs(p.y), p.y);
    float f = max(-d.y, 0.0);
    d.x += d.x >= 0.0 ? -f : f;
    d.z += d.z >= 0.0 ? -f : f;
    return normalize(d);
}

void main() {
    vec4 prev = texelFetch(uPrev, ivec2(gl_FragCoord.xy), 0) * uDecay;
    vec4 c = uVP * vec4(octDir(uv), 0.0);
    float w = 0.0;
    vec3 s = vec3(0.0);
    if (c.w > 1e-4) {
        vec2 ndc = c.xy / c.w;
        vec2 e = 1.0 - abs(ndc);
        w = smoothstep(0.0, 0.25, min(e.x, e.y));
        if (w > 0.0) s = textureLod(uScene, ndc * 0.5 + 0.5, uLod).rgb;
    }
    fragColor = mix(prev, vec4(s, 1.0), uK * w);
}
