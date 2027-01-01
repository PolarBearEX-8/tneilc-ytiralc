const vec3 RB_SUN = vec3(0.0, 0.1494, 0.9888);

vec3 rbSpectrum(float t) {
    vec3 c = 0.5 + 0.5 * cos(TAU * (vec3(0.0, 0.33, 0.67) - t * 0.82));
    return c * c * smoothstep(0.0, 0.15, t) * smoothstep(1.0, 0.82, t) * 1.6;
}

vec3 skyColor(vec3 dir, vec3 cdir) {
    float y = dir.y;
    float cosS = dot(dir, RB_SUN);
    float toward = 0.5 + 0.5 * cosS;

    float yy = max(y, 0.0);
    vec3 dark  = uColor2 * (0.55 + 0.25 * exp(-yy * 3.0));
    vec3 light = mix(uColor1, vec3(1.0, 0.93, 0.80), 0.25) * (0.62 + 0.25 * exp(-yy * 5.0));
    vec3 col = mix(dark, light, smoothstep(0.25, 1.0, toward) * 0.85);
    col += vec3(1.0, 0.86, 0.62) * (exp((cosS - 1.0) * 240.0) * 6.0 + exp((cosS - 1.0) * 10.0) * 0.35);

    float hl = length(dir.xz);
    float az = dir.x / max(hl, 1e-4) + dir.z;
    float veil = (0.5 + 0.5 * sin(az * 41.0 + y * 3.0)) * (0.5 + 0.5 * sin(az * 17.0 - 1.3));
    col = mix(col, dark * 0.85, veil * 0.18 * (1.0 - toward) * smoothstep(0.55, 0.0, yy));

    if (y < 0.0) {
        vec3 ground = mix(uColor2 * 0.25, uColor1 * 0.22, toward);
        return mix(col, ground, smoothstep(0.0, -0.12, y));
    }

    float ca = -cosS;
    if (ca > 0.55) {
        float a = acos(clamp(ca, -1.0, 1.0));
        float w = 0.042 * uScale;
        float p = (a - (0.7330 - w)) / w;
        float s = (a - 0.8901) / (w * 1.4);
        float fadeY = smoothstep(0.0, 0.06, y) * (0.75 + 0.25 * smoothstep(0.4, 0.0, y));
        float k = uIntensity * fadeY;
        vec3 bow = vec3(0.0);
        if (p > 0.0 && p < 1.0) bow += rbSpectrum(1.0 - p) * 0.8;
        if (s > 0.0 && s < 1.0) bow += rbSpectrum(s) * 0.3;
        float inside = smoothstep(0.7330 - w, 0.60, a) * 0.10;
        float band = step(0.7330, a) * step(a, 0.8901);
        col = col * (1.0 - band * 0.18 * k) + vec3(0.85, 0.88, 0.95) * inside * k;
        col += bow * k;
    }
    return col;
}
