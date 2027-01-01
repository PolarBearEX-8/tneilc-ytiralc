const vec3 GG_C    = vec3(0.30, 0.10, 0.95);
const vec3 GG_AXIS = vec3(-0.2504, 0.8515, -0.4608);
const vec3 GG_LIT  = vec3(-0.7071, 0.4082, 0.5774);

vec3 skyColor(vec3 dir, vec3 cdir) {
    float y = dir.y;
    float t = uTime;
    vec3 C = normalize(GG_C) * 3.0;
    float R = min(1.05 * uScale, 2.4);

    vec3 col = mix(uColor2 * 0.05 + vec3(0.004, 0.005, 0.012), vec3(0.001, 0.001, 0.004), smoothstep(0.0, 0.8, max(y, 0.0)));
    col += uColor1 * 0.06 * exp(-max(y, 0.0) * 9.0);
    if (y > -0.03) col += starField(cdir, 1.0, 0.3) * uStars * 0.6 * smoothstep(-0.03, 0.2, y);

    float b = dot(dir, C);
    float disc = b * b - (dot(C, C) - R * R);
    float tP = 1e9;
    if (disc > 0.0 && b > 0.0) tP = b - sqrt(disc);

    float dn = dot(dir, GG_AXIS);
    float tR = abs(dn) > 1e-4 ? dot(C, GG_AXIS) / dn : -1.0;
    float ringA = 0.0; vec3 ringC = vec3(0.0);
    if (tR > 0.0) {
        float r = length(dir * tR - C) / R;
        if (r > 1.25 && r < 2.3) {
            float bands = 0.55 + 0.25 * sin(r * 61.0) + 0.15 * sin(r * 173.0 + 1.3) + 0.08 * sin(r * 409.0);
            float gap = smoothstep(0.012, 0.03, abs(r - 1.82));
            ringA = clamp(bands, 0.0, 1.0) * gap * smoothstep(1.25, 1.33, r) * smoothstep(2.3, 2.12, r) * 0.85;
            float lit = 0.55 + 0.45 * abs(dot(GG_AXIS, GG_LIT));
            vec3 pr = dir * tR;
            vec3 toC = C - pr;
            float along = dot(toC, GG_LIT);
            float perp = length(toC - GG_LIT * along);
            float shadow = along > 0.0 ? smoothstep(R * 0.92, R * 1.02, perp) : 1.0;
            ringC = mix(uColor1, vec3(0.95, 0.88, 0.78), 0.4) * lit * (0.35 + 0.65 * shadow);
        }
    }

    if (ringA > 0.0 && tR > tP) col = mix(col, ringC * 0.8, ringA);

    if (tP < 1e8) {
        vec3 n = normalize(dir * tP - C);
        float lat = dot(n, GG_AXIS);
        vec3 side = normalize(cross(GG_AXIS, vec3(0.0, 0.0, 1.0)));
        float lon = dot(n, side);
        float w = vnoise2(vec2(lat * 9.0, lon * 1.5 + t * 0.015));
        float f = vnoise2(vec2(lat * 38.0 + w * 2.0, lon * 3.0 - t * 0.02));
        float stripe = 0.5 + 0.5 * sin(lat * 26.0 + w * 3.5);
        vec3 alb = mix(uColor2 * 0.9 + vec3(0.06, 0.04, 0.03), uColor1, stripe);
        alb = mix(alb, vec3(0.95, 0.9, 0.82), f * 0.25);
        vec2 sp = vec2(lat + 0.32, lon - 0.25) * vec2(5.0, 2.6);
        alb = mix(alb, uColor1 * vec3(1.15, 0.55, 0.4), exp(-dot(sp, sp) * 6.0) * 0.8);
        float ndl = dot(n, GG_LIT);
        float diff = smoothstep(-0.12, 0.65, ndl);
        float rimV = pow(1.0 - max(dot(n, -dir), 0.0), 3.0);
        vec3 pc = alb * (diff * 1.05 + 0.03);
        pc += mix(uColor1, vec3(0.6, 0.8, 1.0), 0.5) * rimV * smoothstep(-0.2, 0.4, ndl) * 0.6;
        col = pc;
    }

    if (ringA > 0.0 && tR <= tP) col = mix(col, ringC, ringA);

    if (y < 0.0) col = mix(col, vec3(0.006, 0.005, 0.01), smoothstep(0.0, -0.08, y));
    return col;
}
