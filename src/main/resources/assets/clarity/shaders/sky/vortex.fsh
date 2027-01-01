vec3 skyColor(vec3 dir, vec3 cdir) {
    float t = uTime * 0.12;
    float r = acos(clamp(dir.y, -1.0, 1.0)) / (0.5 * PI);
    float a = atan(dir.z, dir.x);
    float tw = a + (1.0 - r) * 4.0 / uScale - t;
    vec2 sp = vec2(cos(tw), sin(tw)) * (0.4 + r * 2.2);
    vec3 p = vec3(sp, r * 1.5 - t * 0.6);
    vec3 w = vec3(fbm3_3(p * 1.3 + vec3(0.0, 0.0, t)), fbm3_3(p * 1.3 + vec3(5.0, 2.0, -t)), 0.0) - 0.5;
    float f = fbm3_5(p * 1.8 + w * 1.4);
    float arm = smoothstep(0.35, 0.8, f);
    float fil = exp(-abs(f - 0.55) * 18.0);
    vec3 col = mix(uColor2 * 0.08, uColor2 * 0.6, arm) + mix(uColor1, vec3(1.0), 0.3) * fil * 0.9;
    float eye = exp(-r * r * 30.0);
    col += mix(uColor1, vec3(1.0), 0.6) * eye * 1.4;
    col *= 0.4 + 0.8 * smoothstep(1.05, 0.2, r);
    float dome = smoothstep(-0.12, 0.25, dir.y);
    vec3 night = vec3(0.002, 0.002, 0.005) + starField(cdir, uStars * 0.6, 0.5) * 0.5;
    return mix(night, night + col * uIntensity, dome);
}
