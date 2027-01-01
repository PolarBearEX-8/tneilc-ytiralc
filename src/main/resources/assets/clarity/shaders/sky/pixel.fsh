float pdBayer(int x, int y) {
    int b = ((x ^ y) & 1) * 2 + (y & 1);
    int b2 = (((x >> 1) ^ (y >> 1)) & 1) * 2 + ((y >> 1) & 1);
    return (float(b * 4 + b2) + 0.5) / 16.0;
}

vec3 pdPalette(float i) {
    vec3 c0 = uColor2 * 0.35 + vec3(0.02, 0.01, 0.05);
    vec3 c1 = mix(uColor2, vec3(0.45, 0.12, 0.45), 0.5) * 0.7;
    vec3 c2 = vec3(0.85, 0.25, 0.45);
    vec3 c3 = mix(vec3(1.0, 0.45, 0.35), uColor1, 0.4);
    vec3 c4 = mix(uColor1, vec3(1.0, 0.7, 0.3), 0.4);
    vec3 c5 = vec3(1.0, 0.92, 0.55);
    if (i < 0.5) return c0;
    if (i < 1.5) return c1;
    if (i < 2.5) return c2;
    if (i < 3.5) return c3;
    if (i < 4.5) return c4;
    return c5;
}

vec3 skyColor(vec3 dir, vec3 cdir) {
    float t = uTime;
    float px = 0.0075 * uScale;
    float el = asin(clamp(dir.y, -1.0, 1.0));
    float az = atan(dir.x, dir.z);
    float ie = floor(el / px);
    float qe = (ie + 0.5) * px;
    float pxa = px / max(cos(qe), 0.12);
    float ia = floor(az / pxa);
    float qa = (ia + 0.5) * pxa;
    float ce = cos(qe);
    vec3 q = vec3(sin(qa) * ce, sin(qe), cos(qa) * ce);
    float dth = pdBayer(int(ia) & 3, int(ie) & 3);

    const vec3 S = vec3(0.0, 0.0698, 0.9976);
    float cosS = dot(q, S);
    bool sea = q.y < 0.0;
    vec3 v = sea ? vec3(q.x, -q.y, q.z) : q;

    float g = exp(-v.y * 3.2) * (0.55 + 0.45 * (0.5 + 0.5 * dot(v.xz, S.xz) / max(length(v.xz), 1e-4)));
    g += exp((dot(v, S) - 1.0) * 18.0) * 0.6;
    float lvl = clamp(floor(g * 5.2 + dth - 0.3), 0.0, 4.0);
    vec3 col = pdPalette(lvl);

    float sd = acos(clamp(cosS, -1.0, 1.0));
    if (!sea && sd < 0.085) col = sd < 0.06 ? pdPalette(5.0) : pdPalette(4.0);

    if (!sea && q.y > 0.015) {
        vec2 uv = q.xz / (q.y + 0.12) * 0.8 + vec2(t * 0.01, 0.0);
        float n = vnoise2(uv * 1.3) * 0.6 + vnoise2(uv * 2.9 + 3.1) * 0.3 + vnoise2(uv * 6.1 - 1.7) * 0.15;
        float cover = 0.66 - 0.16 * uIntensity;
        if (n + (dth - 0.5) * 0.05 > cover) {
            float lit = 0.5 + 0.5 * cosS;
            col = n > cover + 0.1 ? pdPalette(lit > 0.8 ? 3.0 : 1.0) : pdPalette(lit > 0.8 ? 4.0 : 2.0);
        }
    }

    if (!sea && q.y > 0.35 && uStars > 0.0) {
        float h = hash12(vec2(ia, ie));
        if (h > 1.0 - 0.012 * uStars && step(0.4, fract(t * 0.5 + h * 7.0)) > 0.5) col = vec3(0.95, 0.9, 1.0);
    }

    if (sea) {
        col *= 0.55;
        float path = exp(-abs(qa - atan(S.x, S.z)) * 9.0 / max(-q.y * 6.0 + 0.4, 0.4));
        float wave = 0.5 + 0.5 * sin(ie * 2.1 + t * 2.0 + sin(ia * 0.7));
        if (path * wave > dth * 0.9 + 0.05) col = pdPalette(4.0);
        if (q.y < -0.25) col = mix(col, pdPalette(0.0), 0.6);
    }
    return col;
}
