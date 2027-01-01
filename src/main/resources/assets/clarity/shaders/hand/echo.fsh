#version 330 core
in vec2 uv;
out vec4 outColor;

uniform sampler2D DepthTexture;
uniform sampler2D Snap;
uniform sampler2D Halo;
uniform vec3  tint;
uniform float tintAmount;
uniform float opacity;
uniform float glow;

vec4 cubic(sampler2D t, vec2 p) {
    vec2 s = vec2(textureSize(t, 0)), q = p * s - 0.5, f = fract(q), b = q - f;
    vec2 f2 = f * f, f3 = f2 * f;
    vec2 w0 = (1.0 - f) * (1.0 - f) * (1.0 - f) / 6.0, w1 = (4.0 - 6.0 * f2 + 3.0 * f3) / 6.0;
    vec2 w2 = (1.0 + 3.0 * f + 3.0 * f2 - 3.0 * f3) / 6.0, w3 = f3 / 6.0;
    vec2 g0 = w0 + w1, g1 = w2 + w3;
    vec2 h0 = (b + w1 / g0 - 0.5) / s, h1 = (b + w3 / g1 + 1.5) / s;
    return g0.y * (g0.x * texture(t, vec2(h0.x, h0.y)) + g1.x * texture(t, vec2(h1.x, h0.y)))
         + g1.y * (g0.x * texture(t, vec2(h0.x, h1.y)) + g1.x * texture(t, vec2(h1.x, h1.y)));
}

void main() {
    if ((1.0 - texture(DepthTexture, uv).r) < 0.99) discard;
    vec4 c = texture(Snap, uv);
    float halo = glow > 0.01 ? cubic(Halo, uv).a * glow * (1.0 - c.a) : 0.0;
    float a = c.a + halo * 0.75;
    if (a * opacity < 0.002) discard;
    vec3 rgb = c.rgb / max(c.a, 1e-3);
    float lum = dot(rgb, vec3(0.30, 0.59, 0.11));
    rgb = mix(rgb, tint * (0.35 + 1.15 * lum), tintAmount);
    rgb = mix(tint, rgb, c.a / max(a, 1e-3));
    float n = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715)))) - 0.5;
    outColor = vec4(clamp(rgb, 0.0, 1.0), clamp(a * opacity + n / 255.0, 0.0, 1.0));
}
