in vec2 uv;
vec2 tc;
layout(location = 0) out vec4 outA;
layout(location = 1) out vec4 outB;

uniform vec4  uSunScreen;
uniform float uShadowK, uRayK, uFogK, uFogH, uFogStart, uDrift, uAoK;
uniform float uFogBase;
uniform float uAirK;
uniform float uCone;
uniform int   uFogSteps, uRaySteps, uShadowRays;
uniform vec2  uLoTexel;
uniform sampler3D uNoise3;
uniform sampler2D uShadowTop;
uniform float uSvBaseY;
uniform float uSvTopH;
uniform int   uSvSteps;
uniform int   uMood;
uniform sampler2D uCaustic;

bool underTerrain(vec3 e) {
    ivec3 bsz = ivec3(uSvSize);
    ivec2 col = clamp(ivec2(floor(e.xz)), ivec2(0), bsz.xz - 1);
    float topY = texelFetch(uShadowTop, (col + ivec3(uSvWrap).xz) % bsz.xz, 0).r - uSvBaseY;
    return e.y < topY - 0.5;
}

float sunRay(vec3 o, vec3 L, int steps, out float hitT) {
    hitT = 0.0;
    vec3 size = uSvSize * 2.0;
    vec3 p = (o - uSvOrigin) * 2.0;
    if (any(lessThan(p, vec3(0.5))) || any(greaterThan(p, size - 0.5))) return 1.0;
    ivec3 isz = ivec3(size), wrapC = ivec3(uSvWrap), bsz = ivec3(uSvSize);
    ivec3 cell = ivec3(floor(p));
    ivec3 stp = ivec3(L.x >= 0.0 ? 1 : -1, L.y >= 0.0 ? 1 : -1, L.z >= 0.0 ? 1 : -1);
    vec3 inv = 1.0 / max(abs(L), vec3(1e-5));
    vec3 fr = p - vec3(cell);
    vec3 tMax = vec3(stp.x > 0 ? 1.0 - fr.x : fr.x, stp.y > 0 ? 1.0 - fr.y : fr.y, stp.z > 0 ? 1.0 - fr.z : fr.z) * inv;
    float T = 1.0, t = 0.0, topC = uSvTopH * 2.0 + 0.5;
    for (int i = 0; i < 200; i++) {
        if (i >= steps) break;
        if (tMax.x < tMax.y && tMax.x < tMax.z) { cell.x += stp.x; t = tMax.x; tMax.x += inv.x; }
        else if (tMax.y < tMax.z)               { cell.y += stp.y; t = tMax.y; tMax.y += inv.y; }
        else                                    { cell.z += stp.z; t = tMax.z; tMax.z += inv.z; }
        if (L.y > 0.0 && float(cell.y) > topC) return T;
        if (any(lessThan(cell, ivec3(0))) || any(greaterThanEqual(cell, isz))) return T;
        uint m = texelFetch(uShadowVol, (cell / 2 + wrapC) % bsz, 0).r;
        if (m == 0u || m == 0x69u) continue;
        uint bit = 1u << uint((cell.x & 1) | ((cell.y & 1) << 1) | ((cell.z & 1) << 2));
        if ((m & bit) == 0u) continue;
        if (hitT == 0.0) hitT = t * 0.5;
        if (m == 0x96u) { T *= 0.58; if (T < 0.1) return 0.0; continue; }
        return 0.0;
    }
    return underTerrain((p + L * t) * 0.5) ? 0.0 : T;
}

float airRay(vec3 o, vec3 L, int steps) {
    vec3 p = o - uSvOrigin;
    if (any(lessThan(p, vec3(0.25))) || any(greaterThan(p, uSvSize - 0.25))) return 1.0;
    ivec3 bsz = ivec3(uSvSize), wrapC = ivec3(uSvWrap);
    ivec3 cell = ivec3(floor(p));
    ivec3 stp = ivec3(L.x >= 0.0 ? 1 : -1, L.y >= 0.0 ? 1 : -1, L.z >= 0.0 ? 1 : -1);
    vec3 inv = 1.0 / max(abs(L), vec3(1e-5));
    vec3 fr = p - vec3(cell);
    vec3 tMax = vec3(stp.x > 0 ? 1.0 - fr.x : fr.x, stp.y > 0 ? 1.0 - fr.y : fr.y, stp.z > 0 ? 1.0 - fr.z : fr.z) * inv;
    float T = 1.0, t = 0.0;
    uint m0 = texelFetch(uShadowVol, (cell + wrapC) % bsz, 0).r;
    if (m0 != 0u && m0 != 0x69u) return 0.0;
    for (int i = 0; i < 64; i++) {
        if (i >= steps) break;
        if (tMax.x < tMax.y && tMax.x < tMax.z) { cell.x += stp.x; t = tMax.x; tMax.x += inv.x; }
        else if (tMax.y < tMax.z)               { cell.y += stp.y; t = tMax.y; tMax.y += inv.y; }
        else                                    { cell.z += stp.z; t = tMax.z; tMax.z += inv.z; }
        if (L.y > 0.0 && float(cell.y) > uSvTopH) return T;
        if (any(lessThan(cell, ivec3(0))) || any(greaterThanEqual(cell, bsz))) return T;
        uint m = texelFetch(uShadowVol, (cell + wrapC) % bsz, 0).r;
        if (m == 0u || m == 0x69u) continue;
        if (m == 0x96u) { T *= 0.5; if (T < 0.1) return 0.0; continue; }
        T *= m == 0xFFu ? 0.0 : 0.5;
        if (T < 0.1) return 0.0;
    }
    return underTerrain(p + L * t) ? 0.0 : T;
}

float screenAO(vec3 P, vec3 n, float dist, float noise) {
    float d0 = (1.0 - texture(uDepth, tc).r);
    float px = length(posAt(tc + vec2(0.0, uTexel.y), d0) - P);
    float R = 1.0;
    float rPx = clamp(R / max(px, 1e-4), 2.0, 90.0);
    float occ = 0.0;
    for (int i = 0; i < 8; i++) {
        float fi = float(i) + 0.5;
        float a = (fi + noise) * 2.39996323;
        float r = sqrt(fi / 8.0) * rPx;
        vec2 s = tc + vec2(cos(a), sin(a)) * r * uTexel;
        if (s.x <= 0.0 || s.y <= 0.0 || s.x >= 1.0 || s.y >= 1.0) continue;
        float sd = (1.0 - texture(uDepth, s).r);
        if (sd >= 0.99999) continue;
        vec3 v = posAt(s, sd) - P;
        float vv = dot(v, v);
        float range = 1.0 - smoothstep(R * R * 1.2, R * R * 2.6, vv);
        occ += max(0.0, dot(v, n) - 0.01 - dist * 0.0012) / (vv + 0.02) * range;
    }
    return clamp(1.0 - occ * 0.32, 0.0, 1.0);
}

float voxelAO(vec3 P, vec3 n) {
    if (uSvOn != 1) return 1.0;
    vec3 t1 = abs(n.y) > 0.7 ? vec3(1.0, 0.0, 0.0) : normalize(cross(n, vec3(0.0, 1.0, 0.0)));
    vec3 t2 = cross(n, t1);
    vec3 b = P + n * 0.5;
    float occ = 0.0;
    for (int k = 0; k < 4; k++) {
        float a = float(k) * 1.5707963;
        vec3 d = t1 * cos(a) + t2 * sin(a);
        occ += voxSolid(b + d * 0.9) * 0.9;
        occ += voxSolid(b + (t1 * cos(a + 0.785) + t2 * sin(a + 0.785)) * 1.6 + n * 0.7) * 0.7;
    }
    occ += voxSolid(P + n * 1.6) * 1.0 + voxSolid(P + n * 2.6) * 0.6;
    return clamp(1.0 - occ / 8.0, 0.0, 1.0);
}

float screenShadow(vec3 P, vec3 n0, vec3 L, float dist, float noise) {
    float len = 1.8 + dist * 0.035;
    vec3 o = P + n0 * (0.015 + dist * 0.0015);
    for (int i = 0; i < 14; i++) {
        float u = (float(i) + noise) / 14.0;
        float t = 0.02 + len * u * u;
        vec3 Q = o + L * t;
        vec4 c = uViewProj * vec4(Q, 1.0);
        if (c.w <= 0.01) break;
        vec2 s = c.xy / c.w * 0.5 + 0.5;
        if (any(lessThan(s, vec2(0.0))) || any(greaterThan(s, vec2(1.0)))) break;
        float sd = (1.0 - texture(uDepth, s).r);
        if (sd >= 0.99999) continue;
        float q = length(Q);
        float diff = q - length(posAt(s, sd));
        if (diff > 0.015 + q * 0.003 && diff < 0.45 + q * 0.012) return 1.0;
    }
    return 0.0;
}

void main() {
    tc = (floor(uv / uTexel) + 0.5) * uTexel;
    float d = (1.0 - texture(uDepth, tc).r);
    bool sky = d >= 0.99999;
    vec3 P = sky ? posAt(tc, 0.9999) : posAt(tc, d);
    float dist = sky ? 220.0 : length(P);
    vec3 rd = P / max(length(P), 1e-4);
    vec3 L = normalize(uLightDir);
    float noise = ign(gl_FragCoord.xy);

    vec3 n0 = sky ? vec3(0.0, 1.0, 0.0) : normalAt(tc, P, rd, uTexel);
    vec3 n = n0;
    bool block = !sky && blockFace(P, rd, dist, n0, n);

    float shadow = 0.0, blocker = 0.0;
    if (!sky && uShadowK > 0.001 && uSvOn == 1) {
        float ndl = dot(n, L);
        if (block && ndl <= 0.0) {
            shadow = 1.0;
        } else {
            vec3 o = block ? P + n * (0.006 + dist * 0.0009) : P + L * (0.10 + dist * 0.002) + n0 * 0.03;
            vec3 t1 = normalize(cross(L, abs(L.y) < 0.95 ? vec3(0.0, 1.0, 0.0) : vec3(1.0, 0.0, 0.0)));
            vec3 t2 = cross(L, t1);
            float vis = 0.0, hits = 0.0, hsum = 0.0;
            for (int k = 0; k < 4; k++) {
                if (k >= uShadowRays) break;
                float fk = float(k);
                float rr = uShadowRays == 1 ? 0.0 : sqrt((fk + fract(noise + fk * 0.618)) / float(uShadowRays));
                float aa = (noise + fk / float(uShadowRays)) * 6.2831853;
                vec3 dir = normalize(L + (t1 * cos(aa) + t2 * sin(aa)) * rr * uCone);
                float ht;
                vis += sunRay(o, dir, uSvSteps, ht);
                if (ht > 0.0) { hits += 1.0; hsum += ht; }
            }
            shadow = 1.0 - vis / float(max(uShadowRays, 1));
            blocker = hits > 0.0 ? hsum / hits : 0.0;
        }
    }
    if (!sky && uShadowK > 0.001 && shadow < 0.99 && dist < 48.0 && L.y > 0.0) {
        float ss = screenShadow(P, n0, L, dist, noise) * (1.0 - smoothstep(32.0, 48.0, dist));
        if (ss > shadow) { shadow = ss; blocker = min(blocker > 0.0 ? blocker : 1.0, 1.0); }
    }

    float ao = 1.0;
    if (!sky && uAoK > 0.001 && dist < 96.0) {
        float sa = screenAO(P, n, dist, noise);
        float va = voxelAO(P, n);
        ao = mix(1.0, sa, 0.8) * mix(1.0, va, 0.7);
        ao = mix(1.0, ao, smoothstep(96.0, 64.0, dist));
    }

    float T = 1.0, S = 0.0;
    float end = min(dist, 160.0);
    if ((uFogK > 0.001 || uRayK > 0.001) && uFogSteps > 0) {
        float lastT = 0.0;
        for (int i = 0; i < 24; i++) {
            if (i >= uFogSteps) break;
            float u = (float(i) + fract(noise + float(i) * 0.618034)) / float(uFogSteps);
            float t = end * u * u;
            float ds = t - lastT;
            lastT = t;
            vec3 wp = rd * t;
            float h = wp.y - uFogBase;
            float fog = 0.0;
            if (uFogK > 0.001) {
                fog = 0.010 * uFogK * exp(-clamp(h, -4.0, 60.0) / max(uFogH, 0.5));
                vec3 np = (wp + uCamPos) * 0.06 + vec3(uTime * 0.35, uTime * 0.05, uTime * 0.22) * uDrift;
                fog *= 0.3 + 1.4 * (texture(uNoise3, np / 32.0).r * 0.7 + texture(uNoise3, (np * 2.3 + 9.1) / 32.0).r * 0.3);
                fog *= smoothstep(uFogStart, uFogStart + 6.0, t);
            }
            float air = uAirK * exp(-clamp(h, -4.0, 200.0) / 90.0);
            float vis = 1.0;
            if (uSvOn == 1 && uRayK > 0.001) vis = airRay(wp + L * 0.05, L, 24);
            if (uMood == 1) {
                vec3 wq = wp + uCamPos;
                vec2 beam = wq.xz - L.xz * (wq.y / max(L.y, 0.25));
                float lod = clamp(log2(1.0 + t * 0.12), 0.0, 4.0);
                S += vis * textureLod(uCaustic, beam * 0.0375, lod).r * exp(-t * 0.045) * ds;
                continue;
            }
            S += T * (air + fog) * vis * ds;
            T *= exp(-min(fog, 0.35) * ds);
        }
        if (sky) T = mix(1.0, T, smoothstep(0.35, 0.0, abs(rd.y)) * 0.8);
    }

    float rays = 0.0;
    if (uRayK > 0.001 && uSunScreen.z > 0.001 && uSunScreen.w > 0.001) {
        vec2 sun = uSunScreen.xy, dv = sun - tc;
        float acc = 0.0, wsum = 0.0, w = 1.0;
        for (int i = 0; i < 24; i++) {
            if (i >= uRaySteps) break;
            vec2 s = tc + dv * ((float(i) + noise) / float(uRaySteps)) * 0.92;
            float open = step(0.99999, (1.0 - texture(uDepth, s).r));
            acc += open * w * exp(-length((s - sun) * vec2(uTexel.y / uTexel.x, 1.0)) * 5.5);
            wsum += w;
            w *= 0.94;
        }
        rays = acc / max(wsum, 1e-3) * exp(-length(dv * vec2(uTexel.y / uTexel.x, 1.0)) * 1.6);
    }

    outA = vec4(shadow, ao, T, clamp(dist / 256.0, 0.0, 1.0));
    outB = vec4(S, clamp(blocker / 16.0, 0.0, 1.0), rays, 1.0);
}
