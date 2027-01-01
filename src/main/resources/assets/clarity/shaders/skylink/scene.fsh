#version 330 core
// SKY LINK: takes the finished world and makes it belong to whatever sky is on.
// uSky is a small cube map of the current sky (128x128 per face, one face refreshed each frame, with mips).
in vec2 uv0;
flat in float vSunOpen;
vec2 uv;                       // uv0 after any picture bending
out vec4 fragColor;

uniform sampler2D   uScene;
uniform sampler2D   uDepth;
uniform samplerCube uSky;
uniform mat4  uInvViewProj;
uniform vec2  uTexel;
uniform vec3  uCamMod;        // camera position mod 64, keeps block edges stable far from spawn
uniform vec3  uColor1, uColor2;
uniform float uRelight;       // 0..1  how much the sky colours and lights the world
uniform float uFloorLight;    // 0..1  never let the world get darker than this
uniform float uDayGain;       // 1 by day, higher at night: undoes the vanilla night darkening before relighting
uniform float uGloss;         // 0..1  reflection on the ground
uniform float uMelt;          // 0..1  horizon melts into the sky
uniform float uRange;         // blocks until fully melted
uniform vec4  uSun;
uniform vec3  uSunCol;
uniform sampler2D uNoise;      // the sky renderer's 256x256 noise
uniform vec3  uCamBig;        // camera position mod 4096, so noise and shafts stay fixed to the world
uniform float uProject;       // the sky's own pattern thrown onto the terrain
uniform float uShafts;        // soft beams of sky light
uniform float uMist;          // low mist that glows with the sky
uniform float uMistY;         // mist floor relative to the camera (feet height)
uniform float uTime;
uniform int   uSkyOn;          // 0 when only a kill effect needs this pass: the sky is then a plain theme gradient
uniform int   uWaves;          // sky light rolling out from a kill
uniform vec4  uWave[4];        // xyz relative to camera, w = radius of the front
uniform vec4  uWaveK[4];       // x = strength of the front, y = local light, z = local light radius, w = front width
uniform vec4  uLens;           // xy = screen point, z = radius (screen heights), w = pull
uniform int   uShocks;
uniform vec4  uShock[4];       // xy = screen point, z = ring radius, w = strength
uniform int   uPools;          // ground that turns to liquid sky for a moment
uniform vec4  uPool[6];        // xyz relative to camera, w = seconds since it started
uniform vec4  uPoolK[6];       // x = radius, y = life, z = seed, w = opacity
uniform float uAspect;

float hash12(vec2 p) { vec3 p3 = fract(vec3(p.xyx) * 0.1031); p3 += dot(p3, p3.yzx + 33.33); return fract((p3.x + p3.y) * p3.z); }
float hash13(vec3 p) { p = fract(p * 0.1031); p += dot(p, p.zyx + 31.32); return fract((p.x + p.y) * p.z); }
float luma(vec3 c) { return dot(c, vec3(0.2126, 0.7152, 0.0722)); }
vec3 lin(vec3 c) { return pow(max(c, vec3(0.0)), vec3(2.2)); }
vec3 srgb(vec3 c) { return pow(max(c, vec3(0.0)), vec3(1.0 / 2.2)); }
vec3 sky(vec3 d, float lod) {
    if (uSkyOn == 0) return mix(uColor2 * 0.12, mix(uColor2, uColor1, 0.6) * 0.5, smoothstep(-0.2, 0.9, normalize(d).y));
    return lin(textureLod(uSky, d, lod).rgb);
}
vec3 posAt(vec2 p, float d) { vec4 h = uInvViewProj * vec4(p * 2.0 - 1.0, d * 2.0 - 1.0, 1.0); return h.xyz / h.w; }
float depthAt(vec2 p) { return (1.0 - textureLod(uDepth, p, 0.0).r); }

vec3 normalAt(vec3 P, float d) {
    vec2 x = vec2(uTexel.x, 0.0), y = vec2(0.0, uTexel.y);
    float l = depthAt(uv - x), r = depthAt(uv + x), b = depthAt(uv - y), t = depthAt(uv + y);
    vec3 dx = abs(r - d) < abs(l - d) ? posAt(uv + x, r) - P : P - posAt(uv - x, l);
    vec3 dy = abs(t - d) < abs(b - d) ? posAt(uv + y, t) - P : P - posAt(uv - y, b);
    vec3 n = cross(dx, dy);
    float len = length(n);
    n = len > 1e-9 ? n / len : vec3(0.0, 1.0, 0.0);
    return dot(n, P) > 0.0 ? -n : n;
}

// 0 on cut-out foliage and thin edges, where depth normals are garbage and gloss would sparkle
float flatness(vec3 P, vec3 n) {
    vec2 x = vec2(uTexel.x, 0.0), y = vec2(0.0, uTexel.y);
    float e = 0.0;
    e += step(0.0025 * length(P) + 0.004, abs(dot(n, posAt(uv - x, depthAt(uv - x)) - P)));
    e += step(0.0025 * length(P) + 0.004, abs(dot(n, posAt(uv + x, depthAt(uv + x)) - P)));
    e += step(0.0025 * length(P) + 0.004, abs(dot(n, posAt(uv - y, depthAt(uv - y)) - P)));
    e += step(0.0025 * length(P) + 0.004, abs(dot(n, posAt(uv + y, depthAt(uv + y)) - P)));
    return 1.0 - e * 0.25;
}

float vnoise3(vec3 x) {
    vec3 p = floor(x), f = fract(x);
    f = f * f * (3.0 - 2.0 * f);
    vec2 q = p.xy + vec2(37.0, 17.0) * p.z + f.xy;
    vec2 rg = textureLod(uNoise, (q + 0.5) / 256.0, 0.0).yx;
    return mix(rg.x, rg.y, f.z);
}
float erfA(float x) { float a = abs(x), t = 1.0 / (1.0 + 0.47047 * a); return sign(x) * (1.0 - t * (0.3480242 + t * (-0.0958798 + t * 0.7478556)) * exp(-a * a)); }

const vec3  SHAFT = vec3(0.198, 0.967, 0.158);   // every beam leans the same way
const float CELL  = 4096.0 / 192.0;              // one possible beam per 21x21 blocks
const float SKY_TILE = 64.0;

// The colour the sky throws on a given spot. Mirrored tiling, so the pattern never shows a seam.
vec3 skyGobo(vec2 xz, float lod) {
    vec2 q = abs(fract(xz / (SKY_TILE * 2.0)) * 2.0 - 1.0) * 2.0 - 1.0;
    return sky(normalize(vec3(q.x * 1.15, 0.72, q.y * 1.15)), lod);
}

vec3 shoulder(vec3 c) { vec3 x = max(c - 0.6, 0.0); return min(c, vec3(0.6)) + x / (1.0 + x * 2.5); }

float hexa(vec2 p) { p = abs(p); return max(p.x * 0.866 + p.y * 0.5, p.y); }

vec2 bendUv(vec2 p) {
    vec2 asp = vec2(uAspect, 1.0);
    if (uLens.w != 0.0) {
        vec2 v = (p - uLens.xy) * asp;
        float r = length(v), R = max(uLens.z, 1e-3), x = r / R;
        float an = uLens.w * 1.1 * exp(-x * x * 1.6);
        v = mat2(cos(an), sin(an), -sin(an), cos(an)) * v * (1.0 + uLens.w * exp(-x * x * 2.2) * 0.75);   // space drags inward and around
        p = uLens.xy + v / asp;
    }
    for (int i = 0; i < uShocks; i++) {
        vec4 k = uShock[i];
        vec2 v = (p - k.xy) * asp;
        float r = length(v), x = (r - k.z) / (0.035 + k.z * 0.16);
        p -= v / max(r, 1e-4) / asp * exp(-x * x) * k.w * sign(-x + 0.35) * min(1.0, abs(x - 0.35) * 2.0);
    }
    return clamp(p, uTexel, 1.0 - uTexel);
}

void main() {
    uv = bendUv(uv0);
    float d = depthAt(uv);
    vec3 P = posAt(uv, d);
    float dist = length(P);
    vec3 rd = P / dist;
    bool isSky = d > 0.99999;

    vec3 src = textureLod(uScene, uv, 0.0).rgb;
    vec3 c = lin(src);

    if (!isSky) {
        vec3 n = normalAt(P, d);
        vec3 W = P + uCamMod;

        // 1. light from the sky cube, picked by which way the surface faces
        vec3 irr = sky(normalize(n + vec3(0.0, 0.35, 0.0)), 5.0) * 0.65 + sky(vec3(0.0, 1.0, 0.0), 7.0) * 0.35;
        float L = luma(irr);
        vec3 tint = irr / max(L, 1e-4);
        tint = mix(vec3(1.0), tint, 0.90);
        float gain = clamp(L * 3.4, 0.0, 1.35);
        gain = max(gain, uFloorLight);
        float own = smoothstep(0.62, 0.95, max(src.r, max(src.g, src.b)));   // torches, lava and glow keep their own light
        c *= mix(vec3(1.0), tint * gain * uDayGain, uRelight * (1.0 - 0.85 * own));

        // 2. the sky reflected in the ground
        if (uGloss > 0.001) {
            float upF = smoothstep(0.6, 0.95, n.y);
            // Same gloss over the whole block: exact face normal, no per-pixel noise.
            vec3 fn = abs(n.y) > 0.9 ? vec3(0.0, sign(n.y), 0.0) : n;
            vec3 R = reflect(rd, fn);
            R.y = abs(R.y) + 0.015;
            float fr = 0.13 + 0.87 * pow(1.0 - max(dot(fn, -rd), 0.0), 3.0);
            vec3 e1 = normalize(cross(R, abs(R.y) < 0.9 ? vec3(0.0, 1.0, 0.0) : vec3(1.0, 0.0, 0.0))) * 0.016, e2 = cross(R, e1);
            vec3 refl = (sky(R + e1 + e2 * 0.4, 1.5) + sky(R - e1 - e2 * 0.4, 1.5) + sky(R + e2 - e1 * 0.4, 1.5) + sky(R - e2 + e1 * 0.4, 1.5)) * 0.25;
            c += refl * fr * flatness(P, n) * uGloss * mix(0.15, 0.68, upF);
        }

        // 3. the sky's own pattern falls on the world like light through stained glass
        if (uProject > 0.001) {
            vec3 G = P + uCamBig;
            vec2 at = G.xz - G.y * SHAFT.xz / SHAFT.y;
            vec3 pat = skyGobo(at, 2.0);
            float avg = 0.25 * (luma(sky(vec3(0.8, 0.6, 0.0), 6.0)) + luma(sky(vec3(-0.8, 0.6, 0.0), 6.0)) + luma(sky(vec3(0.0, 0.6, 0.8), 6.0)) + luma(sky(vec3(0.0, 0.6, -0.8), 6.0)));
            float face = smoothstep(-0.1, 0.8, dot(n, SHAFT));
            float lp = luma(pat);
            vec3 rel = lp / max(avg, 0.015) * mix(vec3(1.0), pat / max(lp, 1e-4), 0.42);
            rel = rel / (1.0 + 0.22 * rel);
            c *= mix(vec3(1.0), 0.42 + rel * 0.78, uProject * face * smoothstep(90.0, 30.0, dist));
        }

        // ground that has gone liquid: rings run through a mirror of the sky, then it dries from the edge in
        for (int i = 0; i < uPools; i++) {
            vec3 q = P - uPool[i].xyz;
            float R0 = uPoolK[i].x, t = uPool[i].w, life = uPoolK[i].y, r = length(q.xz);
            if (n.y < 0.5 || abs(q.y) > 0.7 || r > R0 * 1.35) continue;
            vec2 a = q.xz / max(r, 1e-3);
            float edge = vnoise3(vec3(a * 1.7, uPoolK[i].z * 9.0)) * 0.55 + vnoise3(vec3(q.xz * 2.6, uPoolK[i].z * 5.0)) * 0.45;
            float grow = 1.0 - exp(-t * 7.0), dry = smoothstep(life * 0.45, life, t);
            float in_ = R0 * (0.62 + 0.62 * edge) * grow - r - dry * R0 * (0.5 + 0.9 * vnoise3(vec3(q.xz * 5.0, 3.0)));
            float cov = smoothstep(0.0, 0.05, in_) * uPoolK[i].w;
            if (cov < 0.004) continue;
            float front = t * 3.6, amp = 0.34 * exp(-t * 1.7) * smoothstep(front + 0.25, front - 0.25, r);
            vec2 rip = a * cos(r * 15.0 - t * 22.0) * amp;
            float bev = 1.0 - smoothstep(0.0, 0.11, in_);
            vec3 m = normalize(vec3(rip.x, 1.0, rip.y) + vec3(a.x, 0.0, a.y) * bev * 0.9 + 0.035 * vec3(sin(q.z * 6.0 + uTime * 1.3), 0.0, sin(q.x * 5.0 - uTime * 1.1)));
            vec3 Rf = reflect(rd, m); Rf.y = abs(Rf.y) + 0.01;
            float fr = 0.32 + 0.68 * pow(1.0 - max(dot(m, -rd), 0.0), 3.0);
            vec3 under = lin(textureLod(uScene, clamp(uv + m.xz * 0.05 / max(dist * 0.25, 1.0), uTexel, 1.0 - uTexel), 0.0).rgb) * 0.30;
            vec3 liq = under * mix(vec3(1.0), uColor1, 0.4) + sky(Rf, 0.5) * fr * 1.75 + mix(uColor1, vec3(1.0), 0.4) * (bev * 0.10 + max(rip.x * a.x + rip.y * a.y, 0.0) * 0.16);
            c = mix(c, liq, cov * 0.97);
        }

        // a wave of sky light from a kill: the sky's pattern flares where the front passes, then sinks back
        for (int i = 0; i < uWaves; i++) {
            vec3 q = P - uWave[i].xyz;
            float r = length(q), w = uWaveK[i].w;
            float x = (r - uWave[i].w) / w;
            float front = exp(-x * x * (x > 0.0 ? 6.0 : 0.55)) * uWaveK[i].x;            // sharp ahead, long soft tail behind
            float near = exp(-r * r / max(uWaveK[i].z * uWaveK[i].z, 1e-3)) * uWaveK[i].y;
            if (front + near < 0.003) continue;
            vec3 pat = skyGobo((P + uCamBig).xz * 2.0, 1.5);
            float lp = luma(pat) / max(luma(sky(vec3(0.0, 1.0, 0.0), 6.0)), 0.02);
            float face = 0.35 + 0.65 * max(dot(n, normalize(vec3(0.0, 0.6, 0.0) - q)), 0.0) + 0.25 * max(n.y, 0.0);
            vec3 lit = mix(uColor1, vec3(1.0), 0.06 + 0.22 * exp(-abs(x) * 3.0));
            c += (lin(src) * 1.6 + 0.02) * lit * face * (front * (0.25 + 0.85 * min(lp, 2.5)) + near * 1.6);
        }

        // 4. horizon melts into the same sky pixel that would be behind it
        float m = 1.0 - exp(-pow(dist / max(uRange, 1.0), 2.4) * 3.2);
        m *= uMelt;
        vec3 fd = normalize(vec3(rd.x, max(rd.y, 0.0) * 0.8 + 0.012, rd.z));
        vec3 fogC = mix(sky(fd, 2.0), sky(fd, 4.0), smoothstep(1.0, 0.3, m));
        c = mix(c, fogC, m);
    }

    float T = isSky ? 220.0 : dist;
    float ign0 = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));

    // 5. ground mist: a thin layer that pools at foot height, drifts, and is lit by the sky behind it
    float veil = 0.0;
    if (uMist > 0.001) {
        const int MS = 6;
        float H = 1.9, far = min(T, 64.0), tau = 0.0;
        float t0 = 0.0, t1 = far;
        float top = uMistY + 6.5;                      // skip the part of the ray above the layer
        if (rd.y > 1e-4) t1 = min(t1, top / rd.y);
        else if (rd.y < -1e-4 && top < 0.0) t0 = min(top / rd.y, far);
        if (t1 > t0) {
            float seg = (t1 - t0) / float(MS);
            for (int i = 0; i < MS; i++) {
                float t = t0 + (float(i) + ign0) * seg;
                vec3 q = rd * t;
                float h = max(q.y - uMistY, 0.0);
                vec3 w = q + uCamBig;
                float n1 = vnoise3(vec3(w.x, w.y * 2.0, w.z) * 0.125 + vec3(uTime * 0.045, uTime * 0.02, uTime * 0.03));
                float n2 = vnoise3(vec3(w.x, w.y * 2.0, w.z) * 0.375 + vec3(-uTime * 0.05, 0.0, uTime * 0.07));
                float d1 = smoothstep(0.30, 0.85, n1 * 0.68 + n2 * 0.32);
                tau += exp(-h / H) * (0.10 + 1.25 * d1 * d1) * smoothstep(1.5, 11.0, t) * seg;
            }
            veil = (1.0 - exp(-tau * 0.075)) * uMist;
            vec3 glow = sky(normalize(vec3(rd.x, abs(rd.y) * 0.5 + 0.16, rd.z)), 4.0) * 0.80 + sky(vec3(0.0, 1.0, 0.0), 6.0) * 0.45;
            c = mix(c, glow, veil * 0.85);
        }
    }

    // 6. shafts: true volumes, solved exactly per pixel, so they sit in the world and light what they land on
    if (uShafts > 0.001) {
        vec2 base = floor(uCamBig.xz / CELL);
        vec3 A = normalize(SHAFT), sum = vec3(0.0);
        float a = 1.0 - dot(rd, A) * dot(rd, A);
        vec3 rp = rd - A * dot(rd, A);
        for (int k = 0; k < 9; k++) {
            vec2 cell = base + vec2(float(k % 3) - 1.0, float(k / 3) - 1.0);
            vec2 id = mod(cell, 192.0);
            float h0 = hash12(id + 3.1), h1 = hash12(id + 17.7), h2 = hash12(id + 41.3);
            float live = smoothstep(0.35, 0.95, 0.5 + 0.5 * sin(uTime * (0.05 + 0.05 * h2) + h0 * 40.0));
            if (live < 0.01) continue;
            vec2 at = (cell + 0.2 + 0.6 * vec2(h0, h1)) * CELL;
            vec3 o = vec3(uCamBig.x - at.x, -uMistY, uCamBig.z - at.y);        // camera seen from the foot of the beam
            float s = 0.8 + 2.2 * h2 * h2;
            vec3 op = o - A * dot(o, A);
            float tc = -dot(op, rp) / max(a, 1e-4);
            vec3 cp = op + rp * tc;
            float d2 = dot(cp, cp) / (s * s);
            if (d2 > 9.0) continue;
            float sq = sqrt(max(a, 1e-4)) / s;
            float len = (erfA((T - tc) * sq) - erfA(-tc * sq)) * 0.886 / sq;
            float tn = clamp(tc, 0.0, T);
            vec3 wp = rd * tn + uCamBig;
            float hgt = max(rd.y * tn - uMistY, 0.0);
            float dust = vnoise3(vec3(wp.x * 0.75, wp.y * 0.25 + uTime * 0.10, wp.z * 0.75));
            float strand = vnoise3(vec3((wp.x - wp.y * SHAFT.x) * 2.5, uTime * 0.05, (wp.z - wp.y * SHAFT.z) * 2.5));
            float fade = exp(-hgt / 24.0) * smoothstep(CELL * 1.5, CELL * 0.8, length(o.xz)) * live;
            vec3 tint = mix(uColor1, vec3(1.0), 0.14) * (0.34 + 1.8 * luma(skyGobo(at, 3.0)));
            sum += tint * exp(-d2) * len * fade * (0.25 + 1.9 * dust * strand);
            if (!isSky) {
                vec3 pp = op + rp * T;
                float pool = exp(-dot(pp, pp) / (s * s * 1.25)) * live * smoothstep(CELL * 1.5, CELL * 0.8, length(o.xz));
                c += (lin(src) * 1.4 + 0.035) * tint * pool * 3.2 * uShafts * (1.0 - 0.6 * veil);
            }
        }
        c += sum / (1.0 + 0.10 * luma(sum)) * 0.17 * uShafts;
    }
    if (uRelight > 0.0 || uShafts > 0.0 || uMist > 0.0) c = (isSky && uShafts <= 0.0 && uMist <= 0.0) ? c : shoulder(c);
    else if (!isSky) c = max(lin(src), shoulder(c));       // only a kill wave is running: leave the rest of the picture alone

    // 7. rays and flare, only for skies that have a sun
    if (uSun.z > 0.001) {
        vec2 to = uSun.xy - uv;
        float ign = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
        float acc = 0.0, wsum = 0.0;
        const int RAYS = 18;
        float span = min(1.0, 0.75 / max(length(to * vec2(uSun.w, 1.0)), 1e-3));
        for (int i = 0; i < RAYS; i++) {
            float k = (float(i) + ign) / float(RAYS);
            vec2 q = uv + to * k * span;
            float w = 1.0 - k * 0.55;
            if (q.x > 0.0 && q.x < 1.0 && q.y > 0.0 && q.y < 1.0) {
                float s = step(0.99999, depthAt(q));
                vec2 sv = (q - uSun.xy) * vec2(uSun.w, 1.0);
                acc += s * w * exp(-dot(sv, sv) * 5.0);
            }
            wsum += w;
        }
        float a2 = length(to * vec2(uSun.w, 1.0));
        float shaft = acc / wsum;
        vec2 dv = to * vec2(uSun.w, 1.0);
        float ph = atan(dv.y, dv.x);
        float spokes = 0.55 + 0.45 * sin(ph * 9.0 + sin(ph * 4.0 + uTime * 0.11) * 1.7) * sin(ph * 5.0 - uTime * 0.07);
        c += uSunCol * shaft * uSun.z * (0.09 + 0.50 * spokes * exp(-a2 * 2.0)) * (isSky ? 0.55 : 1.0);

        vec2 axis = vec2(0.5) - uSun.xy;
        vec3 g = vec3(0.0);
        const float GP[5] = float[5](0.55, 0.95, 1.22, 1.55, 1.95);
        const float GS[5] = float[5](0.040, 0.075, 0.032, 0.115, 0.060);
        for (int i = 0; i < 5; i++) {
            vec2 q = (uv - (uSun.xy + axis * GP[i])) * vec2(uSun.w, 1.0);
            float h = hexa(q) / GS[i];
            float body = smoothstep(1.0, 0.94, h), rim = smoothstep(0.80, 0.97, h) * body;
            g += mix(uColor2, uSunCol, 0.35 + 0.13 * float(i)) * (body * 0.035 + rim * 0.075);
        }
        float vis = vSunOpen * uSun.z;
        c += g * vis;
        c += uSunCol * vis * (0.05 * exp(-abs(dv.y) * 60.0) * exp(-abs(dv.x) * 2.2));
    }

    c = srgb(c);
    c += (hash12(gl_FragCoord.xy) + hash12(gl_FragCoord.xy + 71.3) - 1.0) / 255.0;
    fragColor = vec4(c, 1.0);
}
