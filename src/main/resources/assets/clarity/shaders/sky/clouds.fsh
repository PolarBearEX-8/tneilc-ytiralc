const vec3 SC_SUN = vec3(0.1951, 0.1171, 0.9738);

vec3 skyColor(vec3 dir, vec3 cdir) {
    float t = uTime;
    float y = dir.y;
    float cosS = dot(dir, SC_SUN);
    float hl = length(dir.xz);
    float toward = 0.5 + 0.5 * dot(dir.xz, SC_SUN.xz) / max(hl * length(SC_SUN.xz), 1e-4);

    vec3 haze = mix(mix(uColor2, vec3(0.9), 0.55), mix(uColor1, vec3(1.0, 0.85, 0.7), 0.5), toward * toward);
    vec3 sunCol = vec3(1.0, 0.9, 0.72);

    if (y >= 0.0) {
        vec3 zen = uColor2 * 0.45 + vec3(0.0, 0.01, 0.04);
        vec3 col = mix(haze, zen, pow(smoothstep(0.0, 0.85, y), 0.6));
        col += sunCol * (smoothstep(0.9997, 0.99985, cosS) * 25.0 + exp((cosS - 1.0) * 200.0) * 1.5 + exp((cosS - 1.0) * 10.0) * 0.25);
        if (y > 0.45) col += starField(cdir, 0.35, 0.2) * uStars * 0.2 * smoothstep(0.45, 0.9, y);
        return col;
    }

    float dn = -y;
    vec2 uv = dir.xz / (dn + 0.03) * (0.35 / uScale);
    vec2 wind = vec2(t * 0.02, t * 0.006);
    float n = fbm2_4(uv + wind);
    float cover = 0.40 - 0.12 * uIntensity;
    float hgt = smoothstep(cover, cover + 0.3, n);
    float n2 = vnoise2((uv + wind) * 2.0 - SC_SUN.xz * 0.12);
    float slope = clamp((n - n2 * 0.5 - 0.25) * 2.5, 0.0, 1.0);
    float ridge = slope * smoothstep(0.3, 0.8, n) * (0.4 + 0.6 * toward);
    vec3 shade = mix(mix(uColor2, vec3(0.45, 0.5, 0.68), 0.5) * 0.55, mix(haze, vec3(1.0), 0.3), hgt);
    vec3 cloud = shade + sunCol * ridge * 0.55 + mix(uColor1, sunCol, 0.5) * pow(hgt, 3.0) * toward * 0.35;
    cloud += sunCol * exp((dot(vec3(dir.x, -y, dir.z), SC_SUN) - 1.0) * 30.0) * 0.25 * hgt;
    float dist = 1.0 - exp(-0.035 / max(dn, 0.004));
    return mix(cloud, haze, dist * 0.8);
}
