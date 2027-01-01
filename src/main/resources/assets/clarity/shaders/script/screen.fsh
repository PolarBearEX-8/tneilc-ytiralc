in vec2 vUv;
out vec4 fragColor;
uniform sampler2D uDepth;
uniform mat4 uInvViewProj;
uniform vec3 uCamera;
uniform float uAmount;

vec3 worldAt(vec2 uv) {
    vec4 p = uInvViewProj * vec4(uv * 2.0 - 1.0, (1.0 - textureLod(uDepth, uv, 0.0).r) * 2.0 - 1.0, 1.0);
    return p.xyz / p.w;
}
bool skyAt(vec2 uv) { return textureLod(uDepth, uv, 0.0).r <= 0.000001; }
float distanceAt(vec2 uv) { return skyAt(uv) ? 100000.0 : length(worldAt(uv)); }

//@CODE

void main() {
    vec3 was = texture(uScene, vUv).rgb;
    fragColor = vec4(clamp(mix(was, screen(vUv), uAmount), 0.0, 1.0), 1.0);
}
