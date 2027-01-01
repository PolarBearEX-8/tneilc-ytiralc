const vec3 EC_SUN = vec3(0.0, 0.3304, 0.9439);

vec3 skyColor(vec3 dir, vec3 cdir) {
    float y = dir.y, yy = max(y, 0.0);
    float t = uTime;
    float cosS = dot(dir, EC_SUN);

    vec3 zen = uColor2 * 0.10 + vec3(0.004, 0.006, 0.016);
    vec3 col = mix(zen * 2.2, zen, smoothstep(0.0, 0.7, yy));
    col += mix(vec3(1.0, 0.45, 0.18), uColor1 * 0.6, 0.35) * exp(-yy * 16.0) * 0.55;
    col += vec3(0.55, 0.25, 0.35) * exp(-pow((y - 0.06) / 0.05, 2.0)) * 0.10;
    if (y > -0.02) col += starField(cdir, 0.55, 0.35) * uStars * 0.45 * smoothstep(-0.02, 0.25, y);

    if (y < 0.0) return mix(col, vec3(0.012, 0.010, 0.018), smoothstep(0.0, -0.15, y));

    float a = sqrt(max(0.0, 2.0 - 2.0 * cosS));
    float rd = 0.042 * uScale;
    if (a > rd * 9.0) return col;

    vec3 rgt = normalize(cross(EC_SUN, vec3(0.0, 1.0, 0.0)));
    vec3 upv = cross(rgt, EC_SUN);
    vec2 v = vec2(dot(dir, rgt), dot(dir, upv));
    vec2 ang = v / max(length(v), 1e-5);

    float streak = vnoise2(ang * 5.0 + vec2(t * 0.03, -t * 0.02));
    streak = 0.35 + streak * streak * 1.6;
    float outer = max(a - rd, 0.0);
    float corona = exp(-outer / (rd * (0.35 + 0.9 * streak))) * step(rd, a);
    float glow = exp(-outer / (rd * 3.5)) * 0.25;
    vec3 white = mix(vec3(1.0), uColor1, 0.25);
    float edge = smoothstep(rd * 9.0, rd * 4.0, a);
    col += white * (corona * 1.6 + glow) * edge * uIntensity;

    float rim = exp(-abs(a - rd) / (rd * 0.035));
    float prom = smoothstep(0.62, 0.8, vnoise2(ang * 11.0 + 3.0)) * exp(-outer / (rd * 0.12)) * step(rd, a);
    col += white * rim * 0.9 + vec3(1.0, 0.25, 0.4) * prom * 2.2;

    vec2 bead = normalize(vec2(0.75, 0.62));
    float bd = length(v - bead * rd);
    float beat = 0.6 + 0.4 * sin(t * 0.25);
    col += white * (exp(-bd / (rd * 0.06)) * 5.0 + exp(-bd / (rd * 0.6)) * 0.6) * beat * uIntensity;

    if (a < rd) col = vec3(0.006, 0.006, 0.009) + uColor2 * 0.01;
    return col;
}
