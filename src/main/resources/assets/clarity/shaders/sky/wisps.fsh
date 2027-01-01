const vec3 CI_SUN = vec3(0.0, 0.0998, 0.9950);

vec3 skyColor(vec3 dir, vec3 cdir) {
    float t = uTime;
    float y = dir.y, yy = max(y, 0.0);
    float cosS = dot(dir, CI_SUN);
    float hl = length(dir.xz);
    float toward = 0.5 + 0.5 * dir.z / max(hl, 1e-4);

    vec3 zen = uColor2 * 0.75;
    vec3 low = mix(mix(uColor2, vec3(0.85, 0.7, 0.85), 0.45), mix(uColor1, vec3(1.0, 0.8, 0.55), 0.4), toward * toward);
    vec3 col = mix(low, zen, smoothstep(0.0, 0.6, yy));
    col += vec3(1.0, 0.85, 0.6) * (exp((cosS - 1.0) * 300.0) * 8.0 + exp((cosS - 1.0) * 12.0) * 0.35);
    if (y <= 0.0) return mix(low * 0.7, low * 0.25, smoothstep(0.0, -0.5, y));

    vec2 uv = dir.xz / (y + 0.08) * (0.45 / uScale);
    const mat2 WIND = mat2(0.866, 0.5, -0.5, 0.866);
    vec2 w = WIND * uv;
    w += vec2(t * 0.018, 0.0);
    float base = vnoise2(vec2(w.x * 0.35, w.y * 2.6));
    vec2 hk = vec2(w.x * 1.1 + base * 1.6, w.y * 7.5 + base * 2.0);
    float fine = vnoise2(hk);
    float fib = vnoise2(vec2(w.x * 3.0, w.y * 22.0) + fine);
    float d = base * 0.55 + fine * 0.35 + fib * 0.18;
    float cover = 0.70 - 0.2 * uIntensity;
    float wisp = smoothstep(cover, cover + 0.28, d) * smoothstep(0.0, 0.1, y);
    if (wisp <= 0.001) return col;

    float fwd = exp((cosS - 1.0) * 3.0);
    vec3 lit = mix(vec3(0.95, 0.93, 1.0), mix(uColor1, vec3(1.0, 0.6, 0.65), 0.5) * 1.4, fwd);
    lit = mix(lit, vec3(1.0, 0.85, 0.55) * 1.8, pow(fwd, 6.0));
    lit *= 0.75 + 0.35 * smoothstep(0.0, 0.3, y);
    return mix(col, lit, wisp * 0.85);
}
