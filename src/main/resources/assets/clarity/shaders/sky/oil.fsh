vec3 skyColor(vec3 dir, vec3 cdir) {
    float t = uTime * 0.25;
    vec3 p = cdir * (1.6 / uScale);
    float w = fbm3_3(p + vec3(t, -t * 0.6, t * 0.3));
    float f = vnoise3(p * 2.3 + w * 2.6 + vec3(0.0, t * 0.8, 0.0));
    float thick = f * 1.4 + w * 0.8 + dot(dir, vec3(0.0, 0.6, 0.0));

    vec3 film = 0.5 + 0.5 * cos(TAU * (thick * 1.6 + vec3(0.0, 0.33, 0.67)));
    film = film * film * film;
    vec3 tint = mix(uColor1, uColor2, smoothstep(0.3, 0.7, w));
    vec3 col = mix(film, tint * luma(film) * 2.0, 0.45) * (0.3 + 0.45 * uIntensity);

    float sheen = smoothstep(0.45, 0.8, f);
    col *= 0.08 + 0.9 * sheen;
    col += tint * 0.015;
    col *= 0.6 + 0.5 * smoothstep(-0.2, 0.8, dir.y);
    if (dir.y < 0.0) col *= 1.0 - 0.6 * smoothstep(0.0, -0.4, dir.y);
    return col;
}
