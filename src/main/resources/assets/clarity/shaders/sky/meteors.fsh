float msSegment(vec2 p, vec2 a, vec2 b, out float along) {
    vec2 pa = p - a, ba = b - a;
    float h = clamp(dot(pa, ba) / max(dot(ba, ba), 1e-6), 0.0, 1.0);
    along = h;
    return length(pa - ba * h);
}

vec3 msLayer(vec2 uv, float cell, float prob, float width, float len, float seed, float t, vec3 tint, vec3 fireTint) {
    vec2 g = uv / cell;
    vec2 id0 = floor(g - 0.5);
    vec2 radiant = vec2(0.2, 1.6) / cell;
    vec3 acc = vec3(0.0);
    for (int j = 0; j <= 1; j++) {
        for (int i = 0; i <= 1; i++) {
            vec2 id = id0 + vec2(float(i), float(j));
            vec3 hc = hash33(vec3(id, seed));
            float slotLen = 1.6 + 2.4 * hc.x;
            float tt = t + hc.y * 40.0;
            float slot = floor(tt / slotLen);
            float life = 0.55 + 0.6 * hc.z;
            float f = tt - slot * slotLen;
            if (f > life) continue;
            vec3 hs = hash33(vec3(id + slot * 7.13, seed + 3.0));
            if (hs.x > prob) continue;
            vec2 p0 = id + 0.25 + 0.5 * hs.yz;
            vec2 dv = normalize(p0 - radiant + vec2(hs.y - 0.5, hs.z - 0.5) * 0.3);
            float k = f / life;
            vec2 head = p0 + dv * len * (k - 0.5);
            vec2 tail = head - dv * len * min(1.0, k * 1.6) * 0.9;
            float along;
            float d = msSegment(g, tail, head, along);
            float fire = step(0.9, fract(hs.y * 17.3 + hs.z * 5.1));
            float wid = width / cell * (1.0 + 1.6 * fire);
            float core = exp(-d * d / (wid * wid)) * along * along;
            float env = sin(3.14159 * k);
            acc += mix(tint, fireTint * 2.4, fire) * core * env * (0.8 + 0.6 * hs.y);
        }
    }
    return acc;
}

vec3 skyColor(vec3 dir, vec3 cdir) {
    float t = uTime;
    float y = dir.y, yy = max(y, 0.0);
    vec3 col = mix(uColor2 * 0.08 + vec3(0.004, 0.006, 0.014), vec3(0.0015, 0.002, 0.006), smoothstep(0.0, 0.7, yy));
    col += uColor2 * 0.12 * exp(-yy * 10.0);
    if (y < 0.0) return mix(col, vec3(0.004, 0.004, 0.007), smoothstep(0.0, -0.1, y));

    vec3 bn = vec3(0.35, 0.25, 0.9);
    float bandD = dot(cdir, bn) * 3.4;
    float band = exp(-bandD * bandD) * (0.55 + 0.45 * vnoise2(cdir.xz * 7.0 + cdir.y * 3.0));
    col += mix(uColor2, vec3(0.75, 0.8, 1.0), 0.5) * band * 0.06;
    if (uStars > 0.0) col += starField(cdir, 1.0, 0.4) * uStars * 0.7 * smoothstep(0.0, 0.2, y);

    vec2 uv = dir.xz / (y + 0.22) * (1.0 / uScale);
    float fadeY = smoothstep(0.02, 0.12, y);
    float k = uIntensity;
    vec3 m = msLayer(uv, 0.8, 0.6 * k, 0.006, 0.48, 1.0, t, mix(vec3(1.0), uColor1, 0.25), mix(uColor1, vec3(1.0), 0.35));
    return col + m * fadeY;
}
