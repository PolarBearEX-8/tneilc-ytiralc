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

    vec3 col = mix(uColor2 * 0.018, vec3(0.0016, 0.0016, 0.0030), smoothstep(-0.05, 0.6, y));

    float hb = 0.35 + 0.9 * uBass + 0.5 * uFlash;
    float horizon = exp(-abs(y - 0.015) * 24.0);
    col += mix(uColor2, uColor1, 0.35) * horizon * 0.12 * hb * uIntensity;
    col += uColor2 * exp(-abs(y) * 5.0) * 0.025 * hb * uIntensity;

    if (y > -0.02) {
        float bloom = exp(-zen * zen * 1.7);
        col += uColor1 * bloom * (0.010 + 0.035 * uFlash + 0.02 * uLevel) * uIntensity;

        for (int i = 0; i < 4; i++) {
            float age = uBeatAge[i];
            if (age < 0.0 || age > 3.0) continue;
            float r = age * 0.55 * uScale;
            float w = 0.012 + age * 0.03;
            float ring = exp(-pow((zen - r) / w, 2.0));
            float k = exp(-age * 1.2) * smoothstep(0.0, 0.4, age) * clamp(uReact, 0.0, 1.5);
            float tw = 0.85 + 0.15 * sin(atan(dir.z, dir.x) * 6.0 + uBeatId[i]);
            col += mix(uColor1, uColor2, clamp(age / 3.0, 0.0, 1.0)) * ring * k * tw * 0.18 * uIntensity;
        }

        float ext = smoothstep(-0.02, 0.25, y);
        col += starField(cdir, 0.6, 0.6) * uStars * (0.12 + 0.9 * uTreble) * ext;
    }

    return col;
}
