const vec3 NT_SUN = vec3(0.0, -0.1219, 0.9925);

vec3 skyColor(vec3 dir, vec3 cdir) {
    float t = uTime;
    float y = dir.y, yy = max(y, 0.0);
    float hl = length(dir.xz);
    float toward = 0.5 + 0.5 * dir.z / max(hl, 1e-4);

    vec3 zen = uColor2 * 0.25 + vec3(0.003, 0.004, 0.012);
    vec3 glow = mix(vec3(0.9, 0.32, 0.12), vec3(1.0, 0.6, 0.25), toward) * pow(toward, 2.5) * exp(-yy * 9.0);
    vec3 belt = mix(uColor2 * 0.4, vec3(0.25, 0.18, 0.35), 0.5) * exp(-yy * 5.0) * 0.6;
    vec3 col = zen + glow * 0.9 + belt;
    if (y > 0.0) col += starField(cdir, 0.8, 0.4) * uStars * 0.5 * smoothstep(0.15, 0.5, y);
    if (y < 0.0) return mix(col, vec3(0.004, 0.004, 0.008), smoothstep(0.0, -0.12, y));

    float band = smoothstep(0.015, 0.05, y) * smoothstep(0.36, 0.16, y) * smoothstep(0.18, 0.55, toward);
    if (band <= 0.001) return col;

    vec2 uv = dir.xz / (y + 0.025) * (0.5 / uScale) + vec2(t * 0.012, t * 0.004);
    float warp = vnoise2(uv * 0.7);
    float ripple = 0.5 + 0.5 * sin(dot(uv, vec2(14.0, 6.0)) + warp * 7.0 + t * 0.05);
    ripple = ripple * ripple;
    float body = vnoise2(uv * 1.3 + warp * 1.5);
    float fine = vnoise2(uv * 5.0 - warp);
    float sheet = smoothstep(0.42 - 0.12 * uIntensity, 0.78, body * 0.8 + fine * 0.3);
    float c = sheet * (0.25 + 0.75 * ripple) * (0.7 + 0.3 * fine) * band;

    vec3 blue = mix(uColor1, vec3(0.85, 0.95, 1.0), 0.25 * fine);
    blue *= 0.8 + 0.6 * smoothstep(0.5, 1.0, toward);
    return col + blue * c * 1.1;
}
