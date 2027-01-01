uniform float uBands[32];
uniform float uBass;
uniform float uBeatAge[4];
uniform float uBeatId[4];
uniform float uLevel;
uniform float uTreble;
uniform float uFlash;
uniform float uReact;
uniform float uPhase;

const int AURORA_STEPS = 22;

float bandAt(float x) {
    x = clamp(x, 0.0, 31.0);
    int i = int(floor(x));
    int j = min(i + 1, 31);
    return mix(uBands[i], uBands[j], fract(x));
}

float auroraField(vec2 p, vec2 warp, float t) {
    vec2 q = p * vec2(0.45, 1.5) + warp;
    float n = vnoise2hq(q + vec2(t * 0.9, t * 0.15));
    float r = clamp(1.0 - abs(n - 0.5) * 9.0, 0.0, 1.0);
    return r * r * r;
}

vec3 skyColor(vec3 dir, vec3 cdir) {
    float y = dir.y;
    vec3 col = mix(vec3(0.010, 0.020, 0.036), vec3(0.0025, 0.0040, 0.015), smoothstep(-0.02, 0.55, y));
    if (y > -0.05) col += starField(cdir, 1.0, 0.35) * uStars * 0.5 * smoothstep(-0.05, 0.25, y);
    if (y <= 0.0) return col + uColor1 * 0.02 * exp(-abs(y) * 14.0) * (0.5 + uBass) * uIntensity;

    float t = uTime * 0.05;
    float sc = 1.0 / uScale;
    float azN = atan(dir.z, dir.x) / TAU + 0.5;
    float m = abs(fract(azN + 0.25) * 2.0 - 1.0) * 31.0;
    float toZenith = smoothstep(0.35, 0.85, y);
    float lvl = mix(bandAt(m), uLevel, toZenith);

    float wave = 0.0;
    for (int i = 0; i < 4; i++) {
        float age = uBeatAge[i];
        if (age < 0.0 || age > 2.5) continue;
        float start = hash11(uBeatId[i] * 0.37);
        float dA = abs(fract(azN - start + 0.5) - 0.5);
        float front = age * 0.22;
        wave += exp(-pow((dA - front) / 0.05, 2.0)) * exp(-age * 1.3) * smoothstep(0.0, 0.3, age);
    }
    wave *= 1.0 - toZenith;

    float lift = 0.9 + 0.3 * lvl + 0.1 * wave;
    float denom = y / lift + 0.12;
    vec2 pm = dir.xz * (1.6 / denom) * sc;
    vec2 warp = vec2(vnoise2hq(pm * 0.11 + vec2(t * 0.35, 0.0)) * 5.0,
                     vnoise2hq(pm * 0.09 + vec2(4.0, -t * 0.25)) * 2.5);
    float jitter = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
    vec3 acc = vec3(0.0), avg = vec3(0.0);
    for (int i = 0; i < AURORA_STEPS; i++) {
        float fi = float(i) + jitter;
        float h  = 1.0 + fi * 0.055 + fi * fi * 0.0012;
        vec2  p  = dir.xz * (h / denom) * sc;
        float f  = auroraField(p, warp, t);
        float k  = fi / float(AURORA_STEPS);
        vec3  c  = mix(uColor1, uColor2, smoothstep(0.15, 0.85, k));
        avg = mix(avg, c * f, 0.5);
        acc += avg * exp2(-fi * 0.11) * smoothstep(0.0, 2.5, fi);
    }
    float energy = 0.6 + 0.8 * lvl + 0.45 * wave + 0.12 * uFlash;
    acc *= 0.32 * uIntensity * energy * smoothstep(0.0, 0.18, y);
    acc += mix(uColor1, vec3(1.0), 0.4) * wave * 0.02 * uIntensity * smoothstep(0.0, 0.1, y) * exp(-y * 3.0);
    float a = clamp(luma(acc) * 3.0, 0.0, 1.0);
    col = col * (1.0 - a * 0.6) + acc;
    col += uColor1 * 0.018 * exp(-abs(y - 0.06) * 14.0) * (0.8 + 0.5 * uBass) * uIntensity;
    return col;
}
