#version 330 core
// One thread: brightest near the head, fading down the tail, soft across.
in vec2 vLocal;
flat in vec3 vCol;
flat in float vA;
out vec4 fragColor;

// Light on its way to nothing. sRGB lifts faint light a lot, so without this the last sliver of a glow ends in a visible line.
vec3 fade(vec3 c) { float m = max(c.r, max(c.g, c.b)); return pow(max(c, vec3(0.0)), vec3(1.0 / 2.2)) * (m / (m + 0.010)); }

void main() {
    if (vA < 0.002) discard;
    float across = exp(-vLocal.y * vLocal.y * 3.2) * smoothstep(1.0, 0.6, abs(vLocal.y));
    float along = smoothstep(-1.0, 0.75, vLocal.x) * smoothstep(1.0, 0.80, vLocal.x);
    fragColor = vec4(fade(vCol * across * along * vA), 0.0);
}
