in vec2 uv;
out vec4 fragColor;

uniform vec4 uPos[24];
uniform vec4 uCol[24];
uniform int  uCount;
uniform int  uShadowed;

const uint LEAF_M = 0x96u;
const uint WATER_M = 0x69u;

uint cellAt(ivec3 c) {
    ivec3 bsz = ivec3(uSvSize);
    if (any(lessThan(c, ivec3(0))) || any(greaterThanEqual(c, bsz))) return 0u;
    return texelFetch(uShadowVol, (c + ivec3(uSvWrap)) % bsz, 0).r;
}

bool subHit(uint m, vec3 q) {
    ivec3 h = ivec3(floor(q * 2.0));
    return (m & (1u << uint((h.x & 1) | ((h.y & 1) << 1) | ((h.z & 1) << 2)))) != 0u;
}

float shadowRay(vec3 P, vec3 n, vec3 L, float bias) {
    vec3 o = P + n * bias - uSvOrigin;
    vec3 e = L - uSvOrigin;
    vec3 d = e - o;
    float len = length(d);
    if (len < 0.35) return 1.0;
    d /= len;
    ivec3 cell = ivec3(floor(o)), lc = ivec3(floor(e));
    vec3 sd = sign(d);
    ivec3 st = ivec3(sd);
    vec3 inv = 1.0 / max(abs(d), vec3(1e-6));
    vec3 tMax = mix(vec3(1e9), (sd * (floor(o) - o) + max(sd, 0.0)) * inv, abs(sd));
    float t = 0.0, vis = 1.0;
    for (int i = 0; i < 40; i++) {
        float tn = min(min(tMax.x, tMax.y), tMax.z);
        float t1 = min(tn, len);
        float seg = t1 - t;
        if (any(notEqual(cell, lc)) && seg > 0.015) {
            uint m = cellAt(cell);
            if (m != 0u && m != WATER_M) {
                if (m == LEAF_M) {
                    vis *= 1.0 - 0.55 * min(seg * 1.4, 1.0);
                    if (vis < 0.03) return 0.0;
                } else if (m == 0xFFu) {
                    return 0.0;
                } else if (subHit(m, o + d * (t + seg * 0.25)) || subHit(m, o + d * (t + seg * 0.5)) || subHit(m, o + d * (t + seg * 0.75))) {
                    return 0.0;
                }
            }
        }
        if (tn >= len) break;
        t = tn;
        if (tMax.x <= tMax.y && tMax.x <= tMax.z) { cell.x += st.x; tMax.x += inv.x; }
        else if (tMax.y <= tMax.z) { cell.y += st.y; tMax.y += inv.y; }
        else { cell.z += st.z; tMax.z += inv.z; }
    }
    return vis;
}

void main() {
    float dep = (1.0 - texture(uDepth, uv).r);
    if (dep >= 1.0) discard;
    vec3 P = posAt(uv, dep);
    bool near = false;
    for (int i = 0; i < uCount; i++) {
        vec3 v = uPos[i].xyz - P;
        if (dot(v, v) < uPos[i].w * uPos[i].w) { near = true; break; }
    }
    if (!near) discard;

    float dist = length(P);
    vec3 rd = P / max(dist, 1e-4);
    vec3 n = normalAt(uv, P, rd, uTexel);
    vec3 nb;
    if (blockFace(P, rd, dist, n, nb)) n = nb;
    vec4 sc = texture(uScene, uv);
    vec3 c = pow(sc.rgb, vec3(2.2));
    float bias = 0.03 + dist * 0.0015;

    vec3 add = vec3(0.0);
    int rays = 0;
    for (int i = 0; i < uCount; i++) {
        vec3 v = uPos[i].xyz - P;
        float r = uPos[i].w, d2 = dot(v, v), r2 = r * r;
        if (d2 >= r2) continue;
        vec3 l = v * inversesqrt(max(d2, 1e-6));
        float wrap = clamp((dot(n, l) + 0.12) / 1.12, 0.0, 1.0);
        if (wrap <= 0.0) continue;
        float x = d2 / r2;
        float win = clamp(1.0 - x * x, 0.0, 1.0);
        float r0 = r * 0.28;
        float k = win * win / (1.0 + d2 / (r0 * r0)) * wrap;
        vec3 lc = uCol[i].rgb * k;
        if (max(lc.r, max(lc.g, lc.b)) < 0.0015) continue;
        if (uShadowed == 1) {
            if (++rays > 6) break;
            float s = shadowRay(P, n, uPos[i].xyz, bias);
            if (s <= 0.0) continue;
            lc *= s;
        }
        vec3 alb = c * uCol[i].w;
        float mx = max(alb.r, max(alb.g, alb.b));
        alb *= min(1.0, 0.62 / max(mx, 1e-5));
        add += (alb + 0.004) * lc;
    }
    if (max(add.r, max(add.g, add.b)) < 1e-4) discard;

    vec3 head = max(1.0 - c, vec3(1e-3));
    vec3 lit = c + head * (1.0 - exp(-add / head));
    vec3 g = pow(lit, vec3(1.0 / 2.2)) + (ign(gl_FragCoord.xy) - 0.5) / 255.0;
    fragColor = vec4(clamp(g, 0.0, 1.0), sc.a);
}
