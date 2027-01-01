in vec2 uv;
out vec4 fragColor;

uniform sampler2D uHdr;
uniform sampler2D uBloom;
uniform sampler2D uExpo;
uniform vec2  uTexel;
uniform float uBloomK, uBloomNorm;
uniform float uExposure;
uniform float uContrast, uSat, uWarmth, uVignette, uSharpen, uNightVision;
uniform vec3  uShadowTint, uHighTint;
uniform int   uMood;
uniform float uTime, uRainK, uKeepColor, uDark;

float lum(vec3 c) { return dot(c, vec3(0.2126, 0.7152, 0.0722)); }
float h12(vec2 p) { vec3 p3 = fract(vec3(p.xyx) * 0.1031); p3 += dot(p3, p3.yzx + 33.33); return fract((p3.x + p3.y) * p3.z); }

vec3 acesFit(vec3 x) { return clamp(x * (2.51 * x + 0.03) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0); }
vec3 filmic(vec3 c) {
    c = max(c, 0.0);
    vec3 a = acesFit(c);
    float l = lum(c);
    vec3 b = c * (acesFit(vec3(l)).r / max(l, 1e-6));
    float over = max(b.r, max(b.g, b.b));
    if (over > 1.0) b = mix(b / over, vec3(1.0), clamp((over - 1.0) * 0.6, 0.0, 1.0));
    vec3 o = mix(a, b, 0.3);
    return mix(o * 12.92, 1.055 * pow(o, vec3(1.0 / 2.4)) - 0.055, step(0.0031308, o));
}

vec3 hdrAt(vec2 p) { return texture(uHdr, p).rgb; }

void main() {
    vec3 c = hdrAt(uv);
    if (uSharpen > 0.001) {
        vec3 n4 = hdrAt(uv + vec2(uTexel.x, 0.0)) + hdrAt(uv - vec2(uTexel.x, 0.0))
                + hdrAt(uv + vec2(0.0, uTexel.y)) + hdrAt(uv - vec2(0.0, uTexel.y));
        float lc = log2(lum(c) + 1e-3), la = log2(lum(n4) * 0.25 + 1e-3);
        c *= exp2(clamp(lc - la, -0.3, 0.3) * 0.55 * uSharpen);
    }
    vec3 bl = texture(uBloom, uv).rgb / max(uBloomNorm, 1.0);
    c = mix(c, bl, clamp(0.055 * uBloomK, 0.0, 0.5));

    c *= texelFetch(uExpo, ivec2(0), 0).r * uExposure * 1.25;
    vec3 wb = vec3(1.0 + 0.09 * uWarmth, 1.0 + 0.012 * uWarmth, 1.0 - 0.11 * uWarmth);
    c *= wb / lum(wb);
    float l0 = lum(c);
    float scot = (1.0 - smoothstep(0.004, 0.06, l0)) * uNightVision;
    c = mix(c, vec3(l0) * vec3(0.78, 0.92, 1.22), scot * 0.55);

    if (uMood == 1) c *= 1.0 + 2.4 * uDark;
    if (uMood == 2) {
        c *= 1.0 + 5.0 * uDark;
        float g = lum(c);
        g = 1.22 * g * g / (g + mix(0.17, 0.03, uDark));
        float keep = (1.0 - texture(uHdr, uv).a) * uKeepColor;
        vec3 own = max(mix(vec3(lum(c)), c, 0.94), 0.0) * 1.05;
        c = mix(vec3(g) * vec3(0.94, 0.97, 1.06), own, keep);
    }

    vec3 o = filmic(c);
    float ol = lum(o);
    o = mix(vec3(ol), o, uSat);
    o = clamp((o - 0.5) * uContrast + 0.5, 0.0, 1.0);
    if (uMood == 2 && uRainK > 0.001) {
        float rain = 0.0;
        for (int i = 0; i < 3; i++) {
            float k = float(i);
            vec2 r = uv * vec2(uTexel.y / uTexel.x, 1.0) * vec2(46.0 + k * 28.0, 3.2 + k * 1.6);
            r.x += r.y * 0.35;
            r.y += uTime * (9.0 + k * 4.0);
            vec2 id = floor(r), f = fract(r);
            float h = h12(id + k * 9.0);
            float len = 0.35 + 0.6 * fract(h * 17.0);
            rain += step(0.80, h) * smoothstep(0.41, 0.5, f.x) * smoothstep(0.59, 0.5, f.x) * smoothstep(0.0, 0.25, f.y) * smoothstep(len, len * 0.5, f.y) * (0.42 - 0.09 * k);
        }
        o += rain * uRainK * vec3(0.78, 0.87, 1.0) * (1.0 - o);
    }
    float hw = smoothstep(0.25, 0.85, ol);
    o *= mix(uShadowTint, uHighTint, hw);
    vec2 q = (uv - 0.5) * vec2(uTexel.y / uTexel.x, 1.0);
    float r2 = dot(q, q) * 1.9;
    o *= mix(1.0, 1.0 / ((1.0 + r2) * (1.0 + r2)), clamp(uVignette, 0.0, 2.0) * 0.5);
    vec2 fc = gl_FragCoord.xy;
    o += (h12(fc) + h12(fc + 37.17) - 1.0) / 255.0;
    fragColor = vec4(clamp(o, 0.0, 1.0), 1.0);
}
