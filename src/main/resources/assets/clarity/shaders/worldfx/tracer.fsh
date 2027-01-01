#version 330 core
uniform float uWidth;

flat in vec2 vA;
flat in vec2 vB;
flat in vec4 vCol;
out vec4 fragColor;

void main() {
    vec2 p = gl_FragCoord.xy;
    vec2 ab = vB - vA;
    float h = clamp(dot(p - vA, ab) / max(dot(ab, ab), 1e-6), 0.0, 1.0);
    float d = length(p - vA - ab * h);
    float r = max(uWidth * 0.5, 0.5);
    float cov = clamp(r + 0.5 - d, 0.0, 1.0);
    if (uWidth < 1.0) cov *= uWidth;
    float a = vCol.a * cov;
    if (a <= 0.0) discard;
    fragColor = vec4(vCol.rgb * a, a);
}
