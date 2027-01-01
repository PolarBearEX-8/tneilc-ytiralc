// CAUSTIC: light folding over itself, like sun through moving glass. The bright lines are real folds: a smooth
// warp squeezes the sky and brightness is how hard it is squeezed. No textures, no marching.

vec3 bend(vec3 p, float k, float t) {
    p += k * 0.80 * sin(p.yzx * 1.7 + vec3(t, 2.1 - t * 0.6, 4.4));
    p += k * 0.40 * sin(p.zxy * 3.1 + vec3(1.3, t * 0.9, -t));
    p += k * 0.17 * sin(p.yzx * 6.1 + vec3(-t, 0.7, t * 1.2));
    return p;
}

// How much the warp squeezes a small patch of sky: 1 = untouched, large = folded over itself.
float focus(vec3 q, vec3 qx, vec3 qy, float h) {
    return 1.0 / (length(cross(qx - q, qy - q)) / (h * h) + 0.030);
}

vec3 skyColor(vec3 dir, vec3 cdir) {
    float t = uTime * 0.10, up = max(dir.y, 0.0);
    float s1 = 2.1 / uScale, s2 = 3.9 / uScale;
    // slow swells always crossing; every fold they touch ignites
    float sw = dot(dir, normalize(vec3(0.5, 0.25, 0.83))) * 2.4 + vnoise3(cdir * 1.6 + 9.0) * 2.2 - uTime * 0.16;
    float swell = pow(0.5 + 0.5 * sin(sw), 2.5) * 0.75;

    vec3 a = bend(cdir * s1, 1.0 + 0.10 * swell, t);
    vec3 b = bend(cdir.zxy * s2 + 5.0, 1.05, -t * 1.3);
    vec3 e1 = normalize(cross(cdir, abs(cdir.y) < 0.9 ? vec3(0.0, 1.0, 0.0) : vec3(1.0, 0.0, 0.0))), e2 = cross(cdir, e1);
    float h = max(uPixel, 0.0025), kA = 1.0 + 0.10 * swell;
    float fa = focus(a, bend((cdir + e1 * h) * s1, kA, t), bend((cdir + e2 * h) * s1, kA, t), h * s1);
    float fb = focus(b, bend((cdir + e1 * h).zxy * s2 + 5.0, 1.05, -t * 1.3), bend((cdir + e2 * h).zxy * s2 + 5.0, 1.05, -t * 1.3), h * s2);
    float A = pow(min(fa * 0.28, 2.4), 1.35), B = pow(min(fb * 0.24, 1.9), 1.5);
    float region = smoothstep(0.28, 0.72, vnoise3(cdir * 1.4 + vec3(t * 0.25, 3.0, 0.0)));

    vec3 hot = mix(uColor1, vec3(1.0), 0.50);
    vec3 col = uColor2 * uColor2 * 0.05 + uColor2 * 0.020;
    float body = 0.5 + 0.5 * sin(dot(a, vec3(1.3, 1.9, 0.8)));
    col += mix(uColor2, uColor1, body * 0.6) * body * body * 0.15 * (0.35 + region);
    float gain = 0.28 + 0.95 * region + 2.0 * swell;
    col += mix(mix(uColor2, uColor1, 0.75), hot, clamp(A * 0.8, 0.0, 1.0)) * A * gain * 0.62;
    col += mix(uColor2, uColor1, 0.55) * B * gain * 0.34;
    col += uColor1 * swell * 0.10;

    col += mix(uColor2, uColor1, 0.7) * 0.24 * exp(-up * 6.5);
    if (dir.y < 0.0) col *= mix(1.0, 0.28, smoothstep(0.0, -0.35, dir.y));
    return col * uIntensity;
}
