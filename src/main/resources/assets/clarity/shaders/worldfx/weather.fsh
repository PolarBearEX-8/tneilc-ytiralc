#version 330 core
in vec2 vUV;
in vec4 vData;
out vec4 fragColor;

uniform int   uStyle;
uniform float uTime;
uniform vec3  uColor1, uColor2;
uniform int   uNatural;
uniform float uOpacity;

const float PI = 3.14159265, TAU = 6.2831853;
float hash11(float p) { p = fract(p * 0.1031); p *= p + 33.33; p *= p + p; return fract(p); }
vec3 hsv2rgb(vec3 c) { vec3 p = abs(fract(c.xxx + vec3(1.0, 2.0 / 3.0, 1.0 / 3.0)) * 6.0 - 3.0); return c.z * mix(vec3(1.0), clamp(p - 1.0, 0.0, 1.0), c.y); }
float aa(float d) { float w = fwidth(d) * 0.8 + 1e-4; return smoothstep(w, -w, d); }
float sdHeart(vec2 p) {
    p.y = -p.y * 1.1 + 0.55; p.x = abs(p.x) * 1.1;
    if (p.y + p.x > 1.0) return sqrt(dot(p - vec2(0.25, 0.75), p - vec2(0.25, 0.75))) - 0.3535534;
    return sqrt(min(dot(p - vec2(0.0, 1.0), p - vec2(0.0, 1.0)), dot(p - 0.5 * max(p.x + p.y, 0.0), p - 0.5 * max(p.x + p.y, 0.0)))) * sign(p.x - p.y);
}
float star4(vec2 uv, float sharp) { vec2 a = abs(uv); return max(exp(-a.x * sharp) * exp(-a.y * 2.5), exp(-a.y * sharp) * exp(-a.x * 2.5)); }

void main() {
    vec2 uv = vUV;
    float r = length(uv);
    float seed = vData.x, alpha = vData.y * uOpacity, s2 = vData.z;
    vec3 col; float a = 0.0;
    bool nat = uNatural == 1;

    if (uStyle == 0) {
        vec3 sc = nat ? vec3(0.95, 0.97, 1.0) : mix(uColor1, uColor2, s2);
        float ang = atan(uv.y, uv.x);
        float arms = pow(abs(cos(ang * 3.0)), 18.0) * smoothstep(0.9, 0.2, r) * 0.6;
        float f = exp(-r * r * 5.0) + arms;
        col = sc * f; a = f * 0.8;
    } else if (uStyle == 1) {
        vec3 rc = nat ? vec3(0.65, 0.75, 0.95) : uColor1;
        float f = (1.0 - uv.x * uv.x) * smoothstep(-1.0, 0.6, uv.y) * smoothstep(1.0, 0.7, uv.y);
        col = rc * f * 0.55; a = f * 0.25;
    } else if (uStyle == 2) {
        vec2 p = uv * vec2(1.6, 1.15);
        float d = length(p) - 1.0;
        d = max(d, -(length(uv - vec2(0.0, 1.05)) - 0.32));
        float m = aa(d);
        vec3 pc = nat ? mix(vec3(1.0, 0.72, 0.82), vec3(1.0, 0.9, 0.94), s2) : mix(uColor1, uColor2, s2);
        pc = mix(pc * 0.85, pc, smoothstep(-1.0, 0.6, uv.y)) + vec3(0.08) * (1.0 - r);
        col = pc * m; a = m * 0.95;
    } else if (uStyle == 3) {
        float fl = 0.6 + 0.4 * sin(uTime * (8.0 + 6.0 * seed) + seed * 40.0);
        vec3 ec = nat ? mix(vec3(1.0, 0.45, 0.1), vec3(1.0, 0.8, 0.3), s2) : mix(uColor1, uColor2, s2);
        float f = exp(-r * r * 9.0) * 2.2 + exp(-r * r * 2.0) * 0.6;
        col = ec * f * fl; a = 0.0;
    } else if (uStyle == 4) {
        float blink = pow(0.5 + 0.5 * sin(uTime * (1.2 + seed) + seed * 30.0), 6.0);
        vec3 fc = nat ? vec3(0.75, 1.0, 0.35) : uColor1;
        float f = exp(-r * r * 12.0) * 2.2 + exp(-r * r * 2.2) * 0.7;
        col = fc * f * (0.3 + 0.7 * blink); a = 0.0;
    } else if (uStyle == 5) {
        float tw = 0.6 + 0.4 * sin(uTime * (3.0 + 4.0 * seed) + seed * 50.0);
        vec3 stc = nat ? mix(vec3(1.0, 0.95, 0.8), vec3(0.7, 0.85, 1.0), s2) : mix(uColor1, uColor2, s2);
        float f = star4(uv, 8.0) * 2.0 + exp(-r * r * 14.0) * 1.2;
        col = stc * f * tw; a = 0.0;
    } else if (uStyle == 6) {
        vec2 p = uv * vec2(1.9, 1.0);
        float d = max(length(p - vec2(0.55, 0.0)), length(p + vec2(0.55, 0.0))) - 1.15;
        float m = aa(d);
        float rib = smoothstep(0.06, 0.0, abs(uv.x)) * step(abs(uv.y), 0.9);
        vec3 lc = nat ? mix(vec3(0.95, 0.45, 0.1), vec3(0.75, 0.2, 0.08), s2) : mix(uColor1, uColor2, s2);
        if (nat && s2 > 0.75) lc = vec3(0.95, 0.75, 0.15);
        lc *= 0.8 + 0.3 * smoothstep(-1.0, 1.0, uv.y + uv.x * 0.3);
        col = mix(lc, lc * 0.6, rib) * m; a = m * 0.95;
    } else if (uStyle == 8) {
        vec3 bc = nat ? hsv2rgb(vec3(fract(seed + uTime * 0.05 + uv.x * 0.2), 0.35, 1.0)) : mix(uColor1, uColor2, s2);
        float rim = smoothstep(0.08, 0.0, abs(r - 0.82)) * 0.9;
        float fill = smoothstep(0.85, 0.0, r) * 0.08;
        float hl = exp(-dot(uv - vec2(-0.32, 0.34), uv - vec2(-0.32, 0.34)) * 40.0);
        float m = step(r, 0.9);
        col = (bc * (rim + fill) + vec3(1.0) * hl) * m; a = (rim * 0.6 + fill) * m;
    } else if (uStyle == 9) {
        float hue = nat ? mix(0.30, 0.82, 0.5 + 0.5 * sin(uTime * 0.25 + seed * 6.28)) : 0.0;
        vec3 ac = nat ? hsv2rgb(vec3(hue, 0.75, 1.0)) : mix(uColor1, uColor2, 0.5 + 0.5 * sin(uTime * 0.6 + seed * 6.28));
        float f = exp(-r * r * 4.0) * 0.9 + exp(-r * r * 18.0) * 0.8;
        col = ac * f * (0.65 + 0.35 * sin(uTime * 1.5 + seed * 20.0)); a = 0.0;
    } else if (uStyle == 10) {
        vec3 gc = nat ? mix(vec3(1.0, 0.85, 0.65), mix(vec3(0.55, 0.65, 1.0), vec3(0.85, 0.5, 1.0), s2), seed) : mix(uColor1, uColor2, s2);
        float tw = 0.7 + 0.3 * sin(uTime * (2.0 + 3.0 * seed) + s2 * 40.0);
        float f = exp(-r * r * 20.0) * 2.0 + star4(uv, 14.0) * 0.6 * step(0.85, s2);
        col = gc * f * tw; a = 0.0;
    } else if (uStyle == 11) {
        float ang = atan(uv.y, uv.x);
        float k = floor(uTime * 14.0 + seed * 50.0);
        float arcs = 0.0;
        for (int i = 0; i < 3; i++) {
            float fi = float(i);
            float a0 = hash11(k * 1.7 + fi * 9.1 + seed * 31.0) * TAU;
            float wob = sin(r * 14.0 + k + fi * 2.0) * 0.35 * r;
            float dA = abs(mod(ang - a0 + wob + PI, TAU) - PI);
            arcs += smoothstep(0.12, 0.0, dA * r) * smoothstep(1.0, 0.2, r);
        }
        vec3 pc = nat ? mix(vec3(0.55, 0.75, 1.0), vec3(0.85, 0.55, 1.0), s2) : mix(uColor1, uColor2, s2);
        float fl = 0.5 + 0.5 * hash11(k + seed * 7.0);
        col = pc * (arcs * 1.4 + exp(-r * r * 22.0) * 2.0) * fl; a = 0.0;
    } else if (uStyle == 12) {
        float flap = 0.25 + 0.75 * abs(sin(uTime * (9.0 + 4.0 * seed) + seed * 30.0));
        vec2 p = vec2(abs(uv.x) / max(0.15, flap), uv.y);
        float up = length((p - vec2(0.48, 0.28)) * vec2(1.0, 1.25)) - 0.46;
        float lo = length((p - vec2(0.38, -0.36)) * vec2(1.15, 1.0)) - 0.32;
        float body = length(vec2(uv.x * 4.5, uv.y * 0.9)) - 0.75;
        float d = min(min(up, lo), body);
        float m = aa(d);
        vec3 wc = nat ? hsv2rgb(vec3(fract(seed * 3.7), 0.7, 1.0)) : mix(uColor1, uColor2, s2);
        float spot = smoothstep(0.12, 0.0, length(p - vec2(0.55, 0.32)) - 0.08);
        vec3 c = mix(wc, vec3(0.08), smoothstep(0.0, -0.05, body)) + vec3(1.0) * spot * 0.6;
        c *= 0.75 + 0.35 * smoothstep(-0.2, 0.6, p.x);
        col = c * m; a = m * 0.95;
    } else if (uStyle == 13) {
        float ang = atan(uv.y, uv.x);
        float rr = 0.7 + 0.18 * sin(ang * 5.0 + seed * 20.0) + 0.1 * sin(ang * 9.0 + s2 * 30.0);
        float d = r - rr;
        float m = aa(d);
        vec3 ash = mix(vec3(0.16), vec3(0.42), s2);
        float glow = step(0.7, seed) * smoothstep(0.25, 0.0, abs(d)) * (0.6 + 0.4 * sin(uTime * 6.0 + seed * 40.0));
        vec3 gc = nat ? vec3(1.0, 0.45, 0.12) : uColor1;
        if (!nat) ash = mix(ash, uColor2 * 0.5, 0.4);
        col = ash * m + gc * glow * 1.2; a = m * 0.9;
    } else if (uStyle == 14) {
        vec2 g = (uv * 0.5 + 0.5) * vec2(3.0, 5.0);
        vec2 cell = floor(g);
        float k = floor(uTime * (3.0 + 5.0 * seed));
        float on = step(0.45, hash11(cell.x * 7.0 + cell.y * 13.0 + k * 3.1 + seed * 91.0));
        vec2 f = fract(g);
        float px = step(0.12, f.x) * step(f.x, 0.88) * step(0.1, f.y) * step(f.y, 0.9);
        vec3 mc = nat ? mix(vec3(0.2, 1.0, 0.35), vec3(0.8, 1.0, 0.85), step(0.9, s2)) : mix(uColor1, uColor2, step(0.9, s2));
        float m = on * px * step(abs(uv.x), 1.0) * step(abs(uv.y), 1.0);
        col = mc * m * 1.4; a = m * 0.5;
    } else if (uStyle == 15) {
        vec2 p = abs(uv) * vec2(1.0, 0.72);
        float d = p.x + p.y - 0.78;
        float m = aa(d);
        float facet = step(uv.x, 0.0) * 0.25 + step(uv.y, 0.0) * 0.15;
        vec3 cc = nat ? hsv2rgb(vec3(fract(seed + uTime * 0.08 + uv.y * 0.3), 0.45, 1.0)) : mix(uColor1, uColor2, s2);
        float glint = pow(max(0.0, sin(uTime * 3.0 + seed * 30.0)), 30.0) * star4(uv, 10.0) * 2.0;
        col = cc * (0.85 - facet) * m + vec3(1.0) * glint + cc * exp(-max(d, 0.0) * 8.0) * (1.0 - m) * 0.35; a = m * 0.8;
    } else if (uStyle == 16) {
        vec2 bp = abs(uv) - vec2(0.55, 0.68);
        float body = length(max(bp, 0.0)) + min(max(bp.x, bp.y), 0.0) - 0.08;
        float bm = aa(body);
        float flame = exp(-length(uv * vec2(2.2, 1.8) - vec2(0.0, -0.15)) * 2.5) * 1.8;
        flame += exp(-length(uv * vec2(3.5, 2.8) - vec2(0.0, -0.25)) * 2.5) * 0.9;
        float cap = step(abs(uv.x), 0.25) * smoothstep(0.0, -0.04, abs(uv.y) - 0.70);
        vec3 paperCol = nat ? mix(vec3(1.0, 0.72, 0.22), vec3(1.0, 0.88, 0.50), s2)
                            : mix(uColor1, uColor2, s2);
        vec3 fireCol  = nat ? vec3(1.0, 0.55, 0.10) : uColor1;
        float crease = smoothstep(0.02, 0.0, abs(uv.y + 0.22)) + smoothstep(0.02, 0.0, abs(uv.y - 0.22));
        vec3 bodyTint = paperCol * (0.7 + 0.3 * smoothstep(-0.5, 0.5, uv.y))
                        - vec3(0.12) * crease;
        float halo = exp(-max(body, 0.0) * 2.8) * 0.45;
        col = bodyTint * bm + fireCol * flame * (1.0 - bm * 0.9)
              + paperCol * halo + paperCol * cap * 0.9;
        a   = bm * 0.88 + min(flame * 0.55, 0.55) * (1.0 - bm) + halo * 0.4;
        float flk = 0.88 + 0.12 * sin(uTime * (9.0 + 7.0 * seed) + seed * 40.0);
        col *= flk; a *= flk;

    } else if (uStyle == 17) {
        float headT  = 0.5 + 0.5 * uv.y;
        float crossR = abs(uv.x);
        float core = exp(-crossR * crossR * 14.0) * (headT * headT * 1.6 + 0.15);
        float glow = exp(-crossR * crossR * 3.5) * smoothstep(-1.0, 0.1, uv.y) * 0.5;
        float nucleus = exp(-length(uv - vec2(0.0, 0.82)) * 8.0) * 1.2;
        vec3 headCol = nat ? vec3(1.0, 0.95, 0.75) : uColor1;
        vec3 tailCol = nat ? mix(vec3(0.6, 0.3, 1.0), vec3(0.2, 0.7, 1.0), s2) : uColor2;
        vec3 comCol  = mix(tailCol, headCol, headT * headT);
        col = comCol * core + headCol * nucleus * 0.8 + comCol * glow;
        a   = core * 0.9 + glow * 0.45 + nucleus * 0.7;
        float twinkle = 0.85 + 0.15 * sin(uTime * (5.0 + 8.0 * seed) + seed * 60.0);
        col *= twinkle; a *= twinkle;

    } else if (uStyle == 18) {
        float pulse = 0.55 + 0.45 * sin(uTime * (1.8 + 1.4 * seed) + seed * 20.0);
        float pulse2 = 0.6 + 0.4 * sin(uTime * (2.6 + 1.1 * seed) + seed * 35.0 + 1.57);
        float core = exp(-r * r * 5.5) * 1.5;
        float haze = exp(-r * r * 1.8) * 0.55;
        float pupil = exp(-r * r * 28.0) * 0.8;
        float ang  = atan(uv.y, uv.x);
        float tendrils = 0.0;
        for (int i = 0; i < 4; i++) {
            float fi = float(i);
            float a0 = fi * 1.5707963 + seed * 6.28 + uTime * (0.4 + 0.3 * seed) + fi * 0.71;
            float dA = abs(mod(ang - a0 + PI, TAU) - PI);
            float reach = 0.55 + 0.45 * sin(uTime * (1.2 + fi * 0.9) + seed * 20.0 + fi * 3.1);
            tendrils += smoothstep(0.22, 0.0, dA) * smoothstep(reach, 0.3, r) * 0.5;
        }
        float hue = nat ? mix(0.48, 0.72, 0.5 + 0.5 * sin(uTime * 0.18 + seed * 6.28)) : 0.0;
        vec3 wispCol = nat ? hsv2rgb(vec3(hue, 0.65, 1.0))
                           : mix(uColor1, uColor2, 0.5 + 0.5 * sin(uTime * 0.5 + seed * 6.28));
        vec3 innerCol = nat ? hsv2rgb(vec3(hue + 0.12, 0.3, 1.0)) : uColor1;
        col = wispCol  * (core * pulse + haze + tendrils)
              + innerCol * pupil * pulse2 * 1.2;
        a   = (core * pulse * 0.8 + haze * 0.35 + tendrils * 0.55 + pupil * 0.65) * 0.9;

    } else {
        float d = sdHeart(uv * 1.15);
        float m = aa(d);
        vec3 hc = nat ? mix(vec3(1.0, 0.3, 0.45), vec3(1.0, 0.55, 0.75), s2) : mix(uColor1, uColor2, s2);
        hc += vec3(0.25) * smoothstep(0.3, 0.0, length(uv - vec2(-0.3, 0.3)));
        col = hc * m + hc * exp(-max(d, 0.0) * 10.0) * (1.0 - m) * 0.4; a = m * 0.9;
    }
    fragColor = vec4(col, a) * alpha;
}
