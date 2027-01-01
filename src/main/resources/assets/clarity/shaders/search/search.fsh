#version 330 core
in vec3 vLocal;
flat in vec3 vN;
flat in vec3 vCol;
flat in int vMask;
in float vDist;
out vec4 fragColor;

uniform sampler2D uDepth;
uniform vec2  uScreen;
uniform float uFill;
uniform float uLine;
uniform float uGlow;
uniform float uThrough;
uniform float uTime;
uniform float uPulse;
uniform float uRange;

float lineAA(float d, float px) {
    float w = fwidth(d);
    return 1.0 - smoothstep(px * w * 0.5, (px * 0.5 + 1.0) * w, d);
}

int dirFace(int axis, float sgn) { return axis * 2 + (sgn > 0.0 ? 0 : 1); }

void main() {
    vec3 n = vN;
    int a = abs(n.x) > 0.5 ? 0 : (abs(n.y) > 0.5 ? 1 : 2);
    int b = (a + 1) % 3, c = (a + 2) % 3;
    vec2 uv = vec2(vLocal[b], vLocal[c]);
    float d = 1e3;
    if (((vMask >> dirFace(b, -1.0)) & 1) == 0) d = min(d, uv.x);
    if (((vMask >> dirFace(b,  1.0)) & 1) == 0) d = min(d, 1.0 - uv.x);
    if (((vMask >> dirFace(c, -1.0)) & 1) == 0) d = min(d, uv.y);
    if (((vMask >> dirFace(c,  1.0)) & 1) == 0) d = min(d, 1.0 - uv.y);

    float line = d < 1e2 ? lineAA(d, 1.8) : 0.0;
    float glow = d < 1e2 ? exp(-d * 9.0) : 0.0;

    float scene = (1.0 - texture(uDepth, gl_FragCoord.xy / uScreen).r);
    bool hidden = 1.0 - gl_FragCoord.z > scene + 1e-6;
    float vis = hidden ? uThrough : 1.0;
    if (vis <= 0.001) discard;

    float pulse = uPulse > 0.5 ? 0.8 + 0.2 * sin(uTime * 3.0) : 1.0;
    float fade = 1.0 - smoothstep(uRange * 0.75, uRange, vDist);
    float body = hidden ? 0.0 : uFill + glow * uGlow * 0.55;
    float alpha = (body + line * uLine) * vis * fade * pulse;
    if (alpha < 0.002) discard;
    vec3 col = vCol * (1.0 + line * 0.35);
    fragColor = vec4(col * alpha, alpha * 0.7);
}
