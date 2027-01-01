#version 330 core
in vec3 vLocal;
in vec3 vN;
in vec3 vSize;
out vec4 fragColor;

uniform float uT;
uniform vec3  uColor;
uniform vec3  uCore;
uniform float uStrength;
uniform float uGrid;

float lineAA(float d, float widthPx) {
    float w = fwidth(d);
    return 1.0 - smoothstep(widthPx * w * 0.5, (widthPx * 0.5 + 1.0) * w, d);
}

void main() {
    vec3 n = normalize(vN);
    vec3 a = abs(n);
    vec2 uv = a.x > 0.5 ? vLocal.zy : (a.y > 0.5 ? vLocal.xz : vLocal.xy);
    vec2 sz = a.x > 0.5 ? vSize.zy : (a.y > 0.5 ? vSize.xz : vSize.xy);
    vec2 bu = uv * sz;
    float y = vLocal.y;

    float t = clamp(uT, 0.0, 1.0);
    float rise = clamp(t / 0.62, 0.0, 1.0);
    rise = 1.0 - pow(1.0 - rise, 2.2);
    float scan = mix(-0.08, 1.08, rise);
    float fade = 1.0 - smoothstep(0.55, 1.0, t);

    vec2 de = min(bu, sz - bu);
    float edge = lineAA(min(de.x, de.y), 2.0);
    float built = smoothstep(scan + 0.02, scan - 0.04, y);
    if (a.y > 0.5 && n.y > 0.0) built = smoothstep(0.92, 1.02, scan);
    if (a.y > 0.5 && n.y < 0.0) built = smoothstep(-0.02, 0.06, scan);

    float dy = (y - scan) / max(vSize.y, 0.25);
    float band = exp(-dy * dy * 160.0);
    float glow = exp(-dy * dy * 18.0) * 0.16;
    if (a.y > 0.5) { band = 0.0; glow *= 0.0; }

    float grid = 0.0;
    if (uGrid > 0.5) {
        vec2 g = abs(fract(uv * 16.0 * sz + 0.5) - 0.5) / 16.0;
        grid = lineAA(min(g.x, g.y), 1.0) * exp(-dy * dy * 40.0) * 0.22;
        if (a.y > 0.5) grid = 0.0;
    }

    vec3 col = uColor * (edge * built * 0.9 + glow + grid) + mix(uColor, uCore, 0.35) * band * 0.55;
    col *= fade * uStrength;
    if (max(col.r, max(col.g, col.b)) < 0.002) discard;
    fragColor = vec4(col, 0.0);
}
