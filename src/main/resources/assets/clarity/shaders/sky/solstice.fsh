// SOLSTICE: a low sun behind lit silk cloud. The realistic one.
// SOL must match SOLSTICE_SUN in SkyLink.java so the rays and flare line up.

const vec3 SOL = vec3(0.18, 0.235, 0.955);

float silk(vec2 uv, vec2 wind) {
    vec2 w = vec2(vnoise2hq(uv * 0.55 + wind * 0.5), vnoise2hq(uv * 0.55 + 23.0 - wind * 0.3)) - 0.5;
    uv += w * 2.1;
    float n = vnoise2hq(uv * vec2(0.55, 1.15) + wind) * 0.56;
    n += vnoise2hq(ROT2 * uv * vec2(1.3, 2.3) + wind * 1.6 + 7.0) * 0.28;
    n += vnoise2hq(uv * vec2(2.6, 5.2) + w * 3.0 - wind * 1.2) * 0.16;
    return n;
}

vec3 skyColor(vec3 dir, vec3 cdir) {
    vec3  S = normalize(SOL);
    float t = uTime, y = dir.y, up = max(y, 0.0);
    float mu = dot(dir, S), ang = acos(clamp(mu, -1.0, 1.0));
    vec3  sunC = mix(uColor1, vec3(1.0, 0.96, 0.90), 0.55);

    const float open = 0.55;                    // how far the cloud parts around the sun

    vec3 zen = uColor2 * 0.26 + uColor2 * uColor2 * 0.10;
    vec3 hor = mix(uColor1, uColor2, 0.25) * 0.62;
    float tow = 0.5 + 0.5 * mu;
    vec3 col = mix(hor * (0.45 + 0.75 * tow * tow), zen, pow(smoothstep(0.0, 0.85, up), 0.55));
    col += uColor1 * 0.42 * pow(tow, 7.0) * exp(-up * 1.7);

    float disc = smoothstep(0.036, 0.031, ang);
    vec3 glow = sunC * (disc * 9.0 + 0.0016 / (ang * ang + 0.0016) * 0.9) + uColor1 * exp(-ang * 4.2) * 0.45;
    glow *= 1.0 + 0.9 * open;

    float dens = 0.0;
    if (y > 0.0) {
        float k = 0.95 / (uScale * (up + 0.10));
        vec2 uv = dir.xz * k, wind = vec2(t * 0.010, t * 0.004);
        float n = silk(uv, wind);
        vec2 toSun = normalize(S.xz - dir.xz * 0.35) * 0.22;
        float n2 = silk(uv + toSun, wind);
        float cover = 0.43 + 0.10 * open * exp(-ang * 2.0) - 0.05 * (uIntensity - 1.0);
        dens = smoothstep(cover, cover + 0.26, n);
        float thick = smoothstep(cover + 0.05, cover + 0.42, n);
        float lit = clamp(0.55 + (n - n2) * 3.6, 0.0, 1.0);

        vec3 shade = mix(uColor2 * 0.30, mix(uColor2, uColor1, 0.5) * 0.36, tow);
        vec3 light = mix(mix(uColor2, uColor1, 0.6) * 0.62, sunC * 1.05, pow(tow, 3.0));
        vec3 cloud = mix(shade, light, lit * (1.0 - 0.45 * thick));
        cloud += sunC * (1.0 - thick) * exp(-ang * 5.0) * 1.7;             // silver lining
        cloud += uColor1 * exp(-ang * 2.2) * 0.25;
        float fade = smoothstep(0.0, 0.16, y);
        dens *= fade;
        col += glow * (1.0 - dens * (0.55 + 0.40 * thick));
        col = mix(col, cloud, dens * 0.90);
    } else {
        col += glow * 0.6;
    }
    col += sunC * exp(-ang * 9.0) * 0.35;
    col = mix(col, hor * (0.55 + 0.9 * tow * tow), exp(-up * 13.0) * 0.75);
    col += starField(cdir, 0.6, 0.3) * uStars * 0.10 * smoothstep(0.45, 0.95, up) * (1.0 - dens);
    if (y < 0.0) col *= mix(1.0, 0.35, smoothstep(0.0, -0.5, y));
    return col * uIntensity;
}
