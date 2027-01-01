#version 330 core
in vec2 vUV;
in vec4 vData;
out vec4 fragColor;

uniform int   uStyle;
uniform vec3  uColor1, uColor2;
uniform int   uNatural;

float sat(float x) { return clamp(x, 0.0, 1.0); }
float glow(float r, float core) { float w = max(1.0 - r, 0.0); return w * w * w / (1.0 + r * r / (core * core)); }
vec3 heat(float k) {
    k = sat(k);
    return mix(mix(vec3(0.55, 0.06, 0.02), vec3(1.0, 0.42, 0.08), smoothstep(0.0, 0.45, k)), vec3(1.0, 0.95, 0.80), smoothstep(0.55, 1.0, k));
}
float hash11(float p) { p = fract(p * 0.1031); p *= p + 33.33; p *= p + p; return fract(p); }

void main() {
    vec2 uv = vUV;
    float seed = vData.x, t = vData.y, s2 = vData.z, kind = vData.w;
    float r = length(uv);
    vec3 col = vec3(0.0);
    float a = 0.0;
    vec3 c1 = uColor1, c2 = uColor2;

    if (uStyle == 0) {
        float across = exp(-uv.x * uv.x * 7.0);
        float along = smoothstep(-1.0, 0.6, uv.y) * smoothstep(1.0, 0.75, uv.y);
        float temp = 1.05 - t * 1.25 + seed * 0.2;
        vec3 hc = uNatural == 1 ? heat(temp) : mix(c1, vec3(1.0), sat(temp - 0.4));
        col = hc * across * along * (1.0 - t * t) * 2.2;
    } else if (uStyle == 1) {
        float fl = 0.7 + 0.3 * sin(t * 40.0 + seed * 30.0) * sin(t * 23.0 + s2 * 17.0);
        vec3 ec = uNatural == 1 ? heat(0.75 - t * 0.5 + s2 * 0.2) : mix(c1, c2, s2);
        float fade = smoothstep(0.0, 0.12, t) * (1.0 - t);
        col = (ec * glow(r, 0.22) * 1.3 + vec3(1.0, 0.9, 0.75) * glow(r, 0.06) * 0.5) * fl * fade;
    } else if (uStyle == 2) {
        vec2 p = uv;
        float d = max(abs(p.x) * 1.9 + p.y * 0.62 - 0.78, -p.y - 0.92);
        float m = smoothstep(0.04, -0.04, d);
        if (m <= 0.0) discard;
        float phase = fract(kind) * 6.2831853;
        float facet = p.x + p.y * 0.3 > 0.0 ? 1.0 : 0.0;
        float glint = pow(abs(cos(phase + facet * 1.4)), 10.0);
        float edge = smoothstep(-0.12, 0.0, d);
        vec3 gc = uNatural == 1 ? vec3(0.78, 0.92, 1.0) : mix(c1, c2, s2);
        float fade = 1.0 - smoothstep(0.65, 1.0, t);
        col = (gc * 0.18 + gc * glint * 1.1 + vec3(1.0) * edge * (0.25 + 0.6 * glint)) * m * fade;
        a = m * fade * 0.35;
    } else if (uStyle == 3) {
        float w = mix(0.35, 1.0, smoothstep(-1.0, 0.7, uv.y));
        float d = length(vec2(uv.x / w, max(uv.y - 0.55, 0.0) * 2.2)) - 1.0;
        float m = smoothstep(0.08, -0.08, d) * smoothstep(-1.0, -0.6, uv.y);
        if (m <= 0.0) discard;
        vec3 bc = uNatural == 1 ? vec3(0.32, 0.01, 0.02) : c1;
        float hl = exp(-((uv.x + 0.35) * (uv.x + 0.35) * 8.0 + (uv.y - 0.6) * (uv.y - 0.6) * 10.0));
        float fade = 1.0 - smoothstep(0.7, 1.0, t);
        col = (bc * (0.75 + 0.25 * uv.y) + vec3(1.0, 0.75, 0.75) * hl * 0.45) * m * fade;
        a = m * fade;
    } else if (uStyle == 4) {
        float across = exp(-uv.x * uv.x * 4.0);
        float along = smoothstep(-1.0, 0.5, uv.y) * smoothstep(1.0, 0.6, uv.y);
        vec3 mc = uNatural == 1 ? mix(vec3(0.55, 0.45, 1.0), vec3(0.45, 0.95, 1.0), s2) : mix(c1, c2, s2);
        float tw = 0.65 + 0.35 * sin(t * 30.0 + seed * 40.0);
        float fade = smoothstep(0.0, 0.1, t) * (1.0 - t);
        col = (mc * across * along * 1.2 + vec3(1.0) * exp(-(uv.x * uv.x + (uv.y - 0.8) * (uv.y - 0.8)) * 12.0) * 0.6) * tw * fade;
    } else {
        vec3 nc = uNatural == 1 ? vec3(1.0, 0.86, 0.55) : c1;
        vec3 nc2 = uNatural == 1 ? vec3(1.0, 0.45, 0.15) : c2;
        if (kind > 1.5) {
            col = mix(vec3(1.0), nc, 0.3) * glow(r, 0.18) * 2.2 * (1.0 - smoothstep(0.0, 0.25, t));
        } else if (kind > 0.5) {
            float d = abs(r - 0.82);
            float fade = (1.0 - t) * (1.0 - t);
            col = (mix(vec3(1.0), nc, 0.35 + 0.5 * t) * glow(d / 0.18, 0.12) * 1.6 + nc2 * glow(d / 0.6, 0.35) * 0.25) * fade;
        } else {
            float across = exp(-uv.x * uv.x * 7.0);
            float along = smoothstep(-1.0, 0.6, uv.y) * smoothstep(1.0, 0.8, uv.y);
            col = mix(vec3(1.0), nc, t) * across * along * 1.8 * (1.0 - t);
        }
    }
    fragColor = vec4(col, a);
}
