#version 330 core
in vec2 uv;
out vec4 outColor;
uniform sampler2D Mask;
uniform sampler2D Scene;
uniform sampler2D Depth;
uniform vec4 uRect;
uniform vec3 uTag;
uniform mat4 uInvViewProj;
uniform vec3 uCenter;
uniform float uRadius;
void main() {
    vec2 p = mix(uRect.xy, uRect.zw, uv);
    vec4 m = texture(Mask, p);
    float cov = m.a * step(distance(m.rgb, uTag), 0.035);
    if (uRadius > 0.0 && cov > 0.0) {
        float d = (1.0 - texture(Depth, p).r);
        vec4 w = uInvViewProj * vec4(p * 2.0 - 1.0, d * 2.0 - 1.0, 1.0);
        vec3 P = w.xyz / w.w;
        cov *= 1.0 - smoothstep(uRadius, uRadius * 1.15, distance(P, uCenter));
    }
    vec3 s = texture(Scene, p).rgb;
    outColor = vec4(s * cov, cov);
}
