#version 330 core
out vec4 outColor;

uniform sampler2D ColorTexture;
uniform sampler2D DepthTexture;
uniform sampler2D RowDistance;
uniform int   radius;
uniform float thickness;
uniform vec3  outlineColor;
uniform int   tint;
uniform vec3  tintColor;
uniform float tintAmount;

void main() {
    ivec2 p = ivec2(gl_FragCoord.xy);
    vec3 base = texelFetch(ColorTexture, p, 0).rgb;
    if ((1.0 - texelFetch(DepthTexture, p, 0).r) < 0.99) {
        if (tint == 0) discard;
        outColor = vec4(mix(base, tintColor, tintAmount), 1.0);
        return;
    }
    int maxY = textureSize(DepthTexture, 0).y - 1;
    float best = 1e8;
    for (int j = -radius; j <= radius; j++) {
        int y = p.y + j;
        if (y < 0 || y > maxY) continue;
        float dx = texelFetch(RowDistance, ivec2(p.x, y), 0).r;
        if (dx < 1e3) best = min(best, dx * dx + float(j * j));
    }
    if (best >= 1e8) discard;
    float a = clamp(thickness + 1.0 - sqrt(best), 0.0, 1.0);
    if (a <= 0.0) discard;
    outColor = vec4(mix(base, outlineColor, a), 1.0);
}
