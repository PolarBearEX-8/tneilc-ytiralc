in vec2 vUv;
in vec4 vColor;
out vec4 fragColor;
uniform sampler2D uTex;
uniform int uShape;
uniform float uAdd;
void main() {
    vec4 c = vColor;
    vec2 p = vUv * 2.0 - 1.0;
    float r = length(p);
    if (uShape == 1) { float k = max(0.0, 1.0 - r); c.a *= k * k * (0.35 + 0.65 * k) + 0.9 * smoothstep(0.32, 0.0, r) * k; }
    else if (uShape == 2) { float w = max(fwidth(r), 1e-4); c.a *= 1.0 - smoothstep(1.0 - w * 1.5, 1.0, r); }
    else if (uShape == 3) c *= texture(uTex, vUv);
    if (c.a < 0.002) discard;
    fragColor = vec4(c.rgb * c.a, c.a * (1.0 - uAdd));
}
