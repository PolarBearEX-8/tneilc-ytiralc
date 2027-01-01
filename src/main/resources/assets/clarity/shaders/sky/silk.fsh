vec3 skyColor(vec3 dir, vec3 cdir) {
    float t = uTime * 0.05;
    vec3 p = cdir * (1.1 / uScale);
    vec3 w = vec3(fbm3_3(p * 0.8 + vec3(0.0, t, 0.0)), fbm3_3(p * 0.8 + vec3(4.1, -t, 1.7)), fbm3_3(p * 0.8 + vec3(-2.3, 1.1, t))) - 0.5;
    vec3 q = p + w * 1.4;
    float h = q.y * 1.4 + q.x * 0.5 + (vnoise3(q * 1.1 + vec3(0.0, 0.0, t)) - 0.5) * 1.6;
    float ph = h * 7.0 - uTime * 0.1;
    float s = sin(ph), c = cos(ph);
    float lit = 0.5 + 0.5 * c;
    float crest = pow(max(s, 0.0), 22.0) + 0.35 * pow(max(s, 0.0), 6.0);
    float hollow = smoothstep(0.2, -0.9, s);
    vec3 col = mix(uColor2 * 0.16, uColor1 * 0.30, lit * lit);
    col *= 1.0 - 0.8 * hollow;
    col += mix(uColor1, vec3(1.0), 0.5) * crest * 0.55;
    col *= 0.7 + 0.5 * vnoise3(q * 0.6 - t);
    float dome = smoothstep(-0.12, 0.25, dir.y);
    vec3 night = vec3(0.003, 0.002, 0.006) + starField(cdir, uStars * 0.4, 0.4) * 0.3;
    return mix(night, col * uIntensity, dome);
}
