
uniform float uBands[32];
uniform float uBass;
uniform float uBeatAge[4];
uniform float uLevel;

float bandAt(float x) {
    x = clamp(x, 0.0, 31.0);
    int i = int(floor(x));
    int j = min(i + 1, 31);
    return mix(uBands[i], uBands[j], fract(x));
}

vec3 bandColor(float k) {
    vec3 c = mix(uColor1, uColor2, smoothstep(0.0, 1.0, k));
    return c * (1.0 + 0.4 * (1.0 - abs(k - 0.5) * 2.0));
}

vec3 skyColor(vec3 dir, vec3 cdir) {
    float t = uTime;
    float y = dir.y;
    float az = atan(dir.z, dir.x) / TAU + 0.5;
    float treble = 0.0;
    for (int i = 22; i < 32; i++) treble += uBands[i];
    treble *= 0.1;

    vec3 tint = mix(uColor1, uColor2, 0.5);
    vec3 col = mix(tint * 0.020, vec3(0.0015, 0.0012, 0.004), smoothstep(-0.05, 0.6, y));
    col *= 1.0 + 1.5 * uLevel;

    if (y > -0.02)
        if (y > -0.02) col += starField(cdir, 1.0, 0.2) * uStars * (0.25 + 1.2 * treble) * smoothstep(-0.02, 0.2, y);

    {
        const float BARS = 96.0;
        float u   = fract(az + t * 0.004);
        float g   = u * BARS;
        float bar = floor(g);
        float hb  = BARS * 0.5;
        float m   = (bar < hb ? bar : BARS - 1.0 - bar) * (31.0 / (hb - 1.0));
        float lvl = bandAt(m);
        float h   = (0.02 + 0.32 * lvl) * uScale;
        float aa  = fwidth(g) * 1.2;
        float fx  = fract(g);
        float body = smoothstep(0.10, 0.10 + aa, fx) * (1.0 - smoothstep(0.90 - aa, 0.90, fx));
        float ay  = fwidth(y) * 1.5 + 1e-4;
        float inBar = body * (1.0 - smoothstep(h - ay, h + ay, y)) * smoothstep(-0.01, 0.0, y);
        vec3 bc = bandColor(m / 31.0);
        float grad = 0.35 + 0.9 * smoothstep(0.0, max(h, 1e-3), y);
        col += bc * inBar * grad * (0.5 + 0.8 * lvl) * uIntensity;
        float cap = body * exp(-abs(y - h - 0.006) / (ay * 1.4 + 0.002));
        col += mix(bc, vec3(1.0), 0.5) * cap * 0.9 * lvl * uIntensity;
        float above = max(y - h, 0.0);
        col += bc * body * exp(-above / 0.035) * 0.25 * lvl * uIntensity * step(0.0, y);
        col += bc * exp(-abs(y) * 30.0) * 0.18 * lvl * uIntensity;
    }

    if (y > 0.0) {
        float a  = acos(clamp(y, -1.0, 1.0));
        float r0 = (0.07 + 0.03 * uBass) * uScale;
        float orb = exp(-a * a / (r0 * r0 * 0.6));
        col += mix(uColor1, vec3(1.0), 0.6) * orb * (0.6 + 0.8 * uBass) * uIntensity;
        col += uColor1 * exp(-a / (r0 * 2.5)) * 0.25 * (0.3 + uBass) * uIntensity;

        const float SPOKES = 96.0;
        float u  = fract(az - t * 0.01);
        float g  = u * SPOKES;
        float sp = floor(g);
        float hs = SPOKES * 0.5;
        float m  = (sp < hs ? sp : SPOKES - 1.0 - sp) * (31.0 / (hs - 1.0));
        float lvl = bandAt(m);
        float len = (0.03 + 0.30 * lvl) * uScale;
        float inner = r0 * 1.35;
        float aa = fwidth(g) * 1.2;
        float fx = fract(g);
        float spoke = smoothstep(0.15, 0.15 + aa, fx) * (1.0 - smoothstep(0.85 - aa, 0.85, fx));
        float along = smoothstep(inner, inner + 0.004, a) * (1.0 - smoothstep(inner + len - 0.004, inner + len, a));
        float fade = 1.0 - 0.6 * clamp((a - inner) / max(len, 1e-3), 0.0, 1.0);
        col += bandColor(m / 31.0) * spoke * along * fade * (0.45 + 0.9 * lvl) * uIntensity;

        for (int i = 0; i < 4; i++) {
            float age = uBeatAge[i];
            if (age < 0.0 || age > 2.2) continue;
            float rr = inner + age * 0.85;
            float w  = 0.010 + age * 0.025;
            float ring = exp(-pow((a - rr) / w, 2.0));
            float k = exp(-age * 1.4) * smoothstep(0.0, 0.3, age);
            col += mix(uColor2, vec3(1.0), 0.3 * k) * ring * k * 0.9 * uIntensity;
        }
    }
    return col;
}
