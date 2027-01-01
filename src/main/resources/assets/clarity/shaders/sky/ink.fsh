vec3 skyColor(vec3 dir, vec3 cdir) {
    float t = uTime * 0.05;
    vec3 p = cdir * (1.6 / uScale) + vec3(0.0, -t * 0.6, 0.0);
    vec3 w1 = vec3(fbm3_3(p + vec3(0.0, 0.0, t)), fbm3_3(p + vec3(5.2, 1.3, -t)), fbm3_3(p + vec3(-3.1, 2.7, t * 0.5)));
    vec3 w2 = vec3(fbm3_3(p + w1 * 2.0 + vec3(1.7, 9.2, 0.0)), fbm3_3(p + w1 * 2.0 + vec3(8.3, 2.8, 0.0)), 0.0);
    float f = fbm3_5(p + vec3(w2.xy, 0.0) * 2.2);
    float dens = smoothstep(0.45, 0.6, f);
    float rim = smoothstep(0.43, 0.47, f) * (1.0 - smoothstep(0.47, 0.51, f));
    vec3 water = mix(uColor2 * 0.7, uColor1 * 0.18 + uColor2 * 1.2, smoothstep(0.0, 1.0, dir.y)) * 0.6;
    water *= 0.8 + 0.4 * fbm3_3(p * 0.7 - t);
    vec3 ink = uColor2 * 0.03 + uColor1 * 0.015 * (w2.x - 0.3);
    vec3 col = mix(water, ink, dens);
    col += uColor1 * rim * 0.4;
    float dome = smoothstep(-0.12, 0.25, dir.y);
    vec3 night = vec3(0.002, 0.003, 0.006) + starField(cdir, uStars * 0.3, 0.3) * 0.3;
    return mix(night, col * uIntensity, dome);
}
