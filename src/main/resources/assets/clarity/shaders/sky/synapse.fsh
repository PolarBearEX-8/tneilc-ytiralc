// SYNAPSE: a living web of energy on near-black. Thin contour threads everywhere, thick arteries that
// overload into white-hot pools, with discharges always rolling through the network.

float vn3hq(vec3 x) {                           // 4 fetches, no 8-bit filtering steps in the threads
    vec3 p = floor(x), f = fract(x);
    f = f * f * f * (f * (f * 6.0 - 15.0) + 10.0);
    ivec2 i = ivec2(p.xy) + ivec2(37, 17) * int(p.z);
    vec2 a = texelFetch(uNoise,  i                & 255, 0).yx;
    vec2 b = texelFetch(uNoise, (i + ivec2(1, 0)) & 255, 0).yx;
    vec2 c = texelFetch(uNoise, (i + ivec2(0, 1)) & 255, 0).yx;
    vec2 d = texelFetch(uNoise, (i + ivec2(1, 1)) & 255, 0).yx;
    vec2 m = mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
    return mix(m.x, m.y, f.z);
}

// Angular distance (radians) to the n = 0.5 contour, so threads keep an even width.
float thread(float n) {
    float g = length(vec2(dFdx(n), dFdy(n))) / max(uPixel, 1e-5);
    return abs(n - 0.5) / max(g, 0.60);
}

vec3 skyColor(vec3 dir, vec3 cdir) {
    float t = uTime * 0.035;
    vec3 p = cdir * (2.3 / uScale);
    vec3 w = vec3(vn3hq(p * 1.1 + vec3(t, 3.1, 0.0)), vn3hq(p * 1.1 + vec3(7.7, -t, 1.9)), vn3hq(p * 1.1 + vec3(2.6, 9.4, t))) - 0.5;
    vec3 q = p + w * 1.5;

    float nA = vn3hq(q * 1.25 + vec3(0.0, t, 4.0));
    float nB = vn3hq(q * 2.70 + vec3(5.0, 1.0, -t));
    float nC = vn3hq(q * 6.10 + w * 2.0 + 13.0);
    float power = smoothstep(0.42, 0.80, vn3hq(p * 0.75 + vec3(-t * 0.8, 2.0, 8.0)));

    float dA = thread(nA), dB = thread(nB), dC = thread(nC);
    float px = uPixel;

    // discharges that never stop: soft fronts rolling out of a slowly wandering source
    vec3 src = normalize(vec3(cos(t * 0.9) * 0.8, 0.35 + 0.25 * sin(t * 1.7), sin(t * 0.7) + 0.4));
    float ang = acos(clamp(dot(dir, src), -1.0, 1.0));
    float wave = pow(0.5 + 0.5 * cos(ang * 2.6 - uTime * 0.42 + (w.x + w.y) * 3.0), 5.0) * 0.70;

    float wa = 0.0034 + 0.058 * power * power * power + 0.012 * wave;
    float A = wa / (dA + wa * 0.35 + px * 0.5);
    A = A * A * (0.05 + 0.30 * power + 0.35 * wave);
    float B = smoothstep(px * 2.0 + 0.0040, 0.0, dB) * (0.18 + 0.6 * power + wave)
            + 0.0045 / (dB + 0.012) * (0.12 + 0.6 * power + 0.8 * wave);
    float C = smoothstep(px * 1.6 + 0.0022, 0.0, dC) * (0.07 + 0.10 * power + 0.45 * wave);

    vec3 hot = mix(uColor1, vec3(1.0), 0.55);
    vec3 col = uColor2 * uColor2 * 0.030 + vec3(0.0012);
    col += mix(uColor2, uColor1, 0.4) * 0.075 * power * power * power;
    col += mix(uColor2, uColor1, 0.7) * C;
    col += mix(uColor1, hot, power) * B * 0.55;
    col += mix(uColor1, hot, clamp(A * 0.6, 0.0, 1.0)) * A;
    col += mix(uColor2, uColor1, 0.5) * exp(-dA * 7.0) * (0.012 + 0.22 * power * power + 0.25 * wave);
    col += starField(cdir, 0.5, 0.4) * uStars * 0.35 * (1.0 - power);

    float up = max(dir.y, 0.0);
    col += mix(uColor2, uColor1, 0.6) * 0.16 * exp(-up * 9.0);
    if (dir.y < 0.0) col *= mix(1.0, 0.25, smoothstep(0.0, -0.35, dir.y));
    return col * uIntensity;
}
