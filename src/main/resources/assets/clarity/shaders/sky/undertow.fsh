// UNDERTOW: near-black velvet with light sliding around underneath it, showing the shape of every fold.

vec3 skyColor(vec3 dir, vec3 cdir) {
    float t = uTime * 0.03, up = max(dir.y, 0.0);
    vec3 p = vec3(cdir.x, cdir.y * 1.5, cdir.z) * (1.25 / uScale);
    p += 0.55 * sin(p.yzx * 1.5 + vec3(t, 1.0, 2.0 - t));
    p += 0.30 * sin(p.zxy * 2.6 + vec3(3.0, t * 1.2, t));
    p += 0.12 * sin(p.yzx * 5.1 + vec3(-t, 2.0, 0.5));

    float along = dot(p, vec3(0.80, 0.15, 0.58)), across = dot(p, vec3(-0.45, 1.25, 0.35));
    float rib  = vnoise3(vec3(across * 5.5, along * 0.9 + t, 2.0));
    float fine = vnoise3(vec3(across * 19.0, along * 1.5 - t, 7.0));
    float hair = vnoise3(vec3(across * 58.0, along * 2.3 + t * 2.0, 12.0));

    float fold = 0.5 + 0.5 * sin(across * 5.2 + rib * 3.6);
    float ridge = pow(fold, 9.0), broad = fold * fold;
    float patchA = smoothstep(0.42, 0.78, vnoise3(cdir * 1.7 + vec3(t * 0.7, 0.0, 4.0)));
    float cloth = 0.55 + 0.45 * fine;

    // light sliding underneath the cloth: two wide pools that wander and never both leave
    float az = atan(dir.z, dir.x);
    float pool = 0.5 + 0.5 * sin(az * 1.0 + dir.y * 1.6 + (rib - 0.5) * 2.0 - uTime * 0.045);
    float pool2 = 0.5 + 0.5 * sin(az * 2.0 - dir.y * 2.3 + (rib - 0.5) * 1.5 + uTime * 0.031 + 2.0);
    float lit = 0.20 + 0.85 * smoothstep(0.10, 0.95, pool * 0.65 + pool2 * 0.45);

    vec3 hot = mix(uColor1, vec3(1.0), 0.42);
    vec3 deep = uColor2 * uColor2 * 0.045 + uColor2 * 0.020;
    vec3 col = deep * (0.55 + 0.9 * rib);
    col += mix(uColor2, uColor1, 0.25 + 0.75 * broad) * lit * broad * cloth * (0.42 + 0.45 * patchA);
    col += mix(uColor1, hot, lit) * lit * ridge * (0.35 + 0.95 * hair) * (0.75 + 0.85 * patchA);
    col += hot * lit * pow(fine, 5.0) * fold * 0.55;                       // loose bright threads
    col += mix(uColor2, uColor1, 0.6) * lit * 0.055;

    col += starField(cdir, 0.35, 0.5) * uStars * 0.16 * (1.0 - broad) * smoothstep(0.1, 0.6, up);
    col += mix(uColor2, uColor1, 0.5) * 0.13 * exp(-up * 6.0);
    if (dir.y < 0.0) col *= mix(1.0, 0.35, smoothstep(0.0, -0.35, dir.y));
    return col * uIntensity;
}
