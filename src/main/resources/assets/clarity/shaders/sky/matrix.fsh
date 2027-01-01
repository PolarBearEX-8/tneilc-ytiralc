vec3 skyColor(vec3 dir, vec3 cdir) {
    float t = uTime;
    float y = dir.y;
    float hl = length(dir.xz);
    vec3 bg = mix(uColor2 * 0.10, uColor2 * 0.03, smoothstep(-0.2, 0.8, y)) + vec3(0.0, 0.004, 0.002);
    if (y < -0.35 || y > 0.93) return bg;

    float cols = floor(150.0 / uScale);
    float az = atan(dir.x, dir.z);
    float u = az * (cols / TAU);
    float v = y / max(hl, 0.2);
    float rowH = (TAU / cols) * 1.55;
    float col = mod(floor(u), cols);
    float row = floor(v / rowH);
    vec2 f = vec2(fract(u), fract(v / rowH));

    vec3 hc = hash33(vec3(col, 3.1, 7.7));
    if (hc.z > 0.82 * clamp(uIntensity, 0.0, 1.2)) return bg;
    float speed = 7.0 + 11.0 * hc.x;
    float trail = 7.0 + 18.0 * hc.y;
    float topRow = floor(2.4 / rowH);
    float span = topRow + floor(0.4 / rowH) + trail + 10.0;
    float head = topRow - mod(t * speed + hc.x * 400.0, span);
    float above = row - floor(head);
    if (above < 0.0 || above > trail) return bg;

    vec2 g = floor(f * vec2(4.0, 6.0));
    if (g.x > 2.0 || g.y > 4.0) return bg;
    float swap = floor(t * (2.0 + 6.0 * hc.y) + hash12(vec2(col, row)) * 9.0);
    float gid = hash12(vec2(col * 13.1 + row, swap));
    float bit = step(0.42, hash12(vec2(gid * 97.0 + g.x, g.y + gid * 31.0)));
    if (bit < 0.5) return bg;

    float k = exp(-above / (trail * 0.45));
    vec3 green = uColor1 * (0.25 + 0.95 * k);
    vec3 glyph = above < 1.0 ? mix(uColor1, vec3(1.0), 0.75) * 1.6 : green;
    float fadeV = smoothstep(-0.35, -0.05, y) * smoothstep(0.93, 0.7, y);
    return bg + glyph * fadeV;
}
