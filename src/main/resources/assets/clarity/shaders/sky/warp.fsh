uniform float uBands[32];
uniform float uBass;
uniform float uBeatAge[4];
uniform float uBeatId[4];
uniform float uLevel;
uniform float uTreble;
uniform float uFlash;
uniform float uReact;
uniform float uPhase;

vec3 skyColor(vec3 dir, vec3 cdir) {
    float y = dir.y;
    float zen = acos(clamp(y, -1.0, 1.0));
    float az = atan(dir.z, dir.x) / TAU + 0.5;

    vec3 col = mix(uColor2 * 0.02, vec3(0.002, 0.002, 0.005), smoothstep(-0.1, 0.7, y));
    if (y < -0.05) return col;

    float r = log(max(zen, 1e-3)) * 1.6 / uScale;
    float ph = uPhase * 0.8;

    vec3 streaks = vec3(0.0);
    for (int L = 0; L < 3; L++) {
        float fl = float(L);
        float lanes = 90.0 + fl * 70.0;
        float lane = floor(az * lanes);
        float within = fract(az * lanes) - 0.5;
        vec3 h = hash33(vec3(lane, fl * 13.1, 2.7));
        if (h.z > 0.55) continue;
        float pos = fract(h.x - ph * (0.10 + 0.08 * h.y) * (1.0 + fl * 0.4)) * 6.0 - 4.5;
        float len = 0.25 + 0.6 * h.y + 0.15 * uBass;
        float along = r - pos;
        float body = smoothstep(0.0, 0.05, along) * (1.0 - smoothstep(len * 0.6, len, along));
        float width = 0.10 + 0.25 * smoothstep(-3.0, 0.5, r);
        float across = exp(-pow(within / width, 2.0) * 3.0);
        float bright = (0.4 + 0.6 * h.y) * body * across;
        float k = clamp((r + 4.0) / 4.5, 0.0, 1.0);
        streaks += mix(uColor1, uColor2, k) * bright * (0.6 + 0.6 * fl * 0.5);
    }
    col += streaks * (0.35 + 0.35 * uLevel + 0.15 * uFlash) * uIntensity * smoothstep(-0.05, 0.08, y);

    float core = exp(-zen * zen * 60.0) * (0.35 + 0.4 * uFlash) + exp(-zen * 6.0) * (0.03 + 0.03 * uFlash);
    col += mix(uColor1, vec3(1.0), 0.6) * core * uIntensity;

    for (int i = 0; i < 4; i++) {
        float age = uBeatAge[i];
        if (age < 0.0 || age > 2.0) continue;
        float rr = age * 0.7;
        float ring = exp(-pow((zen - rr) / (0.015 + age * 0.04), 2.0)) * exp(-age * 1.8) * smoothstep(0.0, 0.3, age);
        col += uColor1 * ring * 0.12 * uIntensity * clamp(uReact, 0.0, 1.5);
    }

    if (y > -0.02) col += starField(cdir, 0.5, 0.3) * uStars * 0.3 * smoothstep(-0.02, 0.25, y);
    return col;
}
