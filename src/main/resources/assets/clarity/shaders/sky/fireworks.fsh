vec3 fwPalette(float h) {
    return 0.55 + 0.45 * cos(TAU * (h + vec3(0.0, 0.33, 0.67)));
}

vec3 fwCell(float az, float el, float hl, float cols, float rowH, float el0, float seed, float t) {
    float u = az * (cols / TAU);
    float v = (el - el0) / rowH;
    if (v < 0.0 || v >= 2.0) return vec3(0.0);
    vec2 id = vec2(mod(floor(u), cols), floor(v));
    vec3 h = hash33(vec3(id, seed));
    float P = 4.0 + 3.5 * h.x;
    float tl = mod(t + h.y * 53.0, P);
    vec2 c = vec2(0.38 + 0.24 * h.z, 0.53 + 0.1 * h.y);
    vec2 lp = vec2(fract(u), fract(v));
    vec2 sc = vec2(hl * (TAU / cols) / rowH, 1.0);

    if (tl < 0.75) {
        float k = tl / 0.75;
        vec2 head = vec2(c.x, mix(-0.2, c.y, 1.0 - (1.0 - k) * (1.0 - k)));
        vec2 d = (lp - head) * sc;
        float trail = exp(-abs(d.x) * 260.0) * smoothstep(-0.25, 0.0, d.y) * step(d.y, 0.0) * exp(d.y * 9.0);
        return vec3(1.0, 0.8, 0.55) * (trail * 0.8 + exp(-dot(d, d) * 4000.0) * 1.5);
    }
    float a = tl - 0.75;
    if (a > 2.4) return vec3(0.0);

    vec3 h2 = hash33(vec3(id, seed + floor((t + h.y * 53.0) / P)));
    vec2 cc = c - vec2(0.0, 0.02 * a * a);
    vec2 d = (lp - cc) * sc;
    float r = length(d);
    float R = 0.29 * (1.0 - exp(-a * 3.2)) * (0.75 + 0.25 * h2.x) * min(1.0, hl / 0.85);
    if (r > R * 1.25 + 0.02) return vec3(0.0);
    float ang = atan(d.y, d.x);
    float K = 14.0 + floor(h2.y * 16.0);
    float ray = pow(0.5 + 0.5 * cos(ang * K + h2.z * 20.0), 16.0);
    float fade = pow(max(0.0, 1.0 - a / 2.4), 1.6);
    float head = exp(-pow((r - R) / 0.012, 2.0));
    float streak = smoothstep(R * 0.5, R, r) * step(r, R);
    float crackle = a > 1.3 ? step(0.55, hash12(vec2(floor(t * 22.0), ang * 13.0 + r * 50.0))) : 1.0;
    vec3 col = mix(fwPalette(h2.x), uColor1, 0.25 + 0.25 * h2.z) * 1.3;
    float flash = exp(-a * 9.0) * exp(-r / max(R, 0.01) * 2.0);
    return col * ray * (head * 2.6 + streak * 0.9) * fade * crackle + col * flash * 1.2
         + col * exp(-r / max(R, 0.01) * 1.3) * 0.05 * fade;
}

vec3 skyColor(vec3 dir, vec3 cdir) {
    float t = uTime;
    float y = dir.y, yy = max(y, 0.0);
    vec3 col = mix(uColor2 * 0.16 + vec3(0.01, 0.008, 0.02), vec3(0.002, 0.002, 0.006), smoothstep(0.0, 0.6, yy));
    col += mix(uColor1, vec3(1.0, 0.55, 0.25), 0.6) * 0.10 * exp(-yy * 14.0);
    if (y < 0.0) return mix(col, vec3(0.006, 0.005, 0.008), smoothstep(0.0, -0.06, y));
    col += starField(cdir, 0.45, 0.3) * uStars * 0.3 * smoothstep(0.1, 0.5, y);

    float hl = length(dir.xz);
    float az = atan(dir.x, dir.z);
    float el = asin(clamp(y, -1.0, 1.0));
    float s = uScale;
    vec3 fw = fwCell(az, el, hl, floor(12.0 / s), 0.42 * s, 0.10, 1.0, t);
    fw += fwCell(az + PI / floor(12.0 / s), el, hl, floor(12.0 / s), 0.42 * s, 0.31 * s, 5.0, t + 1.7);
    return col + fw * uIntensity * smoothstep(0.0, 0.08, y);
}
