#version 330 core
uniform sampler2D uScene;
uniform vec2 uFb;
uniform vec4 uRect;
uniform vec4 uShape;
uniform vec4 uTintA;
uniform vec3 uTintB;
uniform vec4 uSurface;
uniform float uHasScene;
uniform float uLight;
uniform float uSoft;
out vec4 fragColor;

float box(vec2 p, vec2 h, float r) {
    vec2 q = abs(p) - h + r;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

vec3 scene(vec2 px) { return texture(uScene, clamp(px / uFb, 0.001, 0.999)).rgb; }

void main() {
    vec2 p = gl_FragCoord.xy - uRect.xy, h = uRect.zw;
    float r = min(uShape.x, min(h.x, h.y)), px = uShape.w;
    float edge = box(p, h, r);
    if (edge > 1.5) discard;
    float inner = max(-edge, 0.0);
    vec2 e = vec2(1.0, 0.0);
    vec2 n = vec2(box(p + e.xy, h, r) - box(p - e.xy, h, r), box(p + e.yx, h, r) - box(p - e.yx, h, r));
    n /= max(length(n), 1e-4);
    float bevel = min(uShape.z, min(h.x, h.y) * 0.8);
    float k = clamp(1.0 - inner / bevel, 0.0, 1.0);
    float bend = 1.0 - sqrt(max(1.0 - k * k, 0.0));

    vec3 c;
    if (uHasScene > 0.5) {
        vec2 off = -n * bend * uShape.y;
        vec2 at = gl_FragCoord.xy - p * 0.018;
        c = vec3(scene(at + off * 0.90).r, scene(at + off).g, scene(at + off * 1.10).b);
        float l = dot(c, vec3(0.2126, 0.7152, 0.0722));
        c = max(mix(vec3(l), c, 1.45), 0.0);
        c *= mix(0.80, 1.0, uLight);
    } else {
        c = uSurface.rgb;
    }
    c = mix(c, uSurface.rgb, uSurface.a);

    vec2 g = p / max(h, vec2(1.0));
    float t = clamp(0.5 + 0.42 * g.x - 0.20 * g.y, 0.0, 1.0);
    vec3 tint = mix(uTintA.rgb, uTintB, t);
    c = mix(c, tint * (0.88 + 0.12 * g.y) + c * 0.14, uTintA.a);

    float top = max(dot(n, vec2(-0.42, 0.91)), 0.0), low = max(dot(n, vec2(0.42, -0.91)), 0.0);
    float line = smoothstep(1.9 * px, 0.5 * px, inner);
    c += line * (0.07 + 0.50 * top * top + 0.22 * low * low * low);
    c += pow(k, 3.0) * (0.07 * top + 0.035 * low);
    c += 0.030 * smoothstep(0.25, 1.0, g.y) * (1.0 - uLight);
    float d = fract(sin(dot(gl_FragCoord.xy, vec2(12.9898, 78.233))) * 43758.5453) - 0.5;
    fragColor = vec4(clamp(c + d / 255.0, 0.0, 1.0), mix(1.0, clamp(0.5 - edge, 0.0, 1.0), uSoft));
}
