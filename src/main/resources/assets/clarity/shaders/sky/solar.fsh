vec3 blackbody(float x) {
    x = clamp(x, 0.0, 1.4);
    return vec3(smoothstep(0.0, 0.45, x), smoothstep(0.25, 0.85, x), smoothstep(0.65, 1.3, x));
}
vec3 skyColor(vec3 dir, vec3 cdir) {
    float t = uTime * 0.05;
    vec3 p = cdir * (3.0 / uScale);
    vec3 w = vec3(fbm3_3(p * 0.5 + vec3(0.0, t, 0.0)), fbm3_3(p * 0.5 + vec3(7.1, 2.0, t)), fbm3_3(p * 0.5 + vec3(1.3, -t, 5.0)));
    vec3 q = p + (w - 0.5) * 1.6;
    float cells = 1.0 - abs(vnoise3(q * 2.2 + t * 2.0) * 2.0 - 1.0);
    float big = fbm3_5(q * 0.7 - t);
    float heat = 0.35 + 0.55 * big + 0.25 * cells * cells;
    float spot = smoothstep(0.62, 0.78, fbm3_3(p * 0.4 + 11.0));
    heat *= 1.0 - 0.6 * spot;
    float lanes = pow(1.0 - abs(vnoise3(q * 5.0 + t * 3.0) * 2.0 - 1.0), 3.0);
    heat *= 0.82 + 0.18 * (1.0 - lanes);
    float flare = pow(1.0 - abs(fbm3_3(q * 1.6 + vec3(t * 4.0)) - 0.5) * 2.0, 90.0) * smoothstep(0.55, 0.75, big);
    vec3 col = blackbody(heat) * mix(uColor2, uColor1, smoothstep(0.3, 0.9, heat)) * 1.6;
    col += mix(uColor1, vec3(1.0), 0.6) * flare * 0.9;
    float dome = smoothstep(-0.12, 0.25, dir.y);
    vec3 low = uColor2 * 0.04;
    return mix(low, col * 0.6 * uIntensity, dome);
}
