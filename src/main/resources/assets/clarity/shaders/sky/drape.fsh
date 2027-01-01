// DRAPE: the sky is a stack of overlapping liquid sheets. Each sheet has one hard lit edge and one soft side.

vec3 drapeWarp(vec3 p, float t) {
    p += 0.62 * sin(p.yzx * 1.35 + vec3(t, 1.7 - t * 0.7, 4.1 + t * 0.5));
    p += 0.42 * sin(p.zxy * 2.15 + vec3(2.3 + t * 0.8, t * 0.6, -t));
    p += 0.27 * sin(p.yzx * 3.90 + vec3(-t * 1.1, 0.9, t * 0.9));
    p += 0.15 * sin(p.zxy * 6.70 + vec3(t * 0.7, t, 5.2));
    p += 0.07 * sin(p.yzx * 12.1 + vec3(1.1, t * 1.3, -t));
    return p;
}

// One family of overlapping sheets. x = lit body, y = hard rim, z = soft glow under the rim, w = contact shadow.
vec4 sheets(float hs, float soft) {
    float fw = max(fwidth(hs), 1e-4);
    float s  = fract(hs);
    float aa = smoothstep(0.0, fw, 1.0 - s);
    float w  = mix(0.010, 0.16, soft) + fw * 0.7;     // some edges are razor sharp, others melt away
    return vec4(pow(1.0 - s, 1.6) * aa, exp(-s / w) * aa * mix(1.0, 0.25, soft), exp(-s * 8.0) * aa, smoothstep(0.62, 1.0, s) * aa);
}

vec3 skyColor(vec3 dir, vec3 cdir) {
    float t  = uTime * 0.045;
    float up = max(dir.y, 0.0);
    vec3  d  = normalize(vec3(cdir.x, abs(cdir.y) * 0.85 + 0.04, cdir.z));
    vec3  q  = drapeWarp(d * (1.45 / uScale), t);

    float body = vnoise3(q * 0.9 + 3.0);
    float mist = vnoise3(q * 2.1 + vec3(9.0, t, 0.0));
    float h  = dot(q, vec3(0.62, 1.05, 0.48)) + body * 0.9;
    float h2 = dot(q, vec3(-0.55, 0.40, 0.95)) + mist * 0.45 + h * 0.35;

    float soft  = smoothstep(0.30, 0.62, vnoise3(q * 1.25 + 11.0));
    float soft2 = smoothstep(0.35, 0.60, vnoise3(q * 1.7 + 21.0));
    vec4  A = sheets(h * 1.35, soft);
    vec4  B = sheets(h2 * 2.3 + A.x * 0.35, max(soft2, 0.25));

    // brushed grain that follows the flow of the cloth
    float grain = vnoise3(vec3(h * 21.0, h2 * 2.2, 4.0)) * 0.6 + vnoise3(vec3(h2 * 33.0, h * 2.6, 9.0)) * 0.4;

    vec3 deep = uColor2 * uColor2 * 0.055 + uColor2 * 0.012;
    vec3 mid  = mix(uColor2, uColor1, 0.30 + 0.60 * body);
    vec3 hot  = mix(uColor1, vec3(1.0), 0.42);

    float lum = 0.10 + 0.52 * A.x * (0.45 + 0.9 * body) + 0.34 * B.x * mist;
    lum *= 0.62 + 0.75 * grain;
    lum *= (1.0 - 0.75 * A.w) * (1.0 - 0.45 * B.w);
    float big = smoothstep(0.30, 0.74, vnoise3(cdir * 1.5 + vec3(t * 0.6, 5.0, 2.0)));   // whole regions sink into shadow
    lum *= mix(0.16, 1.18, big);

    vec3 col = mix(deep, mid, clamp(lum, 0.0, 1.0));
    col += uColor1 * lum * lum * 0.55;
    float edgeK = (0.18 + 0.95 * big) * smoothstep(0.25, 0.75, vnoise3(q * 2.3 + 31.0));
    col += hot * A.y * edgeK * 1.55;
    col += mix(uColor1, hot, 0.5) * (A.z * 0.36 * edgeK + B.y * 0.75 * edgeK * (0.4 + mist));

    float glow = exp(-up * 5.5);
    col = mix(col, mix(uColor2, uColor1, 0.72) * 0.36, glow * 0.60);
    if (dir.y < 0.0) col *= mix(1.0, 0.30, smoothstep(0.0, -0.35, dir.y));
    return col * uIntensity;
}
