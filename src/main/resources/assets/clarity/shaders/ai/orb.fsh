#version 330 core
in vec2 uv;
out vec4 outColor;

uniform float uTime;
uniform int   uState;
uniform int   uPrev;
uniform float uBlend;
uniform float uStateT;
uniform float uLevel;
uniform vec3  uC1;
uniform vec3  uC2;
uniform float uNeurons;
uniform float uGlow;
uniform float uRings;
uniform float uPx;

const float PI = 3.14159265;

float hash11(float p) { p = fract(p * 0.1031); p *= p + 33.33; p *= p + p; return fract(p); }
float hash21(vec2 p) { vec3 p3 = fract(vec3(p.xyx) * 0.1031); p3 += dot(p3, p3.yzx + 33.33); return fract((p3.x + p3.y) * p3.z); }
vec3 hash33(vec3 p) { p = fract(p * vec3(0.1031, 0.1030, 0.0973)); p += dot(p, p.yxz + 33.33); return fract((p.xxy + p.yxx) * p.zyx); }

float orbNoise3(vec3 p) {
    vec3 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float n = mix(mix(mix(hash21(i.xy + i.z * 17.0), hash21(i.xy + vec2(1, 0) + i.z * 17.0), f.x),
                      mix(hash21(i.xy + vec2(0, 1) + i.z * 17.0), hash21(i.xy + vec2(1, 1) + i.z * 17.0), f.x), f.y),
                  mix(mix(hash21(i.xy + (i.z + 1.0) * 17.0), hash21(i.xy + vec2(1, 0) + (i.z + 1.0) * 17.0), f.x),
                      mix(hash21(i.xy + vec2(0, 1) + (i.z + 1.0) * 17.0), hash21(i.xy + vec2(1, 1) + (i.z + 1.0) * 17.0), f.x), f.y), f.z);
    return n;
}

float fbm(vec3 p) {
    float a = 0.5, s = 0.0;
    for (int i = 0; i < 4; i++) { s += a * orbNoise3(p); p = p * 2.03 + vec3(1.7, 9.2, 3.1); a *= 0.5; }
    return s;
}

mat3 rotY(float a) { float c = cos(a), s = sin(a); return mat3(c, 0, -s, 0, 1, 0, s, 0, c); }
mat3 rotX(float a) { float c = cos(a), s = sin(a); return mat3(1, 0, 0, 0, c, s, 0, -s, c); }
mat3 rotZ(float a) { float c = cos(a), s = sin(a); return mat3(c, s, 0, -s, c, 0, 0, 0, 1); }

float st(int s) { return (uState == s ? uBlend : 0.0) + (uPrev == s ? 1.0 - uBlend : 0.0); }

float outerGlow(float a) {
    float x = clamp(a * 2.0, 0.0, 1.0);
    return 0.50 * x * x * x + 0.32 * pow(x, 1.4) + 0.30 * pow(x, 0.7) * smoothstep(0.0, 0.5, x);
}

float segDist(vec2 p, vec2 a, vec2 b) {
    vec2 pa = p - a, ba = b - a;
    float h = clamp(dot(pa, ba) / max(dot(ba, ba), 1e-6), 0.0, 1.0);
    return length(pa - ba * h);
}

vec3 neuron(float i, float n) {
    float y = 1.0 - (i + 0.5) / n * 2.0;
    float r = sqrt(1.0 - y * y);
    float th = i * 2.39996323;
    vec3 p = vec3(cos(th) * r, y, sin(th) * r);
    return p * (1.0 + 0.035 * sin(uTime * 1.3 + i * 1.7));
}

void main() {
    vec2 p = uv * 2.0 - 1.0;
    float px = 2.0 / max(uPx, 64.0);

    float wIdle = st(0), wAwake = st(1), wHear = st(2), wThink = st(3), wSpeak = st(4), wAct = st(5), wErr = st(6);
    float lvl = clamp(uLevel, 0.0, 1.0);
    float listen = wAwake + wHear;

    float breathe = 0.5 + 0.5 * sin(uTime * 1.25);
    float R = 0.50 + 0.012 * breathe * wIdle + 0.05 * lvl * (wSpeak + wHear) + 0.03 * wAwake - 0.02 * wThink;
    if (uRings < 0.5) R *= 1.32;

    vec3 c1 = uC1, c2 = uC2;
    vec3 err = vec3(1.0, 0.22, 0.25);
    c1 = mix(c1, err, wErr * (0.6 + 0.4 * sin(uStateT * 18.0)));
    c2 = mix(c2, err * 0.8, wErr);

    float spin = uTime * (0.25 + 1.6 * wThink + 0.5 * wAct + 0.25 * wSpeak);
    mat3 rot = rotY(spin) * rotX(0.35 + 0.15 * sin(uTime * 0.4));

    vec3 col = vec3(0.0);
    float alpha = 0.0;

    float r = length(p);

    float backing = 0.30 * exp(-pow(max(r - R * 0.7, 0.0) / (R * 0.75), 2.0));
    alpha = backing;

    if (r < R) {
        float z = sqrt(max(R * R - r * r, 0.0));
        vec3 n = normalize(vec3(p, z));
        float fres = pow(1.0 - n.z, 2.6);
        float depth = z / R;

        vec3 q = rot * (n * 1.45);
        float tw = uTime * (0.20 + 0.9 * wThink + 0.4 * lvl);
        vec3 warp = vec3(fbm(q + vec3(0, 0, tw)), fbm(q + vec3(5.2, 1.3, -tw)), fbm(q + vec3(-3.1, 2.8, tw * 0.7)));
        float f = fbm(q * 1.2 + warp * 1.7 + vec3(0.0, tw * 0.6, 0.0));
        float ridge = 1.0 - abs(f * 2.0 - 1.0);
        float f2 = fbm(q * 2.6 - warp * 1.1 + vec3(tw * 0.8, 0.0, 0.0));
        float ridge2 = 1.0 - abs(f2 * 2.0 - 1.0);
        float fil = (pow(ridge, 10.0) + 0.55 * pow(ridge2, 14.0)) * (0.30 + 0.70 * depth);
        float haze = smoothstep(0.45, 0.9, f) * 0.25;

        vec3 deep = mix(c2 * 0.05, c1 * 0.10, depth) + mix(c2, c1, f) * haze * 0.35;
        vec3 vein = mix(c2, c1, smoothstep(0.3, 0.7, f)) * fil * (1.3 + 1.2 * lvl * (wSpeak + wHear) + 0.9 * wThink);
        vec3 rim = mix(c1, c2, 0.3 + 0.3 * sin(atan(p.y, p.x) + uTime * 0.7)) * fres * 1.25 + vec3(1.0) * pow(fres, 6.0) * 0.35;
        float cr = R * (0.12 + 0.08 * lvl * (wSpeak + wHear) + 0.02 * breathe + 0.03 * wThink);
        float core = exp(-pow(r / cr, 2.0));
        float coreGlow = exp(-pow(r / (cr * 2.8), 2.0)) * 0.5;
        float flick = 1.0 + wThink * 0.35 * sin(uTime * 23.0) * sin(uTime * 7.3);
        vec3 hot = (mix(c1, vec3(1.0), 0.6) * core * 1.2 + c1 * coreGlow * 0.8) * (0.9 + 0.8 * lvl * wSpeak) * flick;

        vec3 L = normalize(vec3(-0.45, 0.6, 0.66));
        float spec = pow(max(dot(reflect(-L, n), vec3(0, 0, 1)), 0.0), 60.0) * 0.30;

        col += deep + vein + rim + hot + vec3(spec);
        float a = 0.78 + 0.22 * fres;
        float edge = smoothstep(R, R - px * 1.5, r);
        col *= edge;
        alpha = max(alpha, a * edge);
    }

    if (uNeurons > 0.01) {
        float N = floor(mix(14.0, 56.0, clamp(uNeurons * 0.5, 0.0, 1.0)));
        float shell = R * 1.06;
        float fire = 0.25 + 1.9 * wThink + 0.6 * wSpeak + 0.5 * wAct + 0.4 * listen;
        float dots = 0.0, links = 0.0, sparks = 0.0;
        float dotR = px * (1.1 + 0.5 * uNeurons);
        for (int k = 0; k < 64; k++) {
            float i = float(k);
            if (i >= N) break;
            vec3 a = rot * neuron(i, N) * shell;
            float fa = 0.35 + 0.65 * smoothstep(-0.6, 0.6, a.z / shell);
            vec2 ap = a.xy;
            float d = length(p - ap);
            float pulse = 0.5 + 0.5 * sin(uTime * (2.0 + 3.0 * fire) + i * 3.1);
            dots += fa * fa * (smoothstep(dotR * 2.0, 0.0, d) * (0.55 + 0.6 * pulse) + 0.22 * exp(-d * d / (dotR * dotR * 18.0)));
            for (int m = 1; m <= 2; m++) {
                float j = mod(i + (m == 1 ? 1.0 : 8.0), N);
                vec3 b = rot * neuron(j, N) * shell;
                float fb = 0.35 + 0.65 * smoothstep(-0.6, 0.6, b.z / shell);
                float ds = segDist(p, ap, b.xy);
                float lw = px * 0.9;
                float f = min(fa, fb);
                links += f * f * smoothstep(lw * 2.0, 0.0, ds) * 0.55;
                float sp = fract(uTime * (0.35 + 0.9 * fire) * (0.7 + hash11(i * 7.0 + float(m))) + hash11(i + float(m) * 13.0));
                float firing = step(0.55 - 0.35 * clamp(fire, 0.0, 1.2), hash11(floor(uTime * (0.6 + fire)) + i * 3.7 + float(m)));
                vec2 sPos = mix(ap, b.xy, sp);
                sparks += f * firing * exp(-dot(p - sPos, p - sPos) / (px * px * 9.0)) * 1.4;
            }
        }
        vec3 ncol = mix(c1, vec3(1.0), 0.35);
        col += ncol * dots + mix(c2, c1, 0.4) * links * 1.3 + mix(c1, vec3(1.0), 0.6) * sparks;
        alpha = max(alpha, clamp(dots * 0.9 + links * 0.7 + sparks, 0.0, 1.0));
    }

    if (uRings > 0.5) {
        float ang = atan(p.y, p.x);
        float ringBoost = 0.55 + 0.45 * listen + 0.6 * wThink + 0.4 * wAct + 0.5 * lvl * wSpeak;
        float wave = 0.0;
        for (int h = 1; h <= 5; h++) {
            float fh = float(h);
            wave += sin(ang * (3.0 + 2.0 * fh) + uTime * (1.5 + fh) * (h % 2 == 0 ? -1.0 : 1.0)) / fh;
        }
        float R1 = R * 1.24 + wave * 0.016 * (lvl * 2.2 * (wSpeak + wHear) + 0.12 + 0.2 * wAwake);
        float d1 = abs(r - R1);
        float ring1 = smoothstep(px * 1.8, px * 0.2, d1) * 1.0 + exp(-d1 * d1 / (px * px * 50.0)) * 0.30;

        float R2 = R * 1.42 + 0.02 * wAwake;
        float a2 = ang + uTime * (0.35 + 2.2 * wThink + 0.6 * wAct);
        float dash = step(0.5, fract(a2 * 12.0 / PI)) * step(0.18, fract(a2 / (2.0 * PI) * 3.0 + 0.1));
        float ring2 = smoothstep(px * 1.4, 0.0, abs(r - R2)) * dash * 0.75;

        float R3 = R * 1.6;
        float a3 = mod(ang - uTime * (0.2 + 1.4 * wThink + 0.3 * listen), 2.0 * PI / 3.0);
        float arcLen = 1.1 + 0.6 * listen;
        float inArc = smoothstep(0.0, 0.06, a3) * smoothstep(arcLen, arcLen - 0.25, a3);
        float head = smoothstep(arcLen - 0.25, arcLen, a3) * step(a3, arcLen);
        float ring3 = smoothstep(px * 2.0, 0.0, abs(r - R3)) * (inArc * 0.6 + head * 1.6);

        float bars = 0.0;
        if (wSpeak + wHear > 0.01) {
            float seg = floor((ang + PI) / (2.0 * PI) * 64.0);
            float h = hash11(seg + floor(uTime * 14.0) * 0.37);
            float hgt = (0.15 + 0.85 * h) * lvl * (wSpeak + wHear) * R * 0.17;
            float inSeg = smoothstep(0.42, 0.30, abs(fract((ang + PI) / (2.0 * PI) * 64.0) - 0.5));
            bars = inSeg * step(R * 1.03, r) * step(r, R * 1.03 + hgt) * 0.9;
        }

        float sweep = 0.0;
        if (wAct > 0.01) {
            float sa = mod(ang - uTime * 3.2, 2.0 * PI);
            sweep = wAct * smoothstep(0.9, 0.0, sa) * step(R, r) * step(r, R * 1.62) * 0.35;
        }

        float rings = (ring1 + ring2 + ring3) * ringBoost + bars + sweep;
        vec3 rcol = mix(c1, c2, 0.5 + 0.5 * sin(ang * 2.0 + uTime));
        col += mix(rcol, vec3(1.0), 0.15) * rings * 1.2;
        alpha = max(alpha, clamp(rings, 0.0, 1.0));
    }

    float gR = R * (1.0 + 0.10 * lvl);
    float cover = exp(-max(r - gR * 0.86, 0.0) * max(r - gR * 0.86, 0.0) / (gR * gR * (0.10 + 0.05 * uGlow)));
    if (r < gR * 0.86) cover = 1.0;
    float g = outerGlow(cover * 0.5) * (0.30 + 0.22 * uGlow) * (0.75 + 0.5 * lvl + 0.35 * wThink + 0.25 * listen);
    vec3 gcol = mix(c1, c2, 0.35);
    float s4 = clamp(cover * 2.0, 0.0, 1.0);
    gcol += (vec3(1.0) - clamp(gcol, 0.0, 1.0)) * pow(s4, 5.0) * 0.08;
    float outside = smoothstep(R * 0.93, R * 1.005, r);
    col += gcol * g * outside;
    alpha = max(alpha, g * 0.30 * outside);

    float dn = (hash21(gl_FragCoord.xy + fract(uTime) * 91.0) - 0.5) / 255.0;
    col = 1.0 - exp(-max(col, 0.0) * 1.25);
    col = max(col + dn, 0.0);
    alpha = clamp(alpha, 0.0, 1.0);
    outColor = vec4(min(col, vec3(1.0)), alpha);
}
