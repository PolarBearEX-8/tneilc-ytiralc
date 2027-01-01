float arcField(vec3 p, float seed) {
    vec3 w = vec3(fbm3_3(p * 0.8 + seed), fbm3_3(p * 0.8 + seed + vec3(5.2, 1.3, 2.8)), 0.0) - 0.5;
    vec3 q = p + vec3(w.xy * 1.8, 0.0);
    return fbm3_3(q + seed * 1.7) + (vnoise3(q * 9.0 + seed) - 0.5) * 0.035;
}
vec3 skyColor(vec3 dir, vec3 cdir) {
    vec3 p = cdir * (2.0 / uScale);
    float k = uTime * 1.6;
    float id = floor(k), ph = fract(k);
    float life = smoothstep(0.0, 0.05, ph) * (1.0 - ph) * (1.0 - ph);
    float flick = 0.75 + 0.25 * step(0.5, fract(ph * 11.0 + hash11(id)));
    float n1 = arcField(p, hash11(id) * 40.0);
    float n0 = arcField(p, hash11(id - 1.0) * 40.0);
    float e1 = abs(n1 - 0.5), e0 = abs(n0 - 0.5);
    float px1 = e1 / max(fwidth(n1), 1e-5), px0 = e0 / max(fwidth(n0), 1e-5);
    float core1 = exp(-px1 * px1 * 0.5), core0 = exp(-px0 * px0 * 0.5);
    vec3 hot = mix(uColor1, vec3(1.0), 0.7);
    vec3 col = hot * core1 * life * flick * 1.6 + hot * core0 * (1.0 - ph) * 0.2;
    col += uColor1 * (exp(-e1 * 45.0) * life + exp(-e0 * 45.0) * (1.0 - ph) * 0.2) * 0.45;
    col += uColor2 * (exp(-e1 * 9.0) * life + exp(-e0 * 9.0) * (1.0 - ph) * 0.25) * 0.18;
    col += uColor2 * 0.025 * fbm3_3(p * 0.5 + uTime * 0.02);
    float dome = smoothstep(-0.12, 0.25, dir.y);
    vec3 night = vec3(0.002, 0.002, 0.006) + starField(cdir, uStars * 0.6, 0.5) * 0.5;
    return mix(night, night + col * uIntensity, dome);
}
