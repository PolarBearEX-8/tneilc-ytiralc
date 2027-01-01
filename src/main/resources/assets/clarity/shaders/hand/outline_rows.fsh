#version 330 core
out vec4 outColor;

uniform sampler2D DepthTexture;
uniform int radius;

void main() {
    ivec2 p = ivec2(gl_FragCoord.xy);
    int maxX = textureSize(DepthTexture, 0).x - 1;
    float best = 1e4;
    for (int i = -radius; i <= radius; i++) {
        int x = p.x + i;
        if (x < 0 || x > maxX) continue;
        if ((1.0 - texelFetch(DepthTexture, ivec2(x, p.y), 0).r) < 0.99) best = min(best, abs(float(i)));
    }
    outColor = vec4(best, 0.0, 0.0, 1.0);
}
