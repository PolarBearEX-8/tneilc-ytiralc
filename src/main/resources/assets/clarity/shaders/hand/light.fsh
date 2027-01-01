#version 330 core
// LIGHT HANDS: 0 = Lumen, 1 = Filament, 2 = Eclipse.
// uPass 0 writes the light alone into a small target. It gets blurred twice (tight and wide), then uPass 1 puts it together.
in vec2 uv;
out vec4 outColor;

uniform int uPass, uMode;
uniform sampler2D ColorTexture;        // the frame, hand included
uniform sampler2D DepthTexture;
uniform sampler2D Height;              // blurred hand mask
uniform sampler2D Tight, Wide;         // the light, blurred
uniform mat4  uInvProj;
uniform vec2  texel, heightTexel;
uniform float time, uAspect;
uniform vec3  uColor1, uColor2;        // linear
uniform float uStrength, uDetail, uGlow, uFlow;

vec3 lin(vec3 c) { return pow(max(c, vec3(0.0)), vec3(2.2)); }
vec3 srgb(vec3 c) { return pow(max(c, vec3(0.0)), vec3(1.0 / 2.2)); }
float luma(vec3 c) { return dot(c, vec3(0.2126, 0.7152, 0.0722)); }
float hash12(vec2 p) { vec3 p3 = fract(vec3(p.xyx) * 0.1031); p3 += dot(p3, p3.yzx + 33.33); return fract((p3.x + p3.y) * p3.z); }
float hash13(vec3 p3) { p3 = fract(p3 * 0.1031); p3 += dot(p3, p3.zyx + 31.32); return fract((p3.x + p3.y) * p3.z); }
float vnoise3(vec3 p) {
    vec3 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    float a = mix(mix(hash13(i), hash13(i + vec3(1, 0, 0)), f.x), mix(hash13(i + vec3(0, 1, 0)), hash13(i + vec3(1, 1, 0)), f.x), f.y);
    float b = mix(mix(hash13(i + vec3(0, 0, 1)), hash13(i + vec3(1, 0, 1)), f.x), mix(hash13(i + vec3(0, 1, 1)), hash13(i + vec3(1, 1, 1)), f.x), f.y);
    return mix(a, b, f.z);
}
float depthAt(vec2 p) { return (1.0 - textureLod(DepthTexture, p, 0.0).r); }
vec3 posAt(vec2 p, float d) { vec4 h = uInvProj * vec4(p * 2.0 - 1.0, d * 2.0 - 1.0, 1.0); return h.xyz / h.w; }
vec3 shoulder(vec3 c) { vec3 x = max(c - 0.6, 0.0); return min(c, vec3(0.6)) + x / (1.0 + x * 2.5); }

// Light on its way to nothing. sRGB lifts faint light a lot, so without this the last sliver of a glow ends in a visible line.
vec3 fade(vec3 c) { float m = max(c.r, max(c.g, c.b)); return pow(max(c, vec3(0.0)), vec3(1.0 / 2.2)) * (m / (m + 0.012)); }

vec3 hot() { return mix(uColor1, vec3(1.0), 0.72); }

// The light the item gives off at one of its own pixels.
vec3 emission(vec2 p, float d) {
    vec3 P = posAt(p, d) * 9.0;
    float h = clamp((textureLod(Height, p, 0.0).a - 0.5) * 2.0, 0.0, 1.0), rim = 1.0 - sqrt(h * (2.0 - h));
    float t = time * uFlow;
    if (uMode == 0) {
        // molten light behind frosted glass: the whole item glows, with slow folds of brighter light sliding through it
        vec3 q = P * 0.80 + vec3(t * 0.10, -t * 0.34, t * 0.14);
        float w = vnoise3(P * 0.55 + t * 0.10), n = vnoise3(q + 2.2 * w), m = vnoise3(q * 2.3 + 3.0 * n - t * 0.12);
        float fold = pow(1.0 - abs(2.0 * n - 1.0), 3.0), core = smoothstep(0.0, 0.85, h);
        float l = 0.20 + 0.85 * fold * (0.55 + 0.75 * m);
        vec3 c = mix(uColor2, uColor1, clamp(0.35 + l, 0.0, 1.0)) * l * (0.55 + 0.45 * core);
        c += hot() * pow(fold, 4.0) * smoothstep(0.30, 0.85, m) * core * 0.75;
        c += mix(uColor1, hot(), 0.4) * pow(rim, 2.0) * 0.55;
        return c;
    }
    if (uMode == 1) {
        // current: thin filaments that slide over the surface, with pulses running down them
        vec3 q = P * 0.85 + vec3(0.0, -t * 0.16, 0.0);
        vec3 w = vec3(vnoise3(q * 1.3 + t * 0.10), vnoise3(q * 1.3 + 7.7 - t * 0.08), vnoise3(q * 1.3 + 15.1));
        float a = 1.0 - abs(2.0 * vnoise3(q * 1.15 + w * 2.6) - 1.0), b = 1.0 - abs(2.0 * vnoise3(q * 2.5 + w * 3.4 + 5.0) - 1.0);
        float run = smoothstep(0.45, 0.95, vnoise3(q * 0.9 + vec3(t * 0.55, -t * 1.1, 0.0)));
        float l1 = pow(a, 26.0), l2 = pow(b, 34.0) * 0.45, halo = pow(a, 6.0) * 0.16;
        vec3 c = mix(uColor1, hot(), 0.35 + 0.5 * run) * (l1 * (0.55 + 2.6 * run) + l2 * (0.25 + 1.5 * run)) + mix(uColor2, uColor1, 0.5) * halo * (0.4 + run);
        c += uColor1 * pow(rim, 3.0) * 0.22;
        return c;
    }
    // eclipse: the item is a hole, and all the light comes from behind it, brighter where it breaks through
    float edge = smoothstep(0.30, 1.0, rim), a = vnoise3(P * 0.75 + vec3(t * 0.15, -t * 0.25, 0.0)), burst = smoothstep(0.52, 0.86, a);
    return mix(uColor1, hot(), 0.45 + 0.5 * burst) * edge * edge * (0.70 + 3.2 * burst);
}

void main() {
    float d = depthAt(uv);
    bool hand = d < 0.99;

    if (uPass == 0) {
        vec4 s = vec4(0.0);
        for (int i = 0; i < 4; i++) {
            vec2 p = uv + vec2((i & 1) == 0 ? -1.0 : 1.0, (i & 2) == 0 ? -1.0 : 1.0) * texel;
            float e = depthAt(p);
            if (e < 0.99) s += vec4(emission(p, e), 1.0);
        }
        outColor = s * 0.25;
        return;
    }
    vec3 scene = textureLod(ColorTexture, uv, 0.0).rgb;
    vec3 tight = textureLod(Tight, uv, 0.0).rgb, wide = textureLod(Wide, uv, 0.0).rgb;
    vec3 col, light;
    if (hand) {
        vec3 tex = lin(scene);
        float keep = uMode == 0 ? 0.20 : uMode == 1 ? 0.13 : 0.035;
        vec3 e = emission(uv, d);
        float tl = 0.45 + 1.4 * sqrt(luma(tex));
        light = e * mix(1.0, tl, uDetail * (uMode == 0 ? 0.9 : 0.35)) + (tight * 0.30 + wide * 0.12) * (uMode == 2 ? 0.25 : 1.0);
        col = mix(tex, tex * keep + mix(uColor2, uColor1, 0.3) * 0.010, uStrength) + light * uStrength;
        outColor = vec4(srgb(shoulder(col)), 1.0);
        return;
    }
    // Outside: a close burn, a wide haze, and soft rays thrown off the outline.
    vec2 e = heightTexel * 3.0;
    vec2 g = vec2(luma(textureLod(Wide, uv + vec2(e.x, 0.0), 0.0).rgb) - luma(textureLod(Wide, uv - vec2(e.x, 0.0), 0.0).rgb),
                  luma(textureLod(Wide, uv + vec2(0.0, e.y), 0.0).rgb) - luma(textureLod(Wide, uv - vec2(0.0, e.y), 0.0).rgb));
    if (uMode == 2) g = vec2(textureLod(Wide, uv + vec2(e.x, 0.0), 0.0).a - textureLod(Wide, uv - vec2(e.x, 0.0), 0.0).a,
                             textureLod(Wide, uv + vec2(0.0, e.y), 0.0).a - textureLod(Wide, uv - vec2(0.0, e.y), 0.0).a);
    vec2 n = length(g) > 1e-7 ? g / length(g) : vec2(0.0);
    float ray = vnoise3(vec3(n * 3.4, time * 0.22 * uFlow)) * 0.65 + vnoise3(vec3(n * 9.0 + 4.0, time * 0.35 * uFlow)) * 0.35;
    if (uMode == 2) {
        // corona: long streamers that comb outward and drift, plus a clean ring hugging the outline
        vec2 q = vec2(uv.x * uAspect, uv.y);
        float reach = clamp(textureLod(Wide, uv, 0.0).a * 2.1, 0.0, 1.0), near = smoothstep(0.0, 1.0, reach);     // coverage, blurred: how close the item is
        float comb = vnoise3(vec3(n * 6.0 + q * 1.8, reach * 1.8 - time * 0.30 * uFlow)), fine = vnoise3(vec3(n * 17.0 + q * 4.0, reach * 2.6 - time * 0.45 * uFlow));
        float st = mix(0.42, smoothstep(0.30, 0.80, comb * 0.60 + fine * 0.40), smoothstep(0.02, 0.09, length(g)));    // no streamers where the outline pulls both ways
        vec3 tone = mix(uColor2, uColor1, smoothstep(0.05, 0.55, reach));
        light = tight * 1.0 + tone * near * (0.10 + 0.95 * st * (0.35 + reach)) * 0.85 + hot() * pow(reach, 4.0) * (0.35 + 0.8 * st);
    } else {
        ray = 0.45 + 1.25 * smoothstep(0.30, 0.78, ray);
        light = tight * 0.85 + wide * (uMode == 1 ? 1.15 : 0.95) * ray;
    }
    light *= uGlow * uStrength;
    vec3 add = fade(shoulder(light));
    if (max(add.r, max(add.g, add.b)) < 0.0012) discard;
    col = 1.0 - (1.0 - scene) * (1.0 - clamp(add, 0.0, 1.0));
    col += (hash12(gl_FragCoord.xy) - 0.5) / 255.0;
    outColor = vec4(col, 1.0);
}
