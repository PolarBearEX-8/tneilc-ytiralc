#version 330 core
in vec2 uv;
out vec4 fragColor;

uniform sampler2D uLogo;
uniform sampler2D uSharp;
uniform sampler2D uGlyphs;
uniform vec2  uRes;
uniform vec3  uRect;
uniform vec2  uGrid;
uniform float uTime;
uniform float uReveal;
uniform float uMove;
uniform float uBack;
uniform vec3  uTint;

const float COUNT = 21.0;

float hash(vec2 p) { p = fract(p * vec2(123.34, 456.21)); p += dot(p, p + 45.32); return fract(p.x * p.y); }

float inside(vec2 q) { return step(0.0, q.x) * step(q.x, 1.0) * step(0.0, q.y) * step(q.y, 1.0); }

float glyph(vec2 f, float index, float lod) {
    float i = clamp(floor(index + 0.5), 0.0, COUNT - 1.0);
    vec2 g = clamp(f, 0.03, 0.97);
    return textureLod(uGlyphs, vec2((i + g.x) / COUNT, g.y), min(lod, 3.0)).a;
}

float height(vec2 q) { return textureLod(uSharp, q, 5.0).a * 0.6 + textureLod(uSharp, q, 4.0).a * 0.4; }

void main() {
    vec2 p = vec2(gl_FragCoord.x, uRes.y - gl_FragCoord.y);
    vec2 q = (p - uRect.xy) / uRect.z;
    vec2 cell = q * uGrid, id = floor(cell), f = cell - id;
    vec2 mid = (id + 0.5) / uGrid;

    float cover = textureLod(uSharp, mid, log2(512.0 / uGrid.y) - 0.5).a * inside(mid);
    float body = smoothstep(0.22, 0.62, cover);

    vec2 e = vec2(0.012, 0.0);
    vec2 slope = vec2(height(mid + e.xy) - height(mid - e.xy), height(mid + e.yx) - height(mid - e.yx));
    float lit = clamp(0.70 + dot(slope, vec2(0.75, 1.0)) * 1.15, 0.0, 1.0);
    float along = dot(mid, vec2(0.62, 0.78));
    float band = exp(-pow((along - fract(uTime * 0.45) * 2.0 + 0.3) * 7.0, 2.0));
    lit = clamp(lit + band * 0.35, 0.0, 1.0);

    float jitter = hash(id + 7.3);
    float front = uReveal * 1.35 - (along - 0.35) * 1.25 - jitter * 0.16;
    float on = smoothstep(0.0, 0.10, front);
    float edge = on * (1.0 - smoothstep(0.08, 0.34, front));

    float level = mix(7.0, COUNT - 1.0, lit) * mix(0.55, 1.0, body);
    float wild = 4.0 + floor(hash(id + floor(uTime * 24.0) * 0.37) * (COUNT - 5.0));
    float lod = log2(64.0 * uGrid.y / uRect.z);
    float ink = glyph(f, mix(level, wild, step(0.35, edge)), max(lod, 0.0));
    ink *= on * body * (0.74 + 0.5 * lit + 0.4 * edge);
    vec3 text = mix(vec3(1.0), uTint, clamp(edge * 0.8 + (1.0 - lit) * 0.25, 0.0, 1.0)) * min(ink, 1.0);

    float px = 256.0 / uRect.z;
    float soft = textureLod(uLogo, q, max(log2(px), 0.0)).a * inside(q);
    float sharp = textureLod(uSharp, q, max(log2(px) + 1.0, 0.0)).a * inside(q);
    float solid = mix(sharp, soft, smoothstep(0.40, 1.0, uMove));
    vec3 c = mix(text, vec3(solid), smoothstep(0.25, 0.97, uMove));
    fragColor = vec4(c, max(uBack, max(c.r, max(c.g, c.b))));
}
