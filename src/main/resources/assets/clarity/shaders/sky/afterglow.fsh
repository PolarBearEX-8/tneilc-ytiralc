// AFTERGLOW: one colour of light, no visible horizon. The brightest part of the sky sits on the ground line
// and folds into slow burning curtains above.

vec3 skyColor(vec3 dir, vec3 cdir) {
    float t  = uTime * 0.02;
    float y  = dir.y, up = max(y, 0.0);
    vec3 hot = mix(uColor1, vec3(1.0), 0.38);

    float az = dir.x * 0.35 + dir.z * 0.9;                 // one side of the world is brighter
    float side = 0.62 + 0.38 * smoothstep(-0.9, 0.9, az / max(length(dir.xz), 0.05));

    vec3 zen  = uColor2 * uColor2 * 0.10 + uColor2 * 0.045;
    vec3 midc = mix(uColor2, uColor1, 0.55) * 0.42;
    vec3 col = mix(midc, zen, smoothstep(0.05, 0.95, pow(up, 0.75)));
    col += uColor1 * 0.78 * exp(-up * 3.2) * side;
    col += hot * 0.42 * exp(-up * 13.0) * side * side;

    vec3 p = dir * (1.7 / uScale);
    p.y *= 0.55;
    vec3 w = vec3(vnoise3(p * 1.3 + vec3(t, 0.0, 2.0)), vnoise3(p * 1.3 + vec3(5.0, t, 7.0)), 0.5) - 0.5;
    float n  = fbm3_3(p * 1.6 + w * 1.8 + vec3(0.0, -t * 0.7, t));
    float fold = 0.5 + 0.5 * sin((n * 5.2 + p.x * 0.8 + p.z * 0.6) * 3.2);
    float veil = smoothstep(0.32, 0.72, n) * smoothstep(0.02, 0.30, up);
    col += mix(uColor2, uColor1, fold) * veil * (0.14 + 0.46 * fold * fold) * side;
    col += hot * pow(fold, 12.0) * veil * 0.42 * side;

    col += starLayerBloom(cdir, 26.0, 0.22, 0.0015, 0.010, 0.05, 41.0, 0.7) * mix(vec3(1.0), uColor1, 0.5) * uStars * 0.9 * smoothstep(0.08, 0.5, up);
    col += starField(cdir, 0.8, 0.5) * uStars * 0.45 * smoothstep(0.2, 0.8, up);

    // curtains lit from inside, always somewhere in the sky
    float reg = smoothstep(0.34, 0.74, vnoise3(dir * 1.35 + vec3(t * 1.6, 2.0, -t)));
    float cu = pow(fold, 5.0) * smoothstep(0.22, 0.55, n) * smoothstep(0.0, 0.18, up);
    col += (hot * cu * 1.25 + uColor1 * fold * fold * 0.28) * reg;

    if (y < 0.0) col *= mix(1.0, 0.45, smoothstep(0.0, -0.6, y));
    return col * uIntensity;
}
