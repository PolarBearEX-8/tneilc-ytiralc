#version 330 core
in vec2 vUV;
in vec4 vColor;
in vec2 vAux;
out vec4 fragColor;

uniform sampler2D uTex;
uniform int   uStyle;
uniform float uT, uLife, uSeed, uTime;
uniform vec3  uColor1, uColor2;
uniform vec3  uO, uU, uV;
uniform vec2  uCenter;
uniform vec2  uBody;
uniform vec2  uQuad;
uniform float uFeetV, uGround;

float hash12(vec2 p) { vec3 p3 = fract(vec3(p.xyx) * 0.1031); p3 += dot(p3, p3.yzx + 33.33); return fract((p3.x + p3.y) * p3.z); }
vec3 hash33(vec3 p3) { p3 = fract(p3 * vec3(0.1031, 0.1030, 0.0973)); p3 += dot(p3, p3.yxz + 33.33); return fract((p3.xxy + p3.yxx) * p3.zyx); }
float vnoise(vec2 p) { vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash12(i), hash12(i + vec2(1.0, 0.0)), f.x), mix(hash12(i + vec2(0.0, 1.0)), hash12(i + vec2(1.0, 1.0)), f.x), f.y); }
float hfrac(vec2 uv) { vec3 P = uO + uU * uv.x + uV * uv.y; return (P.y - uGround) / max(uBody.y, 0.25); }
float sfrac(vec2 uv) { return (uv.x - uCenter.x) * uQuad.x / max(uBody.x * 1.7, 0.45) + 0.5; }
float frontNoise(vec2 uv) { return vnoise(uv * 24.0 + uSeed * 31.0) * 0.6 + vnoise(uv * 67.0 + 5.3) * 0.4; }
float relDis(vec2 uv)  { float d = clamp(0.62 * (1.0 - sfrac(uv)) + 0.38 * (1.0 - hfrac(uv)), 0.0, 1.0);
                         return 0.30 + d * 1.20 + (frontNoise(uv) - 0.5) * 0.30; }
float relInc(vec2 uv)  { return 0.28 + clamp(hfrac(uv), 0.0, 1.05) * 1.35 + (frontNoise(uv) - 0.5) * 0.30; }
float relSoul(vec2 uv) { return 0.80 + clamp(1.0 - hfrac(uv), 0.0, 1.0) * 1.40 + (frontNoise(uv) - 0.5) * 0.28; }

float luma(vec3 c) { return dot(c, vec3(0.2126, 0.7152, 0.0722)); }

vec4 body(vec2 uv) {
    if (uv.x < 0.0 || uv.y < 0.0 || uv.x > 1.0 || uv.y > 1.0) return vec4(0.0);
    return texture(uTex, uv);
}

vec3 unpm(vec4 t) { return t.a > 0.004 ? t.rgb / t.a : vec3(0.0); }

float halo(vec2 uv, float r) {
    float s = 0.0;
    for (int i = 0; i < 12; i++) {
        float a = float(i) * 0.5235988 + 0.26;
        s += body(uv + vec2(cos(a), sin(a)) * r).a;
        s += body(uv + vec2(cos(a + 0.26), sin(a + 0.26)) * r * 0.5).a * 0.6;
    }
    return s / 19.2;
}

float voronoiEdge(vec2 p) {
    vec2 g = floor(p), f = fract(p);
    vec2 mr = vec2(0.0); float md = 8.0;
    for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) {
        vec2 b = vec2(float(i), float(j));
        vec2 o = vec2(hash12(g + b), hash12(g + b + 17.3));
        vec2 r = b + o - f;
        float d = dot(r, r);
        if (d < md) { md = d; mr = r; }
    }
    md = 8.0;
    for (int j = -2; j <= 2; j++) for (int i = -2; i <= 2; i++) {
        vec2 b = vec2(float(i), float(j));
        vec2 o = vec2(hash12(g + b), hash12(g + b + 17.3));
        vec2 r = b + o - f;
        if (dot(mr - r, mr - r) > 0.00001) md = min(md, dot(0.5 * (mr + r), normalize(r - mr)));
    }
    return md;
}

vec2 rot(vec2 p, float a) { float c = cos(a), s = sin(a); return vec2(c * p.x - s * p.y, s * p.x + c * p.y); }

vec4 flash(vec2 p) {
    float t0 = uStyle == 0 ? 0.95 : uStyle == 4 ? 1.05 : 1.42;
    float k = uT - t0;
    float env = smoothstep(-0.05, 0.0, k) * exp(-max(k, 0.0) * (uStyle == 4 ? 14.0 : 7.0));
    float d = length(p);
    float core = exp(-d * d * 16.0);
    float glow = exp(-d * 3.2) * 0.55;
    float rays = pow(max(0.0, cos(atan(p.y, p.x) * 6.0 + uSeed * 9.0)), 12.0) * exp(-d * 2.2) * 0.6;
    vec3 col = mix(uColor1, vec3(1.0), 0.65) * core * 2.2 + uColor1 * (glow + rays);
    return vec4(col * env * vColor.a * smoothstep(1.0, 0.85, d), 0.0);
}

vec4 shockRing(vec2 p) {
    float t0 = uStyle == 0 ? 0.95 : 1.42;
    float k = max(uT - t0, 0.0);
    float rad = 1.0 - exp(-k * 4.2);
    float d = length(p);
    float w = 0.035 + 0.06 * k;
    float ring = exp(-pow((d - rad) / w, 2.0));
    float inner = smoothstep(rad, 0.0, d) * 0.18 * exp(-k * 3.0);
    float env = exp(-k * 2.6) * smoothstep(0.0, 0.03, k);
    vec3 col = mix(uColor1, vec3(1.0), 0.4) * ring * 1.6 + uColor1 * inner;
    return vec4(col * env * vColor.a * smoothstep(1.0, 0.9, d), 0.0);
}

vec4 singularity(vec2 p) {
    float grow = smoothstep(0.2, 1.15, uT);
    float d = length(p);
    float rad = (0.02 + 0.2 * grow) * (1.0 - 0.6 * smoothstep(1.3, 1.45, uT));
    float ang = atan(p.y, p.x);
    float swirl = vnoise(vec2(ang * 3.0 + uTime * 4.0 - d * 9.0, d * 6.0)) ;
    float ringD = abs(d - rad * 1.6);
    float disk = exp(-ringD * ringD * 180.0) * (0.6 + 0.8 * swirl);
    float outer = exp(-max(d - rad, 0.0) * 7.0) * 0.35 * swirl;
    float hole = smoothstep(rad, rad * 0.8, d);
    vec3 col = (mix(uColor1, vec3(1.0), 0.35) * disk * 1.6 + uColor1 * outer) * (1.0 - hole);
    float a = hole * 0.92 * grow * (1.0 - smoothstep(1.35, 1.5, uT));
    col *= (1.0 - smoothstep(1.38, 1.5, uT)) * grow;
    return vec4(col * vColor.a, a * vColor.a);
}

vec4 ghost(vec2 uv) {
    float k = smoothstep(0.25, 3.1, uT);
    vec2 q = uv + vec2(sin(uv.y * 14.0 + uTime * 3.0) * 0.012 * (0.4 + k), 0.0);
    float a = body(q).a;
    float rim = clamp(max(halo(q, 0.02) - a, 0.0) * 2.2 + a * (1.0 - halo(q, 0.012)) * 2.5, 0.0, 1.0);
    float env = smoothstep(0.3, 0.95, uT) * (1.0 - smoothstep(1.8, 3.0, uT));
    float fade = mix(1.0, 0.0, smoothstep(0.0, 1.0, hfrac(uv) - (1.0 - k) * 1.2 - 0.2));
    float flick = 0.85 + 0.15 * vnoise(vec2(uTime * 7.0, uv.y * 9.0));
    float wisps = vnoise(q * vec2(18.0, 10.0) + vec2(0.0, -uTime * 1.5));
    float inner = a * (0.10 + 0.14 * wisps);
    vec3 col = mix(uColor1, uColor2, uv.y) * (inner + rim * 0.7) * flick;
    return vec4(col * env * vColor.a * (0.6 + 0.4 * fade), a * env * 0.14 * vColor.a);
}

vec4 frostGround(vec2 p) {
    float k = smoothstep(0.0, 0.9, uT);
    float fade = 1.0 - smoothstep(1.9, 2.7, uT);
    float d = length(p);
    float rad = 0.25 + 0.55 * k;
    float ang = atan(p.y, p.x);
    float spikes = 0.7 + 0.3 * vnoise(vec2(ang * 5.0, uSeed * 7.0)) + 0.25 * pow(abs(cos(ang * 3.0 + uSeed * 5.0)), 8.0);
    float m = smoothstep(rad * spikes, rad * spikes - 0.08, d);
    float crystal = 1.0 - smoothstep(0.0, 0.05, voronoiEdge(p * 9.0 + uSeed * 4.0));
    vec3 col = mix(uColor2, uColor1, 0.5) * (0.25 + crystal * 0.5);
    float a = m * 0.55 * fade;
    return vec4(col * a + uColor1 * crystal * m * 0.25 * fade, a) * vColor.a;
}

vec4 puddle(vec2 p) {
    float k = smoothstep(0.35, 2.4, uT);
    float fade = 1.0 - smoothstep(2.3, 3.0, uT);
    float d = length(p * vec2(1.0, 1.15));
    float edge = 0.25 + 0.6 * k + (vnoise(vec2(atan(p.y, p.x) * 3.0, uSeed * 9.0)) - 0.5) * 0.18;
    float m = smoothstep(edge, edge - 0.06, d);
    float spec = pow(max(0.0, 1.0 - length(p - vec2(-0.18, 0.15)) * 2.6), 3.0);
    vec3 col = mix(uColor2, uColor1, 0.35 + 0.3 * vnoise(p * 6.0 + uTime * 0.4)) * 0.75 + vec3(1.0) * spec * 0.45;
    float a = m * 0.82 * fade;
    return vec4(col * a, a) * vColor.a;
}

vec4 scorch(vec2 p) {
    float k = smoothstep(0.2, 1.4, uT);
    float fade = 1.0 - smoothstep(2.0, 2.7, uT);
    float d = length(p);
    float n = vnoise(p * 5.0 + uSeed * 3.0);
    float m = smoothstep(0.35 + 0.45 * k + (n - 0.5) * 0.2, 0.15, d);
    float glow = exp(-abs(d - (0.3 + 0.45 * k)) * 18.0) * (1.0 - smoothstep(1.0, 2.2, uT));
    float a = m * 0.6 * fade;
    vec3 col = vec3(0.03, 0.02, 0.015) * a + uColor1 * glow * 0.9 * fade;
    return vec4(col, a) * vColor.a;
}

vec4 ashRing(vec2 p) {
    float k = smoothstep(0.4, 2.2, uT);
    float fade = 1.0 - smoothstep(2.1, 2.9, uT);
    float d = length(p);
    float n = vnoise(p * 9.0 + uSeed * 5.0) * vnoise(p * 23.0);
    float m = smoothstep(0.65, 0.2, d) * smoothstep(0.15, 0.45, n + k * 0.25);
    vec3 col = mix(vec3(0.25), uColor2, 0.5);
    float a = m * 0.35 * k * fade;
    return vec4(col * a, a) * vColor.a;
}

vec4 overload(vec2 uv) {
    float h = smoothstep(0.0, 0.95, uT);
    vec4 t = body(uv);
    vec3 col = unpm(t);
    float pulse = 0.5 + 0.5 * sin(uT * (9.0 + 36.0 * h) + uSeed * 6.0);
    vec3 hot = mix(uColor1, vec3(1.0), 0.35);
    float cr = voronoiEdge(uv * vec2(15.0, 15.0 * uQuad.y / max(uQuad.x, 0.01)) + uSeed * 10.0);
    float crack = (1.0 - smoothstep(0.0, 0.025 + 0.05 * h * h, cr)) * smoothstep(0.2, 0.85, h);
    vec3 lit = mix(col, hot, h * h * 0.6) * (1.0 + h * 0.5) + hot * (crack * (1.4 + 1.4 * pulse) + h * h * h * pulse * 0.55);
    float g = halo(uv, 0.03 + 0.02 * h);
    vec3 aura = hot * g * (1.0 - t.a) * (0.3 + 1.7 * h * h) * (0.65 + 0.35 * pulse);
    return vec4(lit * t.a + aura, t.a);
}

vec4 disintegrate(vec2 uv) {
    vec4 t = body(uv);
    if (t.a < 0.01) discard;
    float e = uT - relDis(uv);
    if (e > 0.0) discard;
    vec3 col = unpm(t);
    float burn = smoothstep(-0.10, 0.0, e);
    float k = smoothstep(0.0, 1.6, uT);
    col = mix(col, vec3(luma(col)) * 0.8, k * 0.35);
    col = mix(col, col * 0.3, burn * 0.8) + uColor1 * burn * burn * 2.2;
    return vec4(col * t.a, t.a);
}

vec4 incinerate(vec2 uv) {
    vec4 t = body(uv);
    float e = uT - relInc(uv);
    vec3 col = unpm(t);
    float charZone = smoothstep(-0.55, -0.02, e);
    float veins = smoothstep(0.55, 0.75, vnoise(uv * 38.0 + uSeed * 7.0) * 0.6 + vnoise(uv * 90.0) * 0.4);
    vec3 charred = mix(col, vec3(0.04, 0.03, 0.025), charZone * 0.92) + uColor1 * veins * charZone * 1.4
                 + uColor2 * smoothstep(-0.08, 0.0, e) * 1.1;
    float bodyA = e > 0.0 ? 0.0 : t.a;

    float fl = 0.0, wsum = 0.0;
    for (int i = 0; i < 6; i++) {
        float fi = float(i), wgt = 1.0 - fi / 6.0;
        vec2 q = uv - vec2((vnoise(vec2(uv.y * 26.0 - uTime * 3.0, uv.x * 9.0 + fi)) - 0.5) * 0.02, fi * 0.010);
        float a = body(q).a;
        float ee = uT - relInc(q);
        fl += a * smoothstep(-0.05, 0.02, ee) * (1.0 - smoothstep(0.08, 0.38, ee)) * wgt;
        wsum += wgt;
    }
    fl /= wsum;
    float tongues = vnoise(vec2(uv.x * 30.0, uv.y * 16.0 - uTime * 7.0)) * 0.6 + vnoise(vec2(uv.x * 70.0, uv.y * 30.0 - uTime * 11.0)) * 0.4;
    float flame = smoothstep(0.22, 0.8, fl * (0.45 + 1.0 * tongues));
    vec3 fire = mix(uColor1 * 0.85, uColor2, flame) * flame * 1.25 + vec3(1.0, 0.92, 0.7) * pow(flame, 4.0) * 0.45;
    return vec4(charred * bodyA + fire, bodyA);
}

vec4 glitch(vec2 uv) {
    float g = smoothstep(0.1, 0.55, uT) * (1.0 - smoothstep(1.1, 1.2, uT)) + 0.15;
    float p = smoothstep(1.15, 1.42, uT);
    vec2 c = uCenter;
    vec2 q = uv;
    float sy = max(1.0 - p * 1.6, 0.012);
    float sx = max(1.0 - smoothstep(0.55, 1.0, p) * 1.05, 0.02);
    q = c + (q - c) / vec2(sx, sy);
    float fr = floor(uT * 22.0);
    float row = floor(q.y * 46.0);
    float on = step(0.52, hash12(vec2(row * 1.7, fr + uSeed * 13.0)));
    float off = (hash12(vec2(row, fr * 3.1)) - 0.5) * 0.16 * g * on;
    float blk = step(0.86, hash12(vec2(floor(q.y * 9.0), fr * 0.7)));
    q.x += off + blk * (hash12(vec2(fr, 3.0)) - 0.5) * 0.08 * g;
    float px = mix(1.0, 28.0, step(0.78, hash12(vec2(fr * 0.37, 9.0))) * g);
    vec2 qq = px > 1.5 ? (floor(q * 120.0 / px) + 0.5) * px / 120.0 : q;
    float s = 0.004 + 0.022 * g;
    vec4 tr = body(qq + vec2(s, 0.0)), tg = body(qq), tb = body(qq - vec2(s, s * 0.3));
    float a = max(tg.a, max(tr.a, tb.a));
    vec3 col = vec3(unpm(tr).r * tr.a, unpm(tg).g * tg.a, unpm(tb).b * tb.a);
    col = mix(col, col * mix(uColor1, uColor2, step(0.5, hash12(vec2(row, fr)))) * 1.6, on * g * 0.6);
    float scan = 0.78 + 0.22 * sin(uv.y * 520.0 + uTime * 30.0);
    float flick = mix(1.0, step(0.18, hash12(vec2(fr, 1.3))), g * 0.6);
    col *= scan * flick * (1.0 + p * 6.0);
    col += vec3(1.0) * p * p * a * 2.5;
    a *= flick * (1.0 - smoothstep(0.9, 1.0, p));
    return vec4(col * (1.0 - smoothstep(0.9, 1.0, p)), a);
}

vec4 freeze(vec2 uv) {
    vec4 t = body(uv);
    vec3 col = unpm(t);
    float hf = hfrac(uv);
    float front = uT / 0.75 * 1.15 - 0.08;
    float n = frontNoise(uv);
    float frozen = smoothstep(front + 0.04, front - 0.06, hf + (n - 0.5) * 0.18);
    vec3 ice = mix(uColor1, uColor2, 0.4 + 0.4 * n);
    float rim = clamp(halo(uv, 0.01) * -1.0 + 1.0, 0.0, 1.0) * t.a;
    float sparkle = pow(vnoise(uv * 160.0 + floor(uTime * 6.0)), 18.0) * 6.0;
    vec3 fz = mix(col, ice * (0.55 + 0.6 * luma(col)), 0.62) + ice * rim * 0.9 + vec3(1.0) * sparkle * frozen;
    float edgeLine = smoothstep(0.06, 0.0, abs(hf + (n - 0.5) * 0.18 - front)) * (1.0 - smoothstep(0.7, 0.85, uT));
    col = mix(col, fz, frozen) + uColor2 * edgeLine * 1.4;
    float ck = smoothstep(0.72, 1.04, uT);
    float cr = voronoiEdge(uv * vec2(7.5, 7.5 * uQuad.y / max(uQuad.x, 0.01)) + uSeed * 3.0);
    float crack = (1.0 - smoothstep(0.0, 0.035, cr)) * step(hash12(floor(uv * 7.5 + uSeed * 3.0)) * 0.9, ck);
    col += vec3(1.0) * crack * ck * 1.8;
    float g = halo(uv, 0.025);
    vec3 cold = uColor1 * g * (1.0 - t.a) * 0.35 * smoothstep(0.0, 0.6, uT);
    return vec4(col * t.a + cold, t.a);
}

vec4 implode(vec2 uv) {
    float k = pow(smoothstep(0.0, 1.45, uT), 2.2);
    vec2 c = uCenter;
    float asp = uQuad.x / max(uQuad.y, 0.01);
    vec2 d = (uv - c) * vec2(asp, 1.0);
    float r = length(d);
    float shrink = max(1.0 - 0.985 * k, 0.012);
    float twist = k * (2.5 + 9.0 * exp(-r * 4.0 / shrink));
    vec2 src = c + rot(d / shrink, twist) / vec2(asp, 1.0);
    vec4 t = body(src);
    vec3 col = unpm(t);
    col = mix(col, uColor2 * 0.35, k * 0.7) + uColor1 * k * k * 1.2;
    float stretch = smoothstep(0.2, 1.0, k) * exp(-r * 6.0) * 0.5;
    return vec4(col * t.a + uColor1 * stretch * t.a, t.a);
}

vec4 melt(vec2 uv) {
    float x = uv.x;
    float m = clamp((uT - 0.25) / 2.3 + (vnoise(vec2(x * 11.0, uSeed * 5.0)) - 0.5) * 0.35, 0.0, 1.0);
    m = pow(m, 1.35);
    float feet = uFeetV;
    float above = max(uv.y - feet, 0.0);
    float ys = feet + above / max(1.0 - 0.94 * m, 0.04);
    float base = 1.0 - smoothstep(0.0, 0.12, above);
    float xs = uCenter.x + (x - uCenter.x) / (1.0 + m * 1.6 * base);
    float drip = (vnoise(vec2(x * 40.0, 2.0)) - 0.5) * 0.03 * m;
    vec4 t = body(vec2(xs, ys + drip));
    vec3 col = unpm(t);
    col = mix(col, mix(uColor1, uColor2, 0.5) * luma(col) * 1.6, m * 0.55);
    float gloss = pow(vnoise(vec2(xs * 30.0, ys * 8.0 - uTime * 0.6)), 6.0) * m * 1.6;
    col += vec3(1.0) * gloss;
    float fade = 1.0 - smoothstep(uLife - 0.7, uLife - 0.05, uT);
    return vec4(col * t.a * fade, t.a * fade);
}

vec4 soulLeave(vec2 uv) {
    vec4 t = body(uv);
    if (t.a < 0.01) discard;
    float e = uT - relSoul(uv);
    if (e > 0.0) discard;
    vec3 col = unpm(t);
    float k = smoothstep(0.15, 1.1, uT);
    col = mix(col, vec3(luma(col)) * vec3(0.55, 0.6, 0.7), k * 0.85);
    float edge = smoothstep(-0.12, 0.0, e);
    col += mix(uColor1, vec3(1.0), 0.4) * edge * 1.6;
    float a = t.a * (1.0 - k * 0.25);
    return vec4(col * a, a);
}

void main() {
    int part = int(vAux.x + 0.5);
    vec4 o;
    if (part == 1)      o = flash(vUV);
    else if (part == 2) o = shockRing(vUV);
    else if (part == 3) o = singularity(vUV);
    else if (part == 4) o = ghost(vUV);
    else if (part == 5) o = frostGround(vUV);
    else if (part == 6) o = puddle(vUV);
    else if (part == 7) o = scorch(vUV);
    else if (part == 8) o = ashRing(vUV);
    else {
        if      (uStyle == 0) o = overload(vUV);
        else if (uStyle == 1) o = disintegrate(vUV);
        else if (uStyle == 2) o = incinerate(vUV);
        else if (uStyle == 3) o = glitch(vUV);
        else if (uStyle == 4) o = freeze(vUV);
        else if (uStyle == 5) o = implode(vUV);
        else if (uStyle == 6) o = melt(vUV);
        else                  o = soulLeave(vUV);
        o *= vColor.a;
    }
    if (o.a < 0.002 && dot(o.rgb, vec3(1.0)) < 0.002) discard;
    fragColor = o;
}
