uniform float uBands[32];
uniform float uBass;
uniform float uBeatAge[4];
uniform float uBeatId[4];
uniform float uLevel;
uniform float uTreble;
uniform float uFlash;
uniform float uReact;
uniform float uPhase;

float jag(float x, float seed) {
    float i = floor(x), f = fract(x);
    return mix(hash11(i + seed), hash11(i + 1.0 + seed), f) - 0.5;
}

float strike(float lt) {
    return smoothstep(0.0, 0.06, lt) * exp(-lt * 3.2);
}

vec3 skyColor(vec3 dir, vec3 cdir) {
    float t  = uTime;
    float el = asin(clamp(dir.y, -1.0, 1.0));
    float az = atan(dir.z, dir.x);

    float churn = t * 0.020 + uPhase * 0.004;
    float denom = max(dir.y, 0.0) + 0.07;
    vec2  p  = dir.xz / denom * (1.1 / uScale) + vec2(churn, churn * 0.4);
    vec2  w  = vec2(vnoise2(p * 0.35 + t * 0.01), vnoise2(p * 0.35 + 17.0)) * 2.2;
    float d  = fbm2_5(p * 1.1 + w);
    float d2 = vnoise2(p * 2.6 + w * 1.3 - t * 0.02);
    float dens = smoothstep(0.25, 0.85, d);

    vec3 tint  = uColor2;
    vec3 base  = tint * mix(0.035, 0.16, smoothstep(0.8, 0.0, dir.y)) * (0.95 + 0.15 * uBass);
    float shape = dens * dens * 0.9 + d2 * 0.35 - 0.1;
    vec3 cloud = base * (0.25 + 1.8 * max(shape, 0.0));

    vec3 light = vec3(0.0);
    float ambient = 0.0;
    vec2 pp = dir.xz / denom * (0.55 / uScale);

    for (int k = 0; k < 4; k++) {
        float lt = uBeatAge[k];
        if (lt < 0.0 || lt > 1.4) continue;
        float id = uBeatId[k];
        vec3  h  = hash33(vec3(id * 0.731, 5.3, 1.7));
        float env = strike(lt) * (0.6 + 0.3 * h.x) * uIntensity * clamp(uReact, 0.0, 1.5);

        float faz = (h.y * 2.0 - 1.0) * PI;
        float fel = 0.12 + h.z * 0.42;
        vec3  fdir = vec3(cos(faz) * cos(fel), sin(fel), sin(faz) * cos(fel));
        vec2  fp = fdir.xz / (fdir.y + 0.07) * (0.55 / uScale);
        float dist = length(pp - fp) / (1.0 + length(fp) * 0.35);

        float glow = exp(-dist * 1.5) * (0.35 + 1.5 * dens) + exp(-dist * 6.0) * 1.6;
        light   += uColor1 * glow * env * 0.55;
        ambient += env * 0.025;

        float da = mod(az - faz + PI, TAU) - PI;
        float x  = da * cos(el);
        float top = fel * 0.92;
        if (el < top && el > -0.02) {
            float s   = (top - el) / max(top, 0.05);
            float off = jag(el * 30.0, id) * 0.040 + jag(el * 120.0, id + 5.0) * 0.010;
            off *= smoothstep(0.0, 0.15, s);
            float wdt = max(0.0016, uPixel * 0.9);
            float bx  = x - off;
            float bolt = exp(-bx * bx / (wdt * wdt)) + exp(-abs(bx) * 90.0) * 0.20;
            float fork = 0.25 + h.x * 0.3;
            if (s > fork && s < fork + 0.35) {
                float u  = (s - fork) / 0.35;
                float bo = off + (h.y - 0.5) * 0.30 * u + jag(el * 90.0, id + 9.0) * 0.008;
                float bx2 = x - bo;
                bolt += (exp(-bx2 * bx2 / (wdt * wdt * 0.5)) + exp(-abs(bx2) * 120.0) * 0.1) * (1.0 - u) * 0.6;
            }
            light += mix(uColor1, vec3(1.0), 0.35) * bolt * 3.0 * min(env * 1.3, 1.0);
        }
    }

    float sheetN = vnoise2(vec2(az * 2.0, t * 0.8));
    float sheet = smoothstep(0.72, 1.0, sheetN) * uTreble * smoothstep(0.35, 0.05, dir.y) * smoothstep(-0.02, 0.06, dir.y);
    light += uColor1 * sheet * dens * 0.25 * uIntensity;

    vec3 col = cloud * (1.0 + ambient * 2.0 + uFlash * 0.12) + light;

    float rainAmt = 0.03 + 0.09 * uLevel;
    float rain = vnoise2(vec2(az * 260.0 + el * 30.0, el * 6.0 + t * 9.0));
    col += tint * rainAmt * smoothstep(0.62, 1.0, rain) * smoothstep(0.6, 0.0, dir.y) * smoothstep(-0.01, 0.08, dir.y);

    col = mix(col, base * 0.3 + light * 0.1, smoothstep(0.0, -0.12, dir.y));
    return col;
}
