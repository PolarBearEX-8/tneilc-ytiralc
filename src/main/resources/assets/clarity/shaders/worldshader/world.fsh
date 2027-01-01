in vec2 uv;
out vec4 fragColor;

uniform sampler2D uLoA;
uniform sampler2D uLoB;
uniform sampler2D uHeight;
uniform vec2  uLoSize;
uniform int   uWorld;
uniform vec4  uSunScreen;
uniform float uShadowK, uRayK, uFogK, uFogSun;
uniform float uWet;
uniform float uPuddles;
uniform float uRipples;
uniform float uGloss;
uniform int   uSsrSteps;
uniform vec3  uSkyZenith, uSkyHorizon;
uniform vec3  uWaterTint;
uniform vec2  uHmOff;
uniform float uHmCamY;
uniform float uHmSize;
uniform int   uUseHeight;
uniform float uCover;
uniform vec3  uCoverCol;
uniform int   uCoverKind;
uniform float uSparkle, uCoverSides, uBlueShadows;
uniform vec2  uWindDir;
uniform float uFreeze;
uniform float uHaze;
uniform vec3  uHazeCol;
uniform float uMist, uMistHeight, uMistDrift;
uniform vec3  uMistCol;
uniform float uFlash;
uniform vec3  uFlashCol;
uniform float uRainNow;
uniform float uRainTime, uRainSpeed, uRainDensity;
uniform vec2  uRainCell, uRainFrac;
uniform vec2  uWindVel;
uniform float uWaterK;
uniform vec2  uWaterWind;
uniform float uWaterTime;
uniform int   uWakeN;
uniform vec4  uWake[48];
uniform float uWakeY[48];
#define MAX_LAMPS 64
uniform sampler2D uLampTex;
uniform vec4  uAirRect[MAX_LAMPS];
uniform vec4  uLightRect[MAX_LAMPS];
uniform int   uLampCount;
uniform float uLampReach;
uniform float uNight, uSkyNight, uKeepBright;
uniform vec3  uMoonCol;
uniform int   uPoleStyle;
uniform float uLampRadius, uConeCos, uConeSoft, uArmLen;
uniform float uBeams, uDust, uFogBoost, uGlare, uStreaks, uLampWet;
uniform float uGlossK;
uniform float uGlossGrain;
uniform float uGlossWalls;
uniform float uGlossDark;
uniform int   uLightMode;
uniform sampler3D uLightVol;
uniform vec3  uLvOrigin;
uniform vec3  uLvWrap;
uniform vec3  uLvSize;
uniform float uSkyBright;
uniform float uUserGamma;
uniform vec3  uTorchPos;
uniform vec3  uTorchDir;
uniform vec3  uTorchCol;
uniform float uTorchRange, uTorchSpill, uTorchHot, uTorchShadows;
uniform float uMoonFloor;
uniform vec3  uMoonTint;

#ifdef CL_WORLD
uniform vec3  uSunCol;
uniform vec3  uSkyUp, uSkyHor;
uniform vec3  uBounce;
uniform vec3  uBlockCol;
uniform vec3  uFogAmb;
uniform float uRelight;
uniform float uEmitK;
uniform float uVSky, uVBlock, uVGamma;
uniform float uVsOpen;
uniform int   uLvOn;
uniform vec3  uBetaR;
uniform float uBetaM;
uniform float uAtmoH;
uniform float uCone;
uniform float uSvEdge;
uniform float uDim;
uniform int   uMood;
uniform sampler2D uCaustic;
uniform float uCaustK, uShaftK;
uniform vec3  uWaterCol, uDeepCol;

float lmc(float l) { return l / (4.0 - 3.0 * l); }

vec3 vanLm(float s, float b) {
    float bb = lmc(b) * uVBlock, sb = lmc(s) * uVSky;
    vec3 c = vec3(bb, bb * ((bb * 0.6 + 0.4) * 0.6 + 0.4), bb * (bb * bb * 0.6 + 0.4)) + vec3(sb);
    c = clamp(c, 0.0, 1.0);
    c = mix(c, 1.0 - pow(1.0 - c, vec3(4.0)), uVGamma);
    return clamp(mix(c, vec3(0.75), 0.04), 0.0, 1.0);
}

float faceShade(vec3 n) { return n.y > 0.5 ? 1.0 : n.y < -0.5 ? 0.5 : abs(n.z) > 0.5 ? 0.8 : 0.6; }
float entityShade(vec3 n) {
    const vec3 L0 = vec3(0.16129, 0.80645, -0.56452), L1 = vec3(-0.16129, 0.80645, 0.56452);
    return clamp(0.4 + 0.6 * (max(dot(n, L0), 0.0) + max(dot(n, L1), 0.0)), 0.0, 1.0);
}

vec3 softNormal(vec3 P, vec3 rd, vec3 n0) {
    vec3 acc = n0 * 2.0;
    for (int i = 0; i < 4; i++) {
        vec2 o = vec2(i == 0 ? 2.0 : i == 1 ? -2.0 : 0.0, i == 2 ? 2.0 : i == 3 ? -2.0 : 0.0) * uTexel;
        float sd = (1.0 - texture(uDepth, uv + o).r);
        vec3 Q = posAt(uv + o, sd);
        if (sd >= 0.99999 || abs(length(Q) - length(P)) > 0.25 + length(P) * 0.02) continue;
        acc += normalAt(uv + o, Q, rd, uTexel);
    }
    vec3 n = normalize(acc);
    return dot(n, -rd) < 0.05 ? normalize(n - rd * (0.05 - dot(n, -rd))) : n;
}

void loFilter(float dist, float pxW, out vec4 A, out vec4 B) {
    vec2 p = uv * uLoSize - 0.5;
    ivec2 c = ivec2(floor(p + 0.5));
    ivec2 mx = ivec2(uLoSize) - 1;
    float loPx = pxW * (1.0 / uTexel.x) / uLoSize.x;
    float blk = texelFetch(uLoB, clamp(c, ivec2(0), mx), 0).g * 16.0;
    float sig = clamp(blk * uCone * 1.6 / max(loPx, 1e-4), 0.5, 1.5);
    float kd = 1.0 / (0.08 + dist * 0.025);
    vec4 aS = vec4(0.0), bS = vec4(0.0);
    float wSh = 0.0, wSm = 0.0;
    for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) {
        ivec2 q = clamp(c + ivec2(i, j), ivec2(0), mx);
        vec4 a = texelFetch(uLoA, q, 0), b = texelFetch(uLoB, q, 0);
        vec2 d = vec2(c + ivec2(i, j)) - p;
        float dz = exp(-abs(a.a * 256.0 - dist) * kd);
        float r2 = dot(d, d);
        float ws = exp(-r2 / (2.0 * sig * sig)) * dz + 1e-5;
        float wm = exp(-r2 * 0.55) * dz + 1e-5;
        aS += vec4(a.r * ws, a.g * wm, a.b * wm, 0.0);
        bS += vec4(b.r, b.g, b.b, 0.0) * wm;
        wSh += ws; wSm += wm;
    }
    A = vec4(aS.r / wSh, aS.g / wSm, aS.b / wSm, dist / 256.0);
    B = vec4(bS.rgb / wSm, 1.0);
}

vec3 worldLight(vec3 srcLin, vec3 src, vec3 P, vec3 n, vec3 rd, float dist, bool isBlock, vec4 A, out float emit) {
    vec3 L = normalize(uLightDir);
    float s = 1.0, b = 0.0, own = 0.0;
    if (uLvOn == 1) {
        vec3 rel = P + n * (isBlock ? 0.5 : 0.3) - uLvOrigin;
        vec3 t = rel / uLvSize;
        vec3 e = smoothstep(vec3(0.0), vec3(0.06), t) * smoothstep(vec3(1.0), vec3(0.94), t);
        float inside = e.x * e.y * e.z;
        vec2 bs = texture(uLightVol, (rel + uLvWrap) / uLvSize).rg;
        s = mix(1.0, bs.g, inside);
        b = bs.r * inside;
        vec3 cc = floor(P - n * 0.15 - uLvOrigin) + 0.5;
        own = texture(uLightVol, (cc + uLvWrap) / uLvSize).r * inside;
    }
    float mxc = max(src.r, max(src.g, src.b)), mnc = min(src.r, min(src.g, src.b));
    emit = smoothstep(0.80, 0.95, own) * smoothstep(0.45, 0.8, mxc) * smoothstep(0.02, 0.2, mxc - mnc + 0.08 * step(0.9, mxc));

    vec3 lm = vanLm(s, b);
    float shadeV = isBlock ? faceShade(n) : mix(0.8, entityShade(n), 0.5);
    vec3 V = pow(lm * shadeV, vec3(2.2));
    vec3 Vs = pow(vanLm(s, 0.0), vec3(2.2));
    vec3 Vb = max(pow(lm, vec3(2.2)) - Vs, 0.0);

    float ndl = dot(n, L);
    float lit = isBlock ? clamp(ndl, 0.0, 1.0) : clamp((ndl + 0.35) / 1.35, 0.0, 1.0) * 0.85;
    float hd = length(P.xz);
    float sh = clamp(A.r, 0.0, 1.0) * (1.0 - smoothstep(uSvEdge * 0.78, uSvEdge * 0.96, hd));
    sh = clamp(sh * uShadowK, 0.0, 1.0);
    float sunGate = smoothstep(0.2, 0.55, s);
    vec3 Esun = uSunCol * lit * (1.0 - sh) * sunGate * (1.0 - uDim);
    float up = n.y;
    vec3 Esky = mix(uSkyHor, uSkyUp, clamp(up * 0.5 + 0.5, 0.0, 1.0)) * (0.5 + 0.5 * up) + uBounce * (0.5 - 0.5 * up);
    Esky *= A.g;
    vec3 E = Esun + Esky * Vs * (1.0 - uDim) + Vb * uBlockCol * (b * b * 1.3) * mix(1.0, A.g, 0.5) + pow(vanLm(0.0, 0.0), vec3(2.2)) * 0.6;
    vec3 R = min(E / max(V, vec3(0.004)), vec3(6.0));
    float k = uRelight * (isBlock ? 1.0 : 0.85) * (1.0 - emit) * (1.0 - uDim * 0.7);
    vec3 c = srcLin * mix(vec3(1.0), R, k);
    if (uDim > 0.5) c *= mix(1.0, A.g, 0.6 * uRelight);
    return c + srcLin * emit * uEmitK * 2.5;
}

float hg(float c, float g) { return (1.0 - g * g) / (12.566371 * pow(1.0 + g * g - 2.0 * g * c, 1.5)); }

float airDepth(float h0, float dy, float t, float H) {
    float a = exp(-max(h0, -40.0) / H);
    float k = dy * t / H;
    return a * t * (abs(k) > 1e-3 ? (1.0 - exp(-k)) / k : 1.0 - 0.5 * k);
}

vec3 atmosphere(vec3 col, vec3 rd, float dist, bool sky, vec4 A, vec4 B) {
    vec3 L = normalize(uLightDir);
    float cosT = dot(rd, L);
    float t = sky ? 900.0 : dist;
    float dR = airDepth(uAtmoH, rd.y, t, 140.0), dM = airDepth(uAtmoH, rd.y, t, 45.0);
    vec3 tauR = uBetaR * dR * (sky ? 0.04 : 1.0);
    float tauM = uBetaM * dM * (sky ? 0.12 : 1.0);
    vec3 Tr = exp(-tauR);
    float Tm = exp(-tauM);
    vec3 sunIn = uSunCol * (1.0 - uDim);
    vec3 inR = (1.0 - Tr) * (mix(uSkyHor, uSkyUp, 0.6) * uVsOpen * 1.2 + sunIn * 0.06 * (1.0 + cosT * cosT));
    vec3 inM = (1.0 - Tm) * (uFogAmb * 0.9 + sunIn * (hg(cosT, 0.76) * 3.2 + 0.05));
    col = col * Tr * Tm + inR * Tm + inM;
    float T = A.b;
    float phase = hg(cosT, 0.78) * 0.85 + 0.15 / 12.566371;
    col = col * T + (1.0 - T) * (uFogAmb + sunIn * hg(cosT, 0.6) * 0.8 * uFogSun);
    col += sunIn * B.r * phase * 12.566371 * uRayK * (sky ? 0.35 : 1.0);
    col += sunIn * B.b * uRayK * 0.35 * uSunScreen.z * uSunScreen.w;
    return col;
}

vec3 drowned(vec3 col, vec3 P, vec3 n, vec3 rd, float dist, bool sky, vec4 A, vec4 B) {
    vec3 W = P + uCamPos;
    float lit = 0.16 + 0.84 * uDay;
    if (sky) {
        float up = max(rd.y, 0.02);
        vec2 s = rd.xz / up * 26.0 + uCamPos.xz;
        float shine = texture(uCaustic, s * 0.021).r * 0.65 + texture(uCaustic, s * 0.0093 + 0.37).r * 0.5;
        float window = smoothstep(0.10, 0.85, rd.y);
        vec3 sunIn = uSunCol * pow(max(dot(rd, normalize(uLightDir)), 0.0), 22.0);
        col = uWaterCol * (0.10 + shine * window * 0.9) * lit + mix(uWaterCol, vec3(1.0), 0.45) * sunIn * (0.35 + shine * 0.9);
        return mix(uDeepCol * 0.5 * lit, col, smoothstep(-0.35, 0.25, rd.y));
    }
    float ca = texture(uCaustic, (W.xz * 0.42 + W.y * 0.21 * vec2(1.0, 0.6)) * 0.125).r;
    float open = mix(1.0, 0.45, A.r) * mix(0.35, 1.0, uDay);
    col *= mix(1.0, 0.55, min(uCaustK, 1.0)) + ca * 2.6 * uCaustK * max(n.y * 0.6 + 0.4, 0.15) * open;
    vec3 ab = exp(-min(dist, 90.0) * (vec3(0.15) - min(uWaterCol, vec3(1.0)) * 0.11));
    vec3 body = mix(uDeepCol, uWaterCol, smoothstep(-0.55, 0.45, rd.y)) * (0.10 + 0.24 * smoothstep(-0.3, 0.9, rd.y)) * lit;
    col = col * ab * mix(vec3(1.0), uWaterCol * 1.5, 0.5) + body * (1.0 - ab);
    return col;
}

vec3 drownedAir(vec3 rd, float dist, vec4 B) {
    vec3 add = uWaterCol * B.r * 0.055 * uShaftK * uDay * (0.55 + max(rd.y + 0.3, 0.0)) * (0.5 + 1.2 * pow(max(dot(rd, normalize(uLightDir)), 0.0), 3.0));
    for (int i = 0; i < 5; i++) {
        float t = 1.5 + float(i) * 1.7;
        if (t > dist) break;
        vec3 g = (rd * t + uCamPos + vec3(sin(uTime * 0.2 + float(i)), uTime * 0.12, 0.0)) * 2.2;
        vec3 id = floor(g), ff = fract(g) - 0.5;
        float h = hash13(id);
        if (h > 0.74) add += uWaterCol * smoothstep(0.075, 0.0, length(ff - (vec3(hash13(id + 7.1), hash13(id + 3.7), h) - 0.5) * 0.6)) * 0.55 * (0.2 + 0.8 * uDay);
    }
    return add;
}

vec3 skyLight(vec3 col, vec3 src, vec3 rd) {
    vec3 L = normalize(uLightDir);
    float c = dot(rd, L);
    float disc = smoothstep(0.9962, 0.9993, c) * smoothstep(0.55, 0.9, luma(src));
    vec3 sunIn = uSunCol * (1.0 - uDim);
    col = max(mix(vec3(luma(col)), col, 1.15), 0.0) * 1.3;
    col += (col * 0.3 + sunIn * 0.7) * disc * 12.0 * smoothstep(0.0, 0.3, uDay);
    col += sunIn * hg(c, 0.9) * 0.06;
    return col;
}
#endif

#ifdef CL_RAIN
const float RAIN_CELL = 0.5;
const float RAIN_H = 30.0;
uint rpcg(uint v) { uint s = v * 747796405u + 2891336453u; uint w = ((s >> ((s >> 28u) + 4u)) ^ s) * 277803737u; return (w >> 22u) ^ w; }
vec4 rainStream(ivec2 c, int layer, out float speedK) {
    uint v = rpcg(uint(c.x & 0xFFFF) | (uint(c.y & 0xFFFF) << 16u));
    v = rpcg(v + uint(layer) * 2654435769u);
    uint a = rpcg(v), b = rpcg(a), d = rpcg(b), e = rpcg(d);
    const float K = 1.0 / 4294967296.0;
    speedK = 0.9 + 0.2 * float(e) * K;
    return vec4(0.12 + 0.76 * float(a) * K, 0.12 + 0.76 * float(b) * K, float(d) * K, float(v) * K);
}
float rainCycle(float phase, float speedK, out float period) {
    period = RAIN_H / (uRainSpeed * speedK);
    return fract(uRainTime / period + phase);
}

vec2 waterTilt(vec2 rel, float px, float rainK, float windK, out float crest) {
    vec2 tilt = vec2(0.0);
    crest = 0.0;
    if (uRainDensity > 0.001 && rainK > 0.001) {
        const float C = 0.32;
        const float K = 118.0;
        float aa = exp(-pow(K * px / 2.2, 2.0));
        if (aa > 0.02) {
            vec2 q = (rel + uRainFrac) / RAIN_CELL;
            ivec2 base = ivec2(floor(q));
            int layers = int(ceil(uRainDensity));
            for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) {
                ivec2 off = base + ivec2(i, j);
                ivec2 cell = ivec2(uRainCell) + off;
                for (int l = 0; l < 4; l++) {
                    if (l >= layers) break;
                    float sk;
                    vec4 st = rainStream(cell, l, sk);
                    if (st.w >= uRainDensity - float(l)) continue;
                    float T;
                    float u = rainCycle(st.z, sk, T);
                    float tau = u * T;
                    if (tau > 1.4) continue;
                    vec2 c = (vec2(off) + st.xy) * RAIN_CELL - uRainFrac;
                    vec2 d = rel - c;
                    float r = length(d);
                    float R = C * tau + 0.006;
                    float w = 0.014 + 0.045 * tau;
                    float x = r - R;
                    float env = exp(-x * x / (w * w));
                    float amp = exp(-tau * 2.4) * (0.65 + 0.35 * st.w) / sqrt(1.0 + r * 16.0);
                    float slope = amp * env * (K * cos(K * x) - 2.0 * x / (w * w) * sin(K * x));
                    vec2 dir = d / max(r, 1e-4);
                    tilt += dir * slope * 0.0036 * aa;
                    float dimple = exp(-tau * 22.0) * exp(-r * r / 0.0005);
                    tilt -= dir * dimple * 0.35;
                    crest += env * amp * aa;
                }
            }
            vec2 q2 = (rel + uRainFrac) / (RAIN_CELL * 0.5);
            ivec2 b2 = ivec2(floor(q2));
            float microAA = exp(-pow(K * 1.4 * px / 2.2, 2.0));
            if (microAA > 0.02) for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) {
                ivec2 off = b2 + ivec2(i, j);
                ivec2 cell = ivec2(uRainCell) * 2 + off;
                float sk;
                vec4 st = rainStream(cell, 7, sk);
                if (st.w >= min(1.0, uRainDensity * 1.4)) continue;
                float T;
                float u = rainCycle(st.z, sk * 1.37, T);
                float tau = u * T;
                if (tau > 0.9) continue;
                vec2 c = (vec2(off) + st.xy) * RAIN_CELL * 0.5 - uRainFrac;
                vec2 d = rel - c;
                float r = length(d);
                float x = r - (C * 0.9 * tau + 0.004);
                float w = 0.010 + 0.035 * tau;
                float env = exp(-x * x / (w * w));
                float amp = exp(-tau * 3.4) * 0.45 / sqrt(1.0 + r * 20.0);
                float Km = K * 1.4;
                float slope = amp * env * (Km * cos(Km * x) - 2.0 * x / (w * w) * sin(Km * x));
                tilt += d / max(r, 1e-4) * slope * 0.0035 * microAA;
                crest += env * amp * microAA * 0.5;
            }
            tilt *= rainK;
            crest *= rainK;
        }
    }
    float wv = length(uWindVel);
    if (wv > 0.05 && windK > 0.001) {
        vec2 wd = uWindVel / wv;
        vec2 W = rel + uCamPos.xz;
        float patchy = smoothstep(0.28, 0.85, vnoise2((W - uWindVel * uRainTime * 0.85) * 0.35));
        float strength = min(1.0, wv / 4.0) * (0.25 + 0.75 * patchy) * windK;
        for (int k = 0; k < 3; k++) {
            float fk = float(k);
            float a = (fk - 1.0) * 0.38 + 0.15 * sin(uRainTime * 0.2 + fk);
            vec2 dk = vec2(wd.x * cos(a) - wd.y * sin(a), wd.x * sin(a) + wd.y * cos(a));
            float lambda = 0.15 / (1.0 + fk * 0.75);
            float Kw = 6.2831853 / lambda;
            float aa = exp(-pow(Kw * px / 2.2, 2.0));
            float ph = Kw * (dot(W, dk) - (0.28 + 0.08 * fk) * uRainTime) + fk * 1.7;
            float amp = 0.0011 * lambda * 10.0;
            tilt += dk * cos(ph) * amp * Kw * strength * aa;
            crest += max(0.0, sin(ph)) * strength * aa * 0.3;
        }
    }
    return tilt;
}

vec2 columnAt(vec3 P) {
    if (uUseHeight == 0) return vec2(0.0, 0.0);
    ivec2 hp = ivec2(floor(P.xz + uHmOff));
    int size = int(uHmSize);
    if (hp.x < 0 || hp.y < 0 || hp.x >= size || hp.y >= size) return vec2(0.0, 0.0);
    vec2 t = texelFetch(uHeight, hp, 0).rg;
    return vec2(P.y + uHmCamY - t.r, t.g);
}

float dipAt(vec3 P) {
    if (uUseHeight == 0) return 0.0;
    vec2 tc = (P.xz + uHmOff) / uHmSize;
    if (tc.x < 0.02 || tc.y < 0.02 || tc.x > 0.98 || tc.y > 0.98) return 0.0;
    float e = 1.0 / uHmSize;
    float h0 = texture(uHeight, tc).r;
    float hn = texture(uHeight, tc + vec2(e, 0.0)).r + texture(uHeight, tc - vec2(e, 0.0)).r
             + texture(uHeight, tc + vec2(0.0, e)).r + texture(uHeight, tc - vec2(0.0, e)).r;
    return clamp((hn * 0.25 - h0), 0.0, 1.0);
}

float exposed(vec3 P) {
    if (uUseHeight == 0) return 1.0;
    ivec2 hp = ivec2(floor(P.xz + uHmOff));
    int size = int(uHmSize);
    if (hp.x < 0 || hp.y < 0 || hp.x >= size || hp.y >= size) return 1.0;
    float top = texelFetch(uHeight, hp, 0).r;
    return smoothstep(-0.9, -0.4, P.y + uHmCamY - top);
}

vec4 reflectRay(vec3 P, vec3 R, float dist) {
    float maxD = 40.0;
    vec4 c0 = uViewProj * vec4(P, 1.0), c1 = uViewProj * vec4(P + R * maxD, 1.0);
    if (c1.w < 0.05) {
        float t = (c0.w - 0.05) / max(c0.w - c1.w, 1e-4);
        c1 = mix(c0, c1, t * 0.98);
    }
    float prevT = 0.0;
    for (int i = 1; i <= 64; i++) {
        if (i > uSsrSteps) break;
        float t = float(i) / float(uSsrSteps);
        t = t * (0.4 + 0.6 * t);
        vec4 c = mix(c0, c1, t);
        vec3 ndc = c.xyz / c.w;
        vec2 suv = ndc.xy * 0.5 + 0.5;
        if (suv.x < 0.0 || suv.y < 0.0 || suv.x > 1.0 || suv.y > 1.0) break;
        float sd = (1.0 - texture(uDepth, suv).r);
        if (sd < ndc.z * 0.5 + 0.5 && sd < 0.99999) {
            float a = prevT, b = t;
            for (int k = 0; k < 4; k++) {
                float m = (a + b) * 0.5;
                vec4 cm = mix(c0, c1, m);
                vec3 nm = cm.xyz / cm.w;
                if ((1.0 - texture(uDepth, nm.xy * 0.5 + 0.5).r) < nm.z * 0.5 + 0.5) b = m; else a = m;
            }
            vec4 cb = mix(c0, c1, b);
            vec3 nb = cb.xyz / cb.w;
            vec2 huv = nb.xy * 0.5 + 0.5;
            vec3 ph = posAt(huv, (1.0 - texture(uDepth, huv).r));
            float hitLin = length(ph), rayLin = length(P + R * maxD * b);
            if (rayLin - hitLin > 1.0 + maxD * b * 0.08) break;
            if (dot(normalAt(huv, ph, normalize(ph), uTexel), R) > 0.2) break;
            vec2 e = smoothstep(vec2(0.0), vec2(0.16), huv) * smoothstep(vec2(1.0), vec2(0.84), huv);
            return vec4(pow(texture(uScene, huv).rgb, vec3(2.2)), e.x * e.y);
        }
        prevT = t;
    }
    return vec4(0.0);
}

vec4 lampTx(int i, int k) { return texelFetch(uLampTex, ivec2(k, i), 0); }

bool outside(vec4 r) { return uv.x < r.x || uv.y < r.y || uv.x > r.z || uv.y > r.w; }

void setBit(inout uint m0, inout uint m1, int i) { if (i < 32) m0 |= 1u << uint(i); else m1 |= 1u << uint(i - 32); }
int popLow(inout uint m0, inout uint m1) {
    bool lo = m0 != 0u;
    uint m = lo ? m0 : m1;
    uint b = m & (~m + 1u);
    if (lo) m0 ^= b; else m1 ^= b;
    return int(log2(float(b)) + 0.5) + (lo ? 0 : 32);
}

float lampShadow(vec3 P, vec3 n, vec3 hd) {
    if (uUseHeight == 0) return 1.0;
    vec3 a = P + n * 0.3;
    vec3 d = hd - a;
    float vis = 1.0;
    int size = int(uHmSize);
    for (int s = 1; s <= 5; s++) {
        vec3 q = a + d * (float(s) / 6.0);
        ivec2 hp = ivec2(floor(q.xz + uHmOff));
        if (hp.x < 0 || hp.y < 0 || hp.x >= size || hp.y >= size) continue;
        float above = q.y + uHmCamY - texelFetch(uHeight, hp, 0).r;
        vis = min(vis, smoothstep(-0.7, 0.15, above));
    }
    return vis;
}

vec3 lampLight(vec3 P, vec3 n, vec3 rd, float wet, out vec3 spec) {
    vec3 sum = vec3(0.0);
    spec = vec3(0.0);
    float R = uLampRadius, R2 = R * R;
    float reach = R + uArmLen + 1.0;
    float soft = uConeSoft * 0.35 + 0.02;
    vec3 refl = reflect(rd, n);
    uint m0 = 0u, m1 = 0u;
    for (int i = 0; i < MAX_LAMPS; i++) {
        if (i >= uLampCount) break;
        if (outside(uLightRect[i])) continue;
        vec2 dB = P.xz - lampTx(i, 2).xz;
        if (dot(dB, dB) <= reach * reach) setBit(m0, m1, i);
    }
    while (m0 != 0u || m1 != 0u) {
        int i = popLow(m0, m1);
        vec4 LC = lampTx(i, 3);
        if (dot(LC.rgb, vec3(1.0)) <= 0.0005) continue;
        int heads = int(LC.w + 0.5);
        for (int k = 0; k < 2; k++) {
            if (k >= heads) break;
            vec3 hd = k == 0 ? lampTx(i, 1).xyz : lampTx(i, 6).xyz;
            vec3 toL = hd - P;
            float d2 = dot(toL, toL);
            if (d2 > R2) continue;
            vec3 l = toL * inversesqrt(max(d2, 1e-4));
            float spot = smoothstep(uConeCos - soft, uConeCos + soft * 0.6, l.y);
            if (uPoleStyle == 1) spot = mix(0.28, 1.0, spot);
            float win = 1.0 - d2 / R2; win *= win;
            float k0 = spot * win / (1.0 + d2 * 0.18);
            if (k0 < 1e-4) continue;
            k0 *= lampShadow(P, n, hd);
            sum += LC.rgb * k0 * (max(dot(n, l), 0.0) * 0.9 + 0.1);
            if (wet > 0.01) {
                float rl = max(dot(refl, l), 0.0);
                spec += LC.rgb * k0 * wet * (pow(rl, 48.0) * 4.0 + pow(rl, 7.0) * 0.35);
            }
        }
    }
    return sum * 5.5;
}

float capsuleHit(vec3 rd, vec3 pa, vec3 pb, float r) {
    vec3 ba = pb - pa, oa = -pa;
    float baba = dot(ba, ba), bard = dot(ba, rd), baoa = dot(ba, oa), rdoa = dot(rd, oa), oaoa = dot(oa, oa);
    float a = baba - bard * bard, b = baba * rdoa - baoa * bard, c = baba * oaoa - baoa * baoa - r * r * baba;
    float h = b * b - a * c;
    if (h >= 0.0) {
        float t = (-b - sqrt(h)) / a;
        float y = baoa + t * bard;
        if (y > 0.0 && y < baba) return t;
        vec3 oc = y <= 0.0 ? oa : -pb;
        b = dot(rd, oc); c = dot(oc, oc) - r * r; h = b * b - c;
        if (h > 0.0) return -b - sqrt(h);
    }
    return -1.0;
}

vec3 capsuleNormal(vec3 p, vec3 a, vec3 b, float r) {
    vec3 ba = b - a, pa = p - a;
    float h = clamp(dot(pa, ba) / dot(ba, ba), 0.0, 1.0);
    return (pa - h * ba) / r;
}

bool glareNear(vec4 G, vec2 dxy) {
    return G.w > 0.0 && (dot(dxy, dxy) < G.w * G.w * 100.0 || (abs(dxy.y) < G.w * 0.6 && abs(dxy.x) < G.w * 30.0));
}

void lampAir(vec3 rd, float tmax, bool sky, inout vec3 col, float jit) {
    float fog = clamp(uRainNow + uMist * 0.6 + uHaze, 0.0, 2.0);
    float density = 0.016 * uBeams * (1.0 + uFogBoost * fog * 3.0);
    float tanA = sqrt(max(1.0 - uConeCos * uConeCos, 0.0)) / max(uConeCos, 0.05);
    float aspect = uTexel.y / uTexel.x;
    bool glareOn = uGlare > 0.001;
    uint m0 = 0u, m1 = 0u;
    for (int i = 0; i < MAX_LAMPS; i++) {
        if (i >= uLampCount) break;
        if (outside(uAirRect[i])) continue;
        vec4 C = lampTx(i, 0);
        float tc = dot(C.xyz, rd);
        bool hit = tc > -C.w && dot(C.xyz, C.xyz) - tc * tc < C.w * C.w && tc - C.w < tmax;
        if (!hit && glareOn) {
            vec4 G = lampTx(i, 4);
            hit = glareNear(G, (uv - G.xy) * vec2(aspect, 1.0));
            if (!hit) { G = lampTx(i, 5); hit = glareNear(G, (uv - G.xy) * vec2(aspect, 1.0)); }
        }
        if (hit) setBit(m0, m1, i);
    }
    while (m0 != 0u || m1 != 0u) {
        int i = popLow(m0, m1);
        vec4 C = lampTx(i, 0);
        float tc = dot(C.xyz, rd);
        float perp2 = dot(C.xyz, C.xyz) - tc * tc;
        bool nearRay = tc > -C.w && perp2 < C.w * C.w && tc - C.w < tmax;
        vec4 G0 = lampTx(i, 4);
        vec2 d0 = (uv - G0.xy) * vec2(aspect, 1.0);
        bool nearGlare = glareOn && glareNear(G0, d0);
        vec4 LC = lampTx(i, 3);
        int heads = int(LC.w + 0.5);
        vec4 G1 = vec4(0.0); vec2 d1 = vec2(0.0);
        if (heads > 1) { G1 = lampTx(i, 5); d1 = (uv - G1.xy) * vec2(aspect, 1.0); nearGlare = nearGlare || (glareOn && glareNear(G1, d1)); }
        if (!nearRay && !nearGlare) continue;

        vec4 H0 = lampTx(i, 1), B = lampTx(i, 2);
        vec4 R6 = lampTx(i, 6);
        vec3 h0 = H0.xyz, h1 = heads > 1 ? R6.xyz : h0;
        float solid = R6.w;
        float H = H0.w;
        vec3 lc = LC.rgb;
        vec2 arm = vec2(cos(B.w), sin(B.w));

        if (nearRay) {
            if (uPoleStyle != 3) {
                float best = tmax; int mat = -1; vec3 nrm = vec3(0.0), hp = vec3(0.0), lightAt = h0;
                vec3 top = B.xyz + vec3(0.0, H, 0.0);
                float t = capsuleHit(rd, B.xyz, top, 0.085);
                if (t > 0.0 && t < best) { best = t; mat = 0; hp = rd * t; nrm = capsuleNormal(hp, B.xyz, top, 0.085); }
                if (uPoleStyle == 1) {
                    vec3 a0 = top + vec3(0.0, 0.05, 0.0), a1 = top + vec3(0.0, 0.62, 0.0);
                    t = capsuleHit(rd, a0, a1, 0.2);
                    if (t > 0.0 && t < best) { best = t; mat = 2; hp = rd * t; nrm = capsuleNormal(hp, a0, a1, 0.2); }
                } else {
                    for (int k = 0; k < 2; k++) {
                        if (k >= heads) break;
                        vec3 hd = k == 0 ? h0 : h1;
                        vec2 ad = k == 0 ? arm : -arm;
                        vec3 a1 = hd + vec3(0.0, 0.16, 0.0);
                        t = capsuleHit(rd, top, a1, 0.05);
                        if (t > 0.0 && t < best) { best = t; mat = 0; hp = rd * t; nrm = capsuleNormal(hp, top, a1, 0.05); }
                        vec3 q0 = hd + vec3(-ad.x * 0.3, 0.1, -ad.y * 0.3), q1 = hd + vec3(ad.x * 0.12, 0.1, ad.y * 0.12);
                        t = capsuleHit(rd, q0, q1, 0.15);
                        if (t > 0.0 && t < best) { best = t; mat = 1; hp = rd * t; nrm = capsuleNormal(hp, q0, q1, 0.15); lightAt = hd; }
                    }
                }
                if (mat >= 0) {
                    vec3 toL = lightAt - hp;
                    float dl = length(toL);
                    vec3 c = vec3(0.03, 0.032, 0.036);
                    c *= uMoonCol * 0.9 * (0.4 + 0.6 * max(nrm.y, 0.0)) + vec3(0.02);
                    c += lc * pow(max(dot(reflect(rd, nrm), toL / max(dl, 1e-3)), 0.0), 24.0) * 0.6;
                    c += lc * 0.05 / (1.0 + dl * dl * 2.0);
                    if (mat == 1 && nrm.y < -0.35) c = lc * 4.0 * smoothstep(-0.35, -0.8, nrm.y) + c;
                    if (mat == 2) c = mix(c, lc * 3.2, smoothstep(0.75, 0.3, abs(nrm.y)) * 0.9);
                    col = mix(col, c, solid);
                    if (solid > 0.5) tmax = best;
                }
            }

            if (uBeams > 0.001 && dot(lc, vec3(1.0)) > 0.0005) {
                for (int k = 0; k < 2; k++) {
                    if (k >= heads) break;
                    vec3 hd = k == 0 ? h0 : h1;
                    vec2 rxz = rd.xz;
                    float a = max(dot(rxz, rxz), 1e-4);
                    float tcx = dot(hd.xz, rxz) / a;
                    vec2 q = hd.xz - rxz * tcx;
                    float rmax = min(tanA * (H + 1.0), uLampRadius) + 0.2;
                    float dc2 = dot(q, q);
                    if (dc2 >= rmax * rmax) continue;
                    float hl = sqrt((rmax * rmax - dc2) / a);
                    float t0 = max(tcx - hl, 0.0), t1 = min(tcx + hl, tmax);
                    if (abs(rd.y) > 1e-4) {
                        float ya = (hd.y - 0.05) / rd.y, yb = (hd.y - H - 1.5) / rd.y;
                        t0 = max(t0, min(ya, yb)); t1 = min(t1, max(ya, yb));
                    }
                    if (t1 <= t0) continue;
                    float acc = 0.0;
                    for (int s = 0; s < 5; s++) {
                        float tt = mix(t0, t1, (float(s) + jit) / 5.0);
                        vec3 S = rd * tt - hd;
                        float dy = -S.y;
                        float cr = tanA * dy + 0.12;
                        float rr = length(S.xz);
                        float inside = smoothstep(cr, cr * (0.45 + 0.4 * uConeSoft), rr) * smoothstep(0.0, 0.5, dy);
                        if (inside <= 0.0) continue;
                        vec3 W = S + hd + uCamPos;
                        float motes = mix(1.0, 0.35 + 1.3 * vnoise2(W.xz * 2.2 + vec2(W.y * 1.7 + uTime * 0.4, uTime * 0.25)), uDust);
                        acc += inside * motes / (1.0 + dy * dy * 0.06) * (1.0 + 2.0 * exp(-rr * 3.0) * exp(-dy * 0.8));
                    }
                    float g = 0.55, cosT = dot(rd, normalize(hd));
                    float ph = (1.0 - g * g) / pow(1.0 + g * g - 2.0 * g * cosT, 1.5) * 0.4 + 0.25;
                    col += lc * acc * (t1 - t0) / 5.0 * density * ph;
                }
            }
        }

        if (nearGlare) {
            for (int k = 0; k < 2; k++) {
                if (k >= heads) break;
                vec4 G = k == 0 ? G0 : G1;
                vec2 dxy = k == 0 ? d0 : d1;
                if (!glareNear(G, dxy)) continue;
                vec3 hd = k == 0 ? h0 : h1;
                vec2 cuv = clamp(G.xy, vec2(0.001), vec2(0.999));
                float sd = (1.0 - texture(uDepth, cuv).r);
                float sceneD = sd >= 0.99999 ? 1e6 : length(posAt(cuv, sd));
                float vis = step(length(hd) - 0.45, sceneD);
                float r = length(dxy), size = G.w;
                float glow = exp(-(r * r) / (size * size)) * 1.6 + exp(-r / (size * 3.5)) * 0.22 * smoothstep(10.0, 4.0, r / size);
                float streak = exp(-abs(dxy.y) / (size * 0.12)) * exp(-abs(dxy.x) / (size * 11.0)) * uStreaks
                             * smoothstep(30.0, 14.0, abs(dxy.x) / size) * smoothstep(0.6, 0.3, abs(dxy.y) / size);
                col += lc * (glow + streak) * vis * G.z * uGlare * (0.6 + 0.4 * fog);
            }
        }
    }
}

float ignoise(vec2 p) { return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715)))); }

bool glossTrace(vec3 P, vec3 R, out vec2 huv, out float travel, out float hitW) {
    float span = 64.0;
    vec4 c0 = uViewProj * vec4(P, 1.0), c1 = uViewProj * vec4(P + R * span, 1.0);
    if (c1.w < 0.05) {
        float t = (c0.w - 0.05) / max(c0.w - c1.w, 1e-4) * 0.98;
        c1 = mix(c0, c1, t);
        span *= t;
    }
    huv = vec2(0.0); travel = 0.0; hitW = 1.0;
    int n = max(uSsrSteps, 8);
    float dither = ignoise(gl_FragCoord.xy);
    float prevT = 0.0;
    for (int i = 0; i < 96; i++) {
        if (i >= n) break;
        float t = pow((float(i) + dither) / float(n), 1.7);
        vec4 c = mix(c0, c1, t);
        vec2 suv = c.xy / c.w * 0.5 + 0.5;
        if (suv.x < 0.0 || suv.y < 0.0 || suv.x > 1.0 || suv.y > 1.0) return false;
        float sd = (1.0 - texture(uDepth, suv).r);
        if (sd < 0.99999) {
            float behind = length(P + R * (span * t)) - length(posAt(suv, sd));
            float thick = 0.25 + span * (t - prevT) * 1.2;
            if (behind > 0.0 && behind < thick) {
                float a = prevT, b = t;
                for (int k = 0; k < 6; k++) {
                    float m = (a + b) * 0.5;
                    vec4 cm = mix(c0, c1, m);
                    vec2 muv = cm.xy / cm.w * 0.5 + 0.5;
                    float md = (1.0 - texture(uDepth, muv).r);
                    if (md < 0.99999 && length(P + R * (span * m)) > length(posAt(muv, md))) b = m; else a = m;
                }
                vec4 cb = mix(c0, c1, b);
                huv = cb.xy / cb.w * 0.5 + 0.5;
                vec3 ph = posAt(huv, (1.0 - texture(uDepth, huv).r));
                if (dot(normalAt(huv, ph, normalize(ph), uTexel), R) > 0.2) return false;
                travel = span * b;
                hitW = cb.w;
                return true;
            }
        }
        prevT = t;
    }
    return false;
}

vec3 glossFetch(vec2 huv, float radius) {
    vec3 acc = pow(texture(uScene, huv).rgb, vec3(2.2));
    float wsum = 1.0;
    if (radius > 0.0006) {
        float rot = ignoise(gl_FragCoord.xy + 17.0) * 6.2831853;
        vec2 asp = vec2(uTexel.x / uTexel.y, 1.0);
        for (int i = 0; i < 10; i++) {
            float fi = float(i) + 0.5;
            float r = sqrt(fi / 10.0) * radius;
            float a = fi * 2.39996323 + rot;
            vec2 s = clamp(huv + vec2(cos(a), sin(a)) * r * asp, vec2(0.001), vec2(0.999));
            float w = exp(-2.2 * fi / 10.0);
            acc += pow(texture(uScene, s).rgb, vec3(2.2)) * w;
            wsum += w;
        }
    }
    return acc / wsum;
}

void glossFloor(inout vec3 col, vec3 P, vec3 n0, vec3 rd, float dist, vec3 L) {
    vec3 n = normalAt(uv, P, rd, uTexel);
    vec3 an = abs(n);
    float mx = max(an.x, max(an.y, an.z));
    if (mx > 0.9) n = step(vec3(mx), an) * sign(n);
    float up = smoothstep(0.55, 0.9, n.y);
    float side = (1.0 - smoothstep(0.2, 0.55, abs(n.y))) * uGlossWalls;
    float g = uGlossK * max(up, side * 0.6) * (1.0 - smoothstep(56.0, 96.0, dist));
    if (g < 0.002) return;
    float rough = clamp(uGlossGrain, 0.0, 1.0);
    vec3 W = P + uCamPos;

    vec3 t1 = abs(n.y) > 0.5 ? vec3(1.0, 0.0, 0.0) : vec3(0.0, 1.0, 0.0);
    vec3 t2 = normalize(cross(n, t1));
    t1 = cross(t2, n);

    vec3 nn = n;
    float near = 1.0 - smoothstep(10.0, 36.0, dist);
    if (near > 0.001) {
        float pd = dot(P, n);
        vec3 dx = posAt(uv + vec2(uTexel.x, 0.0), 0.5), dy = posAt(uv + vec2(0.0, uTexel.y), 0.5);
        vec3 ex = dx * (pd / min(dot(dx, n), -1e-5)) - P, ey = dy * (pd / min(dot(dy, n), -1e-5)) - P;
        float lx = luma(texture(uScene, uv + vec2(uTexel.x, 0.0)).rgb) - luma(texture(uScene, uv - vec2(uTexel.x, 0.0)).rgb);
        float ly = luma(texture(uScene, uv + vec2(0.0, uTexel.y)).rgb) - luma(texture(uScene, uv - vec2(0.0, uTexel.y)).rgb);
        vec3 grad = lx * normalize(ex + 1e-6) + ly * normalize(ey + 1e-6);
        grad -= n * dot(grad, n);
        nn = normalize(n - grad * (0.2 + 0.6 * rough) * near);
    }
    vec2 fp = (abs(n.y) > 0.5 ? W.xz : (abs(n.x) > 0.5 ? W.zy : W.xy));
    vec2 cell = floor(fp);
    nn = normalize(nn + (t1 * (hash12(cell + 0.5) - 0.5) + t2 * (hash12(cell + 7.5) - 0.5)) * (0.005 + 0.02 * rough));

    vec3 V = -rd;
    vec3 R = reflect(rd, nn);
    float rn = dot(R, n);
    if (rn < 0.03) R = normalize(R + n * (0.03 - rn));
    float NV = clamp(dot(nn, V), 0.0, 1.0);
    float F0 = 0.03 + 0.09 * clamp(uGlossK, 0.0, 1.5);
    float Fmax = mix(1.0, 0.6, rough);
    float F = F0 + (max(Fmax, F0) - F0) * pow(1.0 - NV, 5.0);
    float k = clamp(F * min(g, 1.0), 0.0, 0.94);

    col *= mix(1.0, 1.0 - 0.35 * uGlossDark, g);
    col = mix(vec3(luma(col)), col, 1.0 + 0.15 * uGlossDark * g);

    float open = exposed(P);
    vec3 skyR = mix(uSkyHorizon, uSkyZenith, smoothstep(0.0, 0.6, R.y));
    vec3 env = mix(col * 0.55, skyR, open);
    if (k > 0.012) {
        vec2 huv; float travel, hw;
        if (glossTrace(P + n * (0.015 + dist * 0.0015), R, huv, travel, hw)) {
            float cone = rough * rough * 0.25 + 0.003;
            float radius = clamp(travel * cone * 0.75 / max(hw, 0.1), 0.0, 0.045);
            vec3 rc = glossFetch(huv, radius);
            vec2 e = smoothstep(vec2(0.0), vec2(0.16), huv) * smoothstep(vec2(1.0), vec2(0.84), huv);
            float conf = e.x * e.y
                       * smoothstep(-0.98, -0.6, dot(R, rd))
                       * (1.0 - smoothstep(44.0, 64.0, travel));
            env = mix(env, rc, conf);
        }
    }
    col = mix(col, env, k);

    vec3 H = normalize(L + V);
    float NH = max(dot(nn, H), 0.0), NL = max(dot(nn, L), 0.0);
    float a = 0.012 + rough * rough * 0.5;
    float a2 = a * a;
    float dd = NH * NH * (a2 - 1.0) + 1.0;
    float D = a2 / (3.14159265 * dd * dd);
    float spec = min(D * F * NL * 0.25, 5.0) * (0.25 + 0.75 * uDay) * open;
    col += uLightCol * spec * g;
}

float lmCurve(float l) { return l / (4.0 - 3.0 * l); }

vec3 vanillaLight(vec3 P, vec3 n) {
    vec3 rel = P + n * 0.5 - uLvOrigin;
    vec3 t = rel / uLvSize;
    vec2 bs = texture(uLightVol, (rel + uLvWrap) / uLvSize).rg;
    vec3 e = smoothstep(vec3(0.0), vec3(0.03), t) * smoothstep(vec3(1.0), vec3(0.97), t);
    float inside = e.x * e.y * e.z;
    bs = mix(vec2(0.0, 1.0), bs, inside);
    float bl = lmCurve(bs.r), sl = lmCurve(bs.g) * uSkyBright;
    vec3 c = vec3(bl, bl * ((bl * 0.6 + 0.4) * 0.6 + 0.4), bl * (bl * bl * 0.6 + 0.4)) + vec3(sl);
    c = clamp(mix(c, vec3(0.75), 0.04), 0.0, 1.0);
    vec3 ng = 1.0 - pow(1.0 - c, vec3(4.0));
    return clamp(mix(c, ng, uUserGamma), 0.0, 1.0);
}

float lightShadow(vec3 P, vec3 n, vec3 Lp) {
    vec3 a = P + n * 0.04, b = Lp;
    float len = length(b - a);
    if (len < 0.4) return 1.0;
    b = a + (b - a) * (1.0 - 0.35 / len);
    float jit = hash12(gl_FragCoord.xy + fract(uTime) * 37.0);
    float occ = 0.0;
    for (int i = 0; i < 14; i++) {
        float t = (float(i) + jit) / 14.0;
        t = t * t;
        vec3 q = mix(a, b, t);
        vec4 c = uViewProj * vec4(q, 1.0);
        if (c.w < 0.05) break;
        vec3 nd = c.xyz / c.w;
        vec2 s = nd.xy * 0.5 + 0.5;
        if (s.x < 0.0 || s.y < 0.0 || s.x > 1.0 || s.y > 1.0) break;
        float sd = (1.0 - texture(uDepth, s).r);
        if (sd >= 0.99999) continue;
        float sceneD = length(posAt(s, sd)), rayD = length(q);
        float th = 0.25 + rayD * 0.04;
        if (rayD - sceneD > 0.03 && rayD - sceneD < th) { occ = 1.0; break; }
    }
    return 1.0 - occ * uTorchShadows;
}

void relight(inout vec3 col, vec3 P, vec3 n, vec3 rd, float dist) {
    vec3 base = pow(vanillaLight(P, n), vec3(2.2));
    vec3 light = base;
    if (uLightMode == 1 || uLightMode == 2) {
        vec3 Lv = uTorchPos - P;
        float dl = length(Lv);
        vec3 Ld = Lv / max(dl, 1e-4);
        float ndl = max(dot(n, Ld), 0.0);
        float beam;
        if (uLightMode == 1) {
            float a = acos(clamp(dot(-Ld, uTorchDir), -1.0, 1.0));
            float hot = exp(-pow(a / uTorchHot, 2.0) * 1.6);
            float spill = (1.0 - smoothstep(uTorchSpill * 0.7, uTorchSpill, a)) * (1.0 - 0.45 * pow(a / uTorchSpill, 2.0));
            float ring = exp(-pow((a - uTorchHot * 1.35) / (uTorchHot * 0.22), 2.0));
            beam = hot + spill * 0.15 + ring * 0.07;
            beam *= 8.0 / (1.0 + dl * dl / 16.0);
        } else {
            beam = 2.2 / (1.0 + dl * dl / 9.0);
        }
        beam = beam / (1.0 + beam * 0.2);
        beam *= 1.0 - smoothstep(uTorchRange * 0.55, uTorchRange, dl);
        if (beam > 0.004) {
            float sh = uTorchShadows > 0.01 ? lightShadow(P, n, uTorchPos) : 1.0;
            light += uTorchCol * beam * (ndl * 0.9 + 0.1) * sh;
        }
    } else if (uLightMode == 3) {
        float lb = luma(base);
        float lift = max(uMoonFloor - lb, 0.0);
        light = base + uMoonTint * lift;
        float seen = smoothstep(0.0, 0.35, lb);
        col = mix(vec3(luma(col)), col, mix(0.35, 1.0, seen));
    }
    col *= light;
}

#endif

#ifdef CL_RAIN
vec2 windWaves(vec2 w, float px, float t, vec2 wind) {
    float ws = length(wind);
    vec2 wd = ws > 1e-3 ? wind / ws : vec2(0.8, 0.6);
    float energy = 0.2 + 0.8 * min(ws, 1.6);
    vec2 g = vec2(0.0);
    float lam = 2.6;
    for (int i = 0; i < 10; i++) {
        float fi = float(i);
        float a = (fract(fi * 0.6180339) - 0.5) * 1.9 + sin(fi * 7.13) * 0.2;
        vec2 d = vec2(wd.x * cos(a) - wd.y * sin(a), wd.x * sin(a) + wd.y * cos(a));
        float k = 6.2831853 / lam;
        float om = sqrt(9.81 * 0.55 * k);
        float amp = 0.016 * lam * energy * (0.7 + 0.6 * fract(fi * 0.381966));
        float fade = 1.0 - smoothstep(lam * 0.12, lam * 0.35, px);
        float ph = k * dot(d, w) - om * t + fi * 1.7 + vnoise2(w * 0.07 + fi * 3.1) * 4.0;
        g += d * (k * amp * cos(ph)) * fade;
        lam *= 0.74;
    }
    return g;
}

vec2 wakeTilt(vec3 P, float px, out float foam) {
    vec2 g = vec2(0.0);
    foam = 0.0;
    for (int i = 0; i < uWakeN; i++) {
        vec4 W = uWake[i];
        if (abs(P.y - uWakeY[i]) > 1.2) continue;
        vec2 dp = P.xz - W.xy;
        float r = length(dp);
        float age = W.z;
        float front = 0.15 + age * 0.85;
        if (r > front + 1.2) continue;
        float band = exp(-pow((r - front) / (0.28 + age * 0.12), 2.0));
        float amp = W.w * exp(-age * 1.15) / (1.0 + 1.6 * front);
        float k = 13.0 / (1.0 + age * 0.4);
        float fade = 1.0 - smoothstep(0.08, 0.3, px * k * 0.16);
        g += (r > 1e-3 ? dp / r : vec2(0.0)) * cos((r - front) * k) * k * 0.09 * band * amp * fade;
        foam += W.w * exp(-age * 2.2) * (1.0 - smoothstep(0.0, 0.45 + W.w * 0.35, r)) * 1.2;
        foam += band * amp * 0.25;
    }
    return g;
}
#endif

void main() {
    vec3 src = texture(uScene, uv).rgb;
    vec3 col = pow(max(src, 0.0), vec3(2.2));
    vec3 srcLin = col;
    float d = (1.0 - texture(uDepth, uv).r);
    bool sky = d >= 0.99999;
    vec3 P = sky ? posAt(uv, 0.9999) : posAt(uv, d);
    float dist = sky ? 220.0 : length(P);
    vec3 rd = P / max(length(P), 1e-4);
    vec3 L = normalize(uLightDir);

    vec3 n = normalize(cross(dFdx(P), dFdy(P)));
    if (dot(n, -rd) < 0.0) n = -n;
    float groundPx = sky ? 1.0 : clamp(length(fwidth(P.xz)), 1e-4, 1.0);

#ifdef CL_RAIN
    if (uLightMode != 0 && !sky) relight(col, P, n, rd, dist);
#endif

#ifdef CL_WORLD
    vec4 loA = vec4(0.0, 1.0, 1.0, 0.0), loB = vec4(0.0);
    {
        float pxW = sky ? 1.0 : length(posAt(uv + vec2(0.0, uTexel.y), d) - P);
        loFilter(dist, pxW, loA, loB);
    }
    if (!sky) {
        vec3 n0 = normalAt(uv, P, rd, uTexel), wn;
        bool isBlock = blockFace(P, rd, dist, n0, wn);
        if (!isBlock) wn = softNormal(P, rd, n0);
        float emit;
        col = worldLight(col, src, P, wn, rd, dist, isBlock, loA, emit);
        if (uMood == 1) col = drowned(col, P, wn, rd, dist, false, loA, loB);
    } else {
        col = uMood == 1 ? drowned(col, P, n, rd, dist, true, loA, loB) : skyLight(col, src, rd);
        if (uMood == 2) col *= 0.16 + 0.20 * pow(1.0 - clamp(rd.y, 0.0, 1.0), 4.0);
    }
#endif

#ifdef CL_RAIN
    if (uGlossK > 0.001 && !sky && dist < 96.0) glossFloor(col, P, n, rd, dist, L);

    vec2 colm = columnAt(P);
    bool waterTop = !sky && colm.y > 0.5 && n.y > 0.9 && colm.x > -0.4 && colm.x < 0.05;
    if (uWet > 0.001 && !sky && dist < 96.0 && !waterTop) {
        vec3 W = P + uCamPos;
        float up = smoothstep(0.55, 0.9, n.y);
        float exp0 = exposed(P);
        float wet = uWet * exp0 * mix(0.35, 1.0, up) * (1.0 - smoothstep(64.0, 96.0, dist));
        if (wet > 0.001) {
            vec2 warp = vec2(vnoise2(W.xz * 0.37 + 3.1), vnoise2(W.xz * 0.37 + 8.7)) - 0.5;
            vec2 pq = W.xz + warp * 1.6;
            float pn = vnoise2(pq * 0.15) * 0.6 + vnoise2(pq * 0.47 + 4.2) * 0.3 + vnoise2(pq * 1.9) * 0.1;
            pn += dipAt(P) * 0.22;
            float flat_ = smoothstep(0.93, 0.99, n.y);
            float level = 1.0 - uPuddles * 0.62;
            float pw = groundPx * 0.25 + 0.004;
            float puddle = smoothstep(level - pw, level + pw, pn) * flat_ * exp0 * smoothstep(0.0, 0.25, uWet);
            float depth = smoothstep(level, level + 0.12, pn);
            float rim = smoothstep(level - 0.10, level, pn) * flat_ * (1.0 - puddle);
            float soak = clamp(wet * 0.85 + rim * 0.45, 0.0, 1.0) * (1.0 - 0.5 * uFreeze);
            col *= mix(1.0, 0.56, soak);
            col = mix(vec3(luma(col)), col, 1.0 + 0.25 * soak);
            col = mix(col, col * uWaterTint * mix(0.9, 0.62, depth), puddle * 0.7);
            if (uFreeze > 0.01 && puddle > 0.01) {
                float crack = 1.0 - smoothstep(0.0, 0.06, abs(vnoise2(W.xz * 3.1) - 0.5)) * 0.8;
                float frim = 1.0 - depth;
                vec3 ice = mix(vec3(0.70, 0.80, 0.92), vec3(0.93, 0.96, 1.0), frim * 0.7) * (0.45 + 0.55 * luma(col) * 2.5);
                col = mix(col, ice * mix(0.8, 1.0, crack), puddle * uFreeze * 0.85);
            }
            vec3 nn = n;
            float crest = 0.0;
            if (puddle > 0.01) {
                vec2 tl = waterTilt(P.xz, groundPx, uRipples, 1.0, crest) * (1.0 - uFreeze);
                tl *= mix(0.35, 1.0, depth);
                float wfoam;
                tl += wakeTilt(P, groundPx, wfoam) * 0.85 * (1.0 - uFreeze) * mix(0.5, 1.0, depth);
                nn = normalize(mix(n, vec3(0.0, 1.0, 0.0), puddle) + vec3(-tl.x, 0.0, -tl.y) * puddle);
            } else {
                float g1 = vnoise2(W.xz * 9.0) - 0.5, g2 = vnoise2(W.xz * 9.0 + 5.0) - 0.5;
                nn = normalize(n + vec3(g1, 0.0, g2) * 0.12);
            }
            vec3 V = -rd;
            vec3 R = reflect(rd, nn);
            float F = 0.02 + 0.98 * pow(1.0 - max(dot(nn, V), 0.0), 5.0);
            float gloss = mix(0.45, 1.0, puddle) * uGloss;
            vec3 skyR = mix(uSkyHorizon, uSkyZenith, smoothstep(0.0, 0.6, R.y));
            float k = clamp(F * gloss * (wet * 0.55 + puddle * 0.95), 0.0, 1.0);
            vec4 refl = k > 0.03 ? reflectRay(P + nn * 0.02, R, dist) : vec4(0.0);
            vec3 env = mix(skyR, refl.rgb, refl.a);
            float spec = pow(max(dot(R, L), 0.0), mix(120.0, 900.0, puddle)) * (0.3 + 0.7 * uDay) * mix(0.2, 0.9, puddle);
            spec *= 1.0 + crest * 2.0 * puddle;
            col = mix(col, env, k) + uLightCol * spec * gloss * wet;
            float men = (1.0 - smoothstep(0.0, pw * 1.6, abs(pn - level))) * flat_ * exp0 * (1.0 - uFreeze);
            col += env * men * 0.18 * uGloss;
        }
    }
    bool rainOnWater = uRipples > 0.001 && (uRainDensity > 0.001 || length(uWindVel) > 0.05);
    if (waterTop && dist < 96.0 && uWaterK > 0.001) {
        float e = exposed(P + vec3(0.0, 0.2, 0.0));
        vec3 W = P + uCamPos;
        float near = 1.0 - smoothstep(64.0, 96.0, dist);
        vec2 tl = windWaves(W.xz, groundPx, uWaterTime, uWaterWind) * near;
        float crest = 0.0, wfoam = 0.0;
        if (rainOnWater) tl += waterTilt(P.xz, groundPx, uRipples, 1.0, crest) * e * (1.0 - smoothstep(48.0, 72.0, dist));
        tl += wakeTilt(P, groundPx, wfoam) * near;
        tl *= uWaterK;
        vec3 nn = normalize(vec3(-tl.x, 1.0, -tl.y));
        vec3 V = -rd;
        float ndv = max(dot(nn, V), 0.0);
        float F = 0.02 + 0.98 * pow(1.0 - ndv, 5.0);
        vec3 R = reflect(rd, nn);
        R.y = max(R.y, 0.015);
        R = normalize(R);
        vec3 skyR = mix(uSkyHorizon, uSkyZenith, smoothstep(0.0, 0.6, R.y)) * mix(0.55, 1.0, e);
        vec4 ssr = uSsrSteps > 0 ? reflectRay(P + nn * 0.02, R, dist) : vec4(0.0);
        vec3 refl = mix(skyR, ssr.rgb, ssr.a);
        vec2 off = tl * 0.045 / (1.0 + dist * 0.06);
        vec2 uv2 = clamp(uv + off, vec2(0.001), vec2(0.999));
        float d2 = (1.0 - texture(uDepth, uv2).r);
        vec3 under = col;
        if (d2 >= d - 2e-5) {
            vec3 s2 = pow(max(texture(uScene, uv2).rgb, 0.0), vec3(2.2));
            float lift = (dot(col, vec3(0.3, 0.5, 0.2)) + 1e-3) / (dot(srcLin, vec3(0.3, 0.5, 0.2)) + 1e-3);
            under = s2 * lift;
        }
        col = mix(under, refl, F * uWaterK);
        col += uLightCol * pow(max(dot(R, L), 0.0), 600.0) * 4.0 * (0.25 + 0.75 * uDay) * e * uWaterK;
        col += uLightCol * pow(max(dot(R, L), 0.0), 60.0) * 0.12 * uDay * e * uWaterK;
        vec2 hc = (P.xz + uHmOff) / uHmSize;
        float shore = 0.0;
        if (uUseHeight == 1 && hc.x > 0.0 && hc.y > 0.0 && hc.x < 1.0 && hc.y < 1.0) shore = clamp(1.0 - texture(uHeight, hc).g, 0.0, 1.0);
        float fn = vnoise2(W.xz * 2.7 + vec2(uWaterTime * 0.35, -uWaterTime * 0.21)) * 0.6 + vnoise2(W.xz * 7.1 - uWaterTime * 0.5) * 0.4;
        float foam = smoothstep(0.62, 0.9, fn + shore * 1.1) * smoothstep(0.02, 0.35, shore) * 0.8;
        foam = clamp(foam + smoothstep(0.25, 0.9, wfoam) * (0.6 + 0.4 * fn), 0.0, 1.0) * near * uWaterK;
        vec3 foamCol = (uSkyHorizon * 0.6 + uLightCol * 0.45 * uDay) * mix(0.35, 1.0, e) + vec3(0.04);
        col = mix(col, foamCol, foam * 0.75);
        col = max(col, vec3(0.0));
    } else if (waterTop && dist < 72.0 && rainOnWater) {
        float e = exposed(P + vec3(0.0, 0.2, 0.0));
        float crest;
        vec2 tl = waterTilt(P.xz, groundPx, uRipples, 1.0, crest) * e * (1.0 - smoothstep(48.0, 72.0, dist));
        vec3 nn = normalize(vec3(-tl.x, 1.0, -tl.y));
        vec3 V = -rd;
        vec3 R = reflect(rd, nn), R0 = reflect(rd, vec3(0.0, 1.0, 0.0));
        float F = 0.02 + 0.98 * pow(1.0 - max(dot(nn, V), 0.0), 5.0);
        vec3 sk = mix(uSkyHorizon, uSkyZenith, smoothstep(0.0, 0.6, R.y));
        vec3 sk0 = mix(uSkyHorizon, uSkyZenith, smoothstep(0.0, 0.6, R0.y));
        col += (sk - sk0) * F * 2.2 * uGloss;
        float slope = clamp(length(tl), 0.0, 1.0);
        col *= 1.0 - 0.28 * slope * uGloss;
        col += mix(uSkyHorizon, uSkyZenith, 0.6) * 0.10 * clamp(crest, 0.0, 1.5) * uGloss;
        col += uLightCol * pow(max(dot(R, L), 0.0), 400.0) * (0.3 + 0.7 * uDay) * (0.4 + crest * 2.0) * uGloss * e;
        col = max(col, vec3(0.0));
    }

    if (uCover > 0.001 && !sky && dist < 120.0 && !waterTop) {
        vec3 W = P + uCamPos;
        float e = exposed(P);
        float upk = smoothstep(0.3, 0.8, n.y);
        float cn = vnoise2(W.xz * 0.32) * 0.55 + vnoise2(W.xz * 1.45 + 3.1) * 0.3 + vnoise2(W.xz * 5.7 + 7.7) * 0.15;
        float thr = 1.05 - uCover * 1.25;
        float cov = smoothstep(thr - 0.07, thr + 0.07, cn) * upk * e;
        float wind = clamp(dot(n.xz, -uWindDir) * 0.8 + 0.25, 0.0, 1.0);
        float side = uCoverSides * (1.0 - upk) * wind * smoothstep(0.35, 0.8, cn + uCover * 0.5 - 0.25) * e * uCover;
        cov = max(cov, side * 0.75);
        cov *= 1.0 - smoothstep(90.0, 120.0, dist);
        if (uCoverKind == 2) cov *= smoothstep(0.45, 0.7, vnoise2(W.xz * 11.0) * 0.7 + cn * 0.5);
        if (cov > 0.001) {
            float lightness = smoothstep(0.004, 0.28, luma(col));
            vec3 c = uCoverCol;
            if (uCoverKind == 3) {
                float rip = 0.5 + 0.5 * sin(dot(W.xz, uWindDir) * 5.5 + vnoise2(W.xz * 0.8) * 4.0);
                c *= 0.86 + 0.14 * rip + (vnoise2(W.xz * 18.0) - 0.5) * 0.08;
            } else if (uCoverKind == 4) {
                c *= 0.75 + 0.35 * vnoise2(W.xz * 2.3) - 0.15 * smoothstep(0.6, 0.9, vnoise2(W.xz * 7.0));
            } else {
                c *= 0.86 + 0.14 * cn + (vnoise2(W.xz * 3.7) - 0.5) * 0.06;
            }
            vec3 shadeTint = uCoverKind == 1 || uCoverKind == 2 ? mix(vec3(1.0), vec3(0.62, 0.72, 0.95), uBlueShadows) : vec3(0.85);
            vec3 lit = c * mix(shadeTint * 0.30, vec3(0.97), lightness);
            float body = smoothstep(0.0, 0.35, cov);
            col = mix(col, lit, cov * mix(0.75, 1.0, body));
            if ((uCoverKind == 1 || uCoverKind == 2) && uSparkle > 0.01 && dist < 40.0) {
                vec3 cell = floor(W * 26.0);
                float hsh = hash13(cell + floor(dot(rd, vec3(9.0, 13.0, 7.0)) * 3.0));
                float glint = step(0.985, hsh) * pow(max(dot(reflect(rd, n), L), 0.0), 3.0);
                glint += step(0.993, hsh) * 0.4;
                col += vec3(1.0) * glint * uSparkle * cov * lightness * (1.0 - smoothstep(20.0, 40.0, dist)) * 1.4;
            }
            if (uCoverKind == 4 && dist < 40.0) {
                float hsh = hash13(floor(W * 9.0));
                float fl = 0.5 + 0.5 * sin(uTime * (3.0 + hsh * 5.0) + hsh * 50.0);
                col += vec3(1.0, 0.35, 0.08) * step(0.996, hsh) * fl * cov * 1.5;
            }
        }
    }

    float nightK = 1.0 - pow(1.0 - clamp(uNight, 0.0, 1.0), 2.2);
    if (uNight > 0.001 || uLampCount > 0) {
        if (sky) {
            float sk = 1.0 - pow(1.0 - clamp(uNight * uSkyNight, 0.0, 1.0), 2.2);
            col = mix(col, col * uMoonCol * 0.08 + uMoonCol * 0.006, sk);
        } else {
            vec3 albedo = col;
            vec3 night = col * uMoonCol * 0.22;
            float keep = uKeepBright * smoothstep(0.5, 0.85, luma(srcLin)) * smoothstep(0.1, 0.4, max(srcLin.r, max(srcLin.g, srcLin.b)) - min(srcLin.r, min(srcLin.g, srcLin.b)));
            col = mix(col, mix(night, col, keep), nightK);
            if (uLampCount > 0 && dist < uLampReach) {
                float wet = clamp(uWet, 0.0, 1.0) * smoothstep(0.55, 0.9, n.y) * uLampWet;
                vec3 spec;
                vec3 ll = lampLight(P, n, rd, wet, spec);
                col += albedo * ll + spec;
            }
        }
    }

    if (uMist > 0.001) {
        float H = max(uMistHeight, 0.5);
        float yc = uCamPos.y, yp = (P + uCamPos).y;
        float base = yc - 2.0;
        if (uUseHeight == 1) base = (yc - uHmCamY) + texture(uHeight, uHmOff / uHmSize).r;
        float a = exp(-max(yc - base, 0.0) / H), b = exp(-max(yp - base, 0.0) / H);
        float dy = yp - yc;
        float avg = abs(dy) > 0.05 ? abs((a - b) * H / dy) : a;
        vec2 drift = vec2(uTime * 0.6, uTime * 0.25) * uMistDrift;
        float patchy = 0.55 + 0.9 * vnoise2(((P + uCamPos).xz + drift) * 0.045);
        float amount = 1.0 - exp(-uMist * 0.045 * min(dist, 160.0) * avg * patchy);
        if (sky) amount *= 0.25;
        col = mix(col, (uMistCol * (0.2 + 0.8 * uDay) + uLightCol * 0.06 * uDay) * (1.0 - 0.95 * nightK), clamp(amount, 0.0, 0.92));
    }

    if (uHaze > 0.001) {
        float amount = sky ? clamp(uHaze * 0.75, 0.0, 0.92) : 1.0 - exp(-dist * uHaze * 0.035);
        col = mix(col, uHazeCol * (0.18 + 0.82 * uDay) * (1.0 - 0.95 * nightK), clamp(amount, 0.0, 0.97));
    }

    if (uFlash > 0.001) {
        float k = sky ? 1.0 : (0.3 + 0.7 * (uUseHeight == 1 ? exposed(P) : 1.0)) * (0.35 + 0.65 * exp(-dist * 0.02));
        col += uFlashCol * uFlash * k * (sky ? 0.55 : 0.12) * (0.4 + 0.6 * smoothstep(0.0, 0.4, 1.0 - luma(col)));
    }

    if (uLampCount > 0) lampAir(rd, sky ? 160.0 : dist, sky, col,
        fract(52.9829189 * fract(dot(gl_FragCoord.xy + float(int(uTime * 60.0) % 8) * 5.588238, vec2(0.06711056, 0.00583715)))));
#endif

#ifdef CL_WORLD
    if (uMood == 1) col += drownedAir(rd, dist, loB);
    else col = atmosphere(col, rd, dist, sky, loA, loB);
    fragColor = vec4(clamp(col, 0.0, 60000.0), 1.0);
#else
    col = pow(max(col, 0.0), vec3(1.0 / 2.2));
    fragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
#endif
}
