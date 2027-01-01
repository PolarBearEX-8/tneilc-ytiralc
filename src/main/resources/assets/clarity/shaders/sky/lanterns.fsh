vec3 lfLayer(float az, float hl, float v, float cols, float speed, float size, float dens, float seed, float t) {
    float u = az * (cols / TAU);
    float col = floor(u);
    float colRnd = hash11(col * 1.37 + seed);
    float vv = v * (cols / TAU) * (1.0 / max(hl, 0.35)) - t * speed * (0.7 + 0.6 * colRnd) - colRnd * 37.0;
    float row = floor(vv);
    vec3 h = hash33(vec3(mod(col, cols), row, seed));
    if (h.x > dens) return vec3(0.0);
    vec2 lp = vec2(fract(u), fract(vv));
    float sway = sin(t * (0.6 + h.z) + h.y * TAU) * 0.08;
    vec2 c = vec2(0.32 + 0.36 * h.y + sway, 0.5);
    vec2 d = (lp - c) / size;
    vec2 q = abs(d) - vec2(0.42 + 0.1 * d.y, 0.62);
    float box = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - 0.22;
    float body = smoothstep(0.06, -0.06, box);
    float flame = exp(-dot(d - vec2(0.0, -0.5), d - vec2(0.0, -0.5)) * 7.0);
    float halo = max(0.0, 1.0 - length(lp - c) / 0.3);
    float flick = 0.85 + 0.15 * sin(t * (6.0 + 4.0 * h.z) + h.x * 40.0);
    vec3 warm = mix(uColor1, vec3(1.0, 0.55, 0.2), h.z * 0.6);
    return (warm * body * (0.55 + 0.45 * flame) * 1.4 + vec3(1.0, 0.85, 0.55) * flame * body * 1.2
          + warm * halo * halo * 0.22) * flick;
}

vec3 skyColor(vec3 dir, vec3 cdir) {
    float t = uTime;
    float y = dir.y, ay = abs(y);
    float hl = length(dir.xz);
    float az = atan(dir.x, dir.z);

    float toward = 0.5 + 0.5 * dir.z / max(hl, 1e-4);
    vec3 zen = uColor2 * 0.45;
    vec3 low = mix(uColor2 * 0.9 + vec3(0.12, 0.05, 0.08), uColor1 * 0.55 + vec3(0.1, 0.03, 0.02), toward * toward);
    vec3 sky = mix(low, zen, smoothstep(0.0, 0.55, ay));
    if (y > 0.0) sky += starField(cdir, 0.5, 0.35) * uStars * 0.35 * smoothstep(0.25, 0.7, y);

    float fade = smoothstep(0.0, 0.05, ay) * smoothstep(0.9, 0.45, ay);
    vec3 L = vec3(0.0);
    if (fade > 0.001) {
        float s = uScale, k = uIntensity;
        float azr = y < 0.0 ? az + sin(ay * 140.0 + t * 1.7) * 0.004 : az;
        L += lfLayer(azr, hl, ay, 90.0, 0.35, 0.11 * s, 0.30 * k, 1.0, t) * 0.45;
        L += lfLayer(azr, hl, ay, 52.0, 0.55, 0.13 * s, 0.26 * k, 7.0, t) * 0.75;
        L += lfLayer(azr, hl, ay, 28.0, 0.85, 0.15 * s, 0.22 * k, 13.0, t);
        L *= fade;
    }
    if (y < 0.0) {
        vec3 water = mix(low * 0.35, zen * 0.25, smoothstep(0.0, 0.5, ay));
        return water + L * 0.35 + uColor1 * 0.04 * exp(-ay * 30.0);
    }
    return sky + L + uColor1 * 0.05 * exp(-y * 9.0);
}
