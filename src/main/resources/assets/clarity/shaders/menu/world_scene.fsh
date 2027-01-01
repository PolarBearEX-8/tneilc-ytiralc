uniform sampler3D uBlocks;
uniform sampler3D uLight;
uniform sampler2DArray uTex;
uniform sampler2DArray uSkins;
uniform vec2  uRes;
uniform vec3  uCamPos, uCamFwd, uCamRight, uCamUp;
uniform float uTanHalf;
uniform int   uQuality;
uniform vec4  uPlayers[48];
uniform int   uPlayerCount;
uniform vec3  uAccent;

layout(location = 0) out vec4 outColor;
layout(location = 1) out vec4 outSun;

#define MODE_PRIMARY 0
#define MODE_SHADOW 1
#define MODE_REFRACT 2
#define MODE_REFLECT 3

struct Hit { float t; vec3 n; ivec3 cell; int id; int meta; vec2 uv; int layer; int kind; bool plant; };

vec3 toLin(vec3 c) { return pow(c, vec3(2.2)); }
float luma(vec3 c) { return dot(c, vec3(0.2126, 0.7152, 0.0722)); }

bool inVol(ivec3 c) { return all(greaterThanEqual(c, ivec3(0))) && all(lessThan(c, VOL)); }
ivec2 blockAt(ivec3 c) { if (!inVol(c)) return ivec2(0); return ivec2(texelFetch(uBlocks, c, 0).rg * 255.0 + 0.5); }
vec4 lightRaw(ivec3 c) { if (!inVol(c)) return vec4(0.0, 1.0, 0.0, 1.0); return texelFetch(uLight, c, 0); }

vec4 texel0(int layer, vec2 uv) {
    ivec2 t = ivec2(clamp(uv, 0.0, 0.9999) * 16.0);
    return texelFetch(uTex, ivec3(t, layer), 0);
}
vec4 texLod(int layer, vec2 uv, float lod) { return textureLod(uTex, vec3(clamp(uv, 0.0, 0.9999), float(layer)), lod); }

vec2 faceUV(vec3 P, vec3 n) {
    if (n.y > 0.5) return vec2(P.x, P.z);
    if (n.y < -0.5) return vec2(P.x, 1.0 - P.z);
    if (n.z < -0.5) return vec2(1.0 - P.x, 1.0 - P.y);
    if (n.z > 0.5) return vec2(P.x, 1.0 - P.y);
    if (n.x < -0.5) return vec2(P.z, 1.0 - P.y);
    return vec2(1.0 - P.z, 1.0 - P.y);
}

vec2 logUV(vec3 P, vec3 n, int meta) {
    if (meta == 1 && abs(n.x) < 0.5) return abs(n.y) > 0.5 ? vec2(P.z, P.x) : vec2(P.y, P.x);
    if (meta == 2 && abs(n.z) < 0.5) return abs(n.y) > 0.5 ? vec2(P.x, P.z) : vec2(P.y, P.z);
    return faceUV(P, n);
}

bool rayBox(vec3 ro, vec3 rd, vec3 inv, vec3 mn, vec3 mx, out float tn, out float tf, out vec3 nrm) {
    vec3 t0 = (mn - ro) * inv, t1 = (mx - ro) * inv;
    vec3 a = min(t0, t1), b = max(t0, t1);
    tn = max(max(a.x, a.y), a.z);
    tf = min(min(b.x, b.y), b.z);
    if (a.x >= a.y && a.x >= a.z) nrm = vec3(-sign(rd.x), 0.0, 0.0);
    else if (a.y >= a.z) nrm = vec3(0.0, -sign(rd.y), 0.0);
    else nrm = vec3(0.0, 0.0, -sign(rd.z));
    return tf >= max(tn, 0.0);
}

bool connects(ivec3 c) { int id = blockAt(c).x; return id == B_FENCE || shapeOf(id) == S_FULL; }

bool getBox(int id, int meta, ivec3 c, int i, out vec3 mn, out vec3 mx, out vec2 offSide, out vec2 offTop, out int flags) {
    offSide = vec2(0.0); offTop = vec2(0.0); flags = 0;
    mn = vec3(0.0); mx = vec3(16.0);
    if (id == B_LANTERN) {
        float dy = meta == 1 ? 1.0 : 0.0;
        flags = 1;
        if (i == 0) { mn = vec3(5.0, dy, 5.0); mx = vec3(11.0, 7.0 + dy, 11.0); offSide = vec2(0.0, 2.0); offTop = vec2(0.0, 9.0); return true; }
        if (i == 1) { mn = vec3(6.0, 7.0 + dy, 6.0); mx = vec3(10.0, 9.0 + dy, 10.0); offSide = vec2(1.0, 0.0); offTop = vec2(1.0, 10.0); return true; }
        if (i == 2 && meta == 1) { mn = vec3(6.5, 10.0, 7.9); mx = vec3(9.5, 16.0, 8.1); flags = 9; offSide = vec2(0.0, 0.0); return true; }
        return false;
    }
    if (id == B_TORCH) {
        if (i > 0) return false;
        mn = vec3(7.0, 0.0, 7.0); mx = vec3(9.0, 10.0, 9.0); flags = 1; offSide = vec2(7.0, 6.0); offTop = vec2(7.0, 6.0);
        return true;
    }
    if (id == B_CHAIN) {
        flags = 9;
        if (i == 0) { mn = vec3(6.5, 0.0, 7.9); mx = vec3(9.5, 16.0, 8.1); offSide = vec2(0.0, 0.0); return true; }
        if (i == 1) { mn = vec3(7.9, 0.0, 6.5); mx = vec3(8.1, 16.0, 9.5); offSide = vec2(3.0, 0.0); return true; }
        return false;
    }
    if (id == B_FENCE) {
        if (i == 0) { mn = vec3(6.0, 0.0, 6.0); mx = vec3(10.0, 16.0, 10.0); return true; }
        if (i > 8) return false;
        int dir = (i - 1) / 2, bar = (i - 1) % 2;
        ivec3 o = dir == 0 ? ivec3(1, 0, 0) : dir == 1 ? ivec3(-1, 0, 0) : dir == 2 ? ivec3(0, 0, 1) : ivec3(0, 0, -1);
        if (!connects(c + o)) { mn = vec3(0.0); mx = vec3(0.0); return true; }
        float y0 = bar == 0 ? 6.0 : 12.0;
        if (dir == 0) { mn = vec3(10.0, y0, 7.0); mx = vec3(16.0, y0 + 3.0, 9.0); }
        else if (dir == 1) { mn = vec3(0.0, y0, 7.0); mx = vec3(6.0, y0 + 3.0, 9.0); }
        else if (dir == 2) { mn = vec3(7.0, y0, 10.0); mx = vec3(9.0, y0 + 3.0, 16.0); }
        else { mn = vec3(7.0, y0, 0.0); mx = vec3(9.0, y0 + 3.0, 6.0); }
        return true;
    }
    if (id == B_OAK_STAIRS || id == B_SPRUCE_STAIRS || id == B_COBBLE_STAIRS) {
        if (i == 0) { mx = vec3(16.0, 8.0, 16.0); return true; }
        if (i == 1) {
            if (meta == 0) { mn = vec3(8.0, 8.0, 0.0); }
            else if (meta == 1) { mn = vec3(0.0, 8.0, 0.0); mx = vec3(8.0, 16.0, 16.0); }
            else if (meta == 2) { mn = vec3(0.0, 8.0, 8.0); }
            else { mn = vec3(0.0, 8.0, 0.0); mx = vec3(16.0, 16.0, 8.0); }
            return true;
        }
        return false;
    }
    if (i > 0) return false;
    if (id == B_OAK_SLAB || id == B_COBBLE_SLAB || id == B_SPRUCE_SLAB) { mx = vec3(16.0, 8.0, 16.0); return true; }
    if (id == B_PATH || id == B_FARMLAND) { mx = vec3(16.0, 15.0, 16.0); return true; }
    if (id == B_SNOW_LAYER) { mx = vec3(16.0, 2.0, 16.0); return true; }
    if (id == B_LILY) { mx = vec3(16.0, 0.25, 16.0); flags = 2; return true; }
    if (id == B_PANE) {
        flags = 4;
        if (meta == 0) { mn = vec3(0.0, 0.0, 7.0); mx = vec3(16.0, 16.0, 9.0); }
        else { mn = vec3(7.0, 0.0, 0.0); mx = vec3(9.0, 16.0, 16.0); }
        return true;
    }
    if (id == B_DOOR) {
        int s = (meta >> 1) & 3;
        if (s == 0) mn = vec3(0.0, 0.0, 13.0);
        else if (s == 1) mx = vec3(16.0, 16.0, 3.0);
        else if (s == 2) mn = vec3(13.0, 0.0, 0.0);
        else mx = vec3(3.0, 16.0, 16.0);
        return true;
    }
    return false;
}

bool hitCell(ivec3 c, int id, int meta, vec3 ro, vec3 rd, vec3 inv, float tEnter, vec3 nEnter, int prevId, int mode, inout Hit h) {
    int s = shapeOf(id);
    vec3 cf = vec3(c);
    vec3 te3 = ((cf + step(0.0, rd)) - ro) * inv;
    float tExit = min(min(te3.x, te3.y), te3.z);
    h.plant = false;
    if (s == S_FULL || s == S_CUTOUT) {
        if (s == S_CUTOUT && id == B_GLASS && prevId == B_GLASS) return false;
        vec3 n = nEnter;
        if (dot(n, n) < 0.5) n = -sign(rd) * vec3(1.0, 0.0, 0.0);
        vec3 lp = clamp(ro + rd * tEnter - cf, 0.0, 1.0);
        int L = faceTex(id, meta, n);
        vec2 uv = (id == B_LOG || id == B_SPRUCE_LOG) ? logUV(lp, n, meta) : faceUV(lp, n);
        if (s == S_CUTOUT && texel0(L, uv).a < 0.5) return false;
        h.t = tEnter; h.n = n; h.uv = uv; h.layer = L; h.kind = 1;
        return true;
    }
    if (s == S_WATER || s == S_ICE) {
        if (mode == MODE_REFRACT || mode == MODE_SHADOW) return false;
        if (prevId == B_WATER || prevId == B_ICE) return false;
        float top = 1.0;
        if (s == S_WATER) { int up = blockAt(c + ivec3(0, 1, 0)).x; if (up != B_WATER && up != B_ICE) top = 14.0 / 16.0; }
        vec3 lp = ro + rd * tEnter - cf;
        float t = tEnter; vec3 n = nEnter;
        if (lp.y > top + 1e-4) {
            if (rd.y >= 0.0) return false;
            t = (cf.y + top - ro.y) / rd.y;
            if (t > tExit) return false;
            n = vec3(0.0, 1.0, 0.0);
            lp = ro + rd * t - cf;
        }
        if (dot(n, n) < 0.5) n = vec3(0.0, 1.0, 0.0);
        h.t = t; h.n = n; h.layer = s == S_ICE ? T_ICE : T_WATER; h.uv = faceUV(fract(lp + 1e-4), n); h.kind = 2;
        return true;
    }
    if (s == S_CROSS || s == S_CROP) {
        if (mode == MODE_SHADOW && uQuality < 3) return false;
        int L = faceTex(id, meta, vec3(0.0, 1.0, 0.0));
        vec3 off = vec3(0.0);
        if (id != B_CANE && s == S_CROSS) { vec2 o = (hash22(vec2(c.xz) + 0.37) - 0.5) * 0.36; off = vec3(o.x, 0.0, o.y); }
        vec3 o = ro - cf - off;
        float best = 1e9; vec2 buv = vec2(0.0);
        for (int k = 0; k < 4; k++) {
            float t = -1.0; vec3 P; vec2 uv;
            if (s == S_CROSS) {
                if (k >= 2) break;
                if (k == 0) { float dn = rd.x - rd.z; if (abs(dn) < 1e-5) continue; t = -(o.x - o.z) / dn; }
                else        { float dn = rd.x + rd.z; if (abs(dn) < 1e-5) continue; t = (1.0 - o.x - o.z) / dn; }
                P = o + rd * t; uv = vec2(k == 0 ? P.x : 1.0 - P.x, 1.0 - P.y);
            } else {
                float pl = (k & 1) == 0 ? 0.25 : 0.75;
                if (k < 2) { if (abs(rd.x) < 1e-5) continue; t = (pl - o.x) / rd.x; P = o + rd * t; uv = vec2(P.z, 1.0 - P.y); }
                else { if (abs(rd.z) < 1e-5) continue; t = (pl - o.z) / rd.z; P = o + rd * t; uv = vec2(P.x, 1.0 - P.y); }
            }
            if (t < tEnter - 1e-4 || t > tExit + 1e-4 || t >= best) continue;
            if (P.y < 0.0 || P.y > 1.0 || P.x < -0.001 || P.x > 1.001 || P.z < -0.001 || P.z > 1.001) continue;
            if (texel0(L, uv).a < 0.5) continue;
            best = t; buv = uv;
        }
        if (best > 1e8) return false;
        h.t = best; h.n = vec3(0.0, 1.0, 0.0); h.uv = buv; h.layer = L; h.kind = 1; h.plant = true;
        return true;
    }
    if (s == S_BOXES) {
        vec3 o = (ro - cf) * 16.0;
        vec3 d = rd * 16.0;
        vec3 inv16 = inv / 16.0;
        float best = 1e9;
        for (int i = 0; i < 9; i++) {
            vec3 mn, mx; vec2 offS, offT; int flags;
            if (!getBox(id, meta, c, i, mn, mx, offS, offT, flags)) break;
            if (mx.x <= mn.x) continue;
            float tn, tf; vec3 nb;
            if (!rayBox(o, d, inv16, mn, mx, tn, tf, nb)) continue;
            if (tn < tEnter - 1e-4 || tn >= best) continue;
            if ((flags & 2) != 0 && nb.y < 0.5) continue;
            if ((flags & 8) != 0 && (mx.z - mn.z < 1.0 ? abs(nb.z) < 0.5 : abs(nb.x) < 0.5)) continue;
            vec3 P = (o + d * tn) / 16.0;
            int L = faceTex(id, meta, nb);
            vec2 uv = faceUV(P, nb);
            if ((flags & 1) != 0) {
                vec2 a = faceUV(mn / 16.0, nb), b = faceUV(mx / 16.0, nb);
                vec2 umin = min(a, b);
                vec2 off = abs(nb.y) > 0.5 ? offT : offS;
                uv = ((uv - umin) * 16.0 + off) / 16.0;
            }
            if ((flags & 4) != 0) {
                bool edge = (mx.z - mn.z < 3.0) ? abs(nb.z) < 0.5 : abs(nb.x) < 0.5;
                if (edge) {
                    L = T_PANE_TOP;
                    float across = (mx.z - mn.z < 3.0) ? P.z : P.x;
                    float along = abs(nb.y) > 0.5 ? ((mx.z - mn.z < 3.0) ? P.x : P.z) : P.y;
                    uv = vec2(across, along);
                }
            }
            if (texel0(L, uv).a < 0.5) continue;
            best = tn; h.n = nb; h.uv = uv; h.layer = L;
        }
        if (best > 1e8) return false;
        h.t = best; h.kind = 1;
        return true;
    }
    return false;
}

bool trace(vec3 ro, vec3 rd, float tMax, int mode, int maxSteps, out Hit h) {
    h.kind = 0; h.t = tMax; h.n = vec3(0.0); h.cell = ivec3(0); h.id = 0; h.meta = 0; h.uv = vec2(0.0); h.layer = 0; h.plant = false;
    vec3 rdn = rd + vec3(equal(rd, vec3(0.0))) * 1e-7;
    vec3 inv = 1.0 / rdn;
    vec3 t0 = -ro * inv, t1 = (VOLF - ro) * inv;
    vec3 a = min(t0, t1), b = max(t0, t1);
    float tN = max(max(a.x, a.y), a.z), tF = min(min(b.x, b.y), b.z);
    if (tF <= max(tN, 0.0)) return false;
    float t = max(tN, 0.0);
    vec3 n = vec3(0.0);
    if (tN > 0.0) {
        if (a.x >= a.y && a.x >= a.z) n = vec3(-sign(rd.x), 0.0, 0.0);
        else if (a.y >= a.z) n = vec3(0.0, -sign(rd.y), 0.0);
        else n = vec3(0.0, 0.0, -sign(rd.z));
    }
    ivec3 c = clamp(ivec3(floor(ro + rd * (t + 1e-4))), ivec3(0), VOL - 1);
    tF = min(tF, tMax);
    int prevId = B_AIR;
    for (int i = 0; i < 512; i++) {
        if (i >= maxSteps) break;
        vec4 L = texelFetch(uLight, c, 0);
        int dist = int(L.b * 255.0 + 0.5);
        int k = 0;
        if (dist == 0) {
            ivec2 bb = ivec2(texelFetch(uBlocks, c, 0).rg * 255.0 + 0.5);
            if (bb.x != B_AIR && hitCell(c, bb.x, bb.y, ro, rd, inv, t, n, prevId, mode, h)) {
                if (h.t > tMax) return false;
                h.cell = c; h.id = bb.x; h.meta = bb.y;
                return true;
            }
            prevId = bb.x;
        } else { k = dist - 1; prevId = B_AIR; }
        vec3 lo = vec3(c - k), hi = vec3(c + 1 + k);
        vec3 te = (mix(lo, hi, step(0.0, rd)) - ro) * inv;
        float tn = min(min(te.x, te.y), te.z);
        if (tn >= tF) break;
        vec3 q = ro + rd * tn;
        ivec3 cl = ivec3(lo), ch = ivec3(hi) - 1;
        ivec3 nc = clamp(ivec3(floor(q)), cl, ch);
        if (te.x <= te.y && te.x <= te.z) { nc.x = rd.x > 0.0 ? ch.x + 1 : cl.x - 1; n = vec3(-sign(rd.x), 0.0, 0.0); }
        else if (te.y <= te.z) { nc.y = rd.y > 0.0 ? ch.y + 1 : cl.y - 1; n = vec3(0.0, -sign(rd.y), 0.0); }
        else { nc.z = rd.z > 0.0 ? ch.z + 1 : cl.z - 1; n = vec3(0.0, 0.0, -sign(rd.z)); }
        c = nc; t = tn;
        if (!inVol(c)) break;
    }
    return false;
}

mat3 rotX(float a) { float s = sin(a), c = cos(a); return mat3(1.0, 0.0, 0.0, 0.0, c, s, 0.0, -s, c); }
mat3 rotY(float a) { float s = sin(a), c = cos(a); return mat3(c, 0.0, -s, 0.0, 1.0, 0.0, s, 0.0, c); }
mat3 rotZ(float a) { float s = sin(a), c = cos(a); return mat3(c, s, 0.0, -s, c, 0.0, 0.0, 0.0, 1.0); }

void part(vec3 ro, vec3 rd, vec3 pivot, mat3 R, vec3 bmn, vec3 bmx, float infl, vec2 uv0, int layer, bool outer,
          inout float best, inout vec3 nW, inout vec4 col) {
    mat3 Rt = transpose(R);
    vec3 o = Rt * (ro - pivot), d = Rt * rd;
    vec3 mn = bmn - infl, mx = bmx + infl;
    vec3 inv = 1.0 / (d + vec3(equal(d, vec3(0.0))) * 1e-7);
    float tn, tf; vec3 nl;
    if (!rayBox(o, d, inv, mn, mx, tn, tf, nl)) return;
    if (tn >= best || tn <= 0.0) return;
    vec3 dims = bmx - bmn;
    vec3 q = (o + d * tn - mn) / (mx - mn) * dims;
    float w = dims.x, hh = dims.y, dd = dims.z;
    vec2 base, loc, size;
    if (nl.z > 0.5)       { base = vec2(dd, dd);            loc = vec2(q.x, hh - q.y);      size = vec2(w, hh); }
    else if (nl.z < -0.5) { base = vec2(2.0 * dd + w, dd);  loc = vec2(w - q.x, hh - q.y);  size = vec2(w, hh); }
    else if (nl.x < -0.5) { base = vec2(0.0, dd);           loc = vec2(q.z, hh - q.y);      size = vec2(dd, hh); }
    else if (nl.x > 0.5)  { base = vec2(dd + w, dd);        loc = vec2(dd - q.z, hh - q.y); size = vec2(dd, hh); }
    else if (nl.y > 0.5)  { base = vec2(dd, 0.0);           loc = vec2(q.x, q.z);           size = vec2(w, dd); }
    else                  { base = vec2(dd + w, 0.0);       loc = vec2(q.x, dd - q.z);      size = vec2(w, dd); }
    ivec2 st = ivec2(uv0 + base + clamp(floor(loc), vec2(0.0), size - 1.0));
    vec4 s = texelFetch(uSkins, ivec3(st, layer), 0);
    if (outer && s.a < 0.5) return;
    best = tn; nW = R * nl; col = vec4(s.rgb, 1.0);
}

bool tracePlayers(vec3 ro, vec3 rd, float tMax, out float tHit, out vec3 nW, out vec4 col, out int idx) {
    tHit = tMax; nW = vec3(0.0, 1.0, 0.0); col = vec4(0.0); idx = -1;
    const float S = 0.9375 / 16.0;
    vec3 inv = 1.0 / (rd + vec3(equal(rd, vec3(0.0))) * 1e-7);
    for (int i = 0; i < 16; i++) {
        if (i >= uPlayerCount) break;
        vec4 A = uPlayers[i * 3], B = uPlayers[i * 3 + 1], C = uPlayers[i * 3 + 2];
        float tn, tf; vec3 nn;
        if (!rayBox(ro, rd, inv, A.xyz - vec3(0.62, 0.0, 0.62), A.xyz + vec3(0.62, 2.0, 0.62), tn, tf, nn) || tn > tHit) continue;
        mat3 Ry = rotY(A.w);
        vec3 o = (transpose(Ry) * (ro - A.xyz)) / S;
        vec3 d = (transpose(Ry) * rd) / S;
        int layer = int(C.x + 0.5);
        bool slim = C.y > 0.5;
        float bob = B.w;
        float best = tHit;
        vec3 n = vec3(0.0); vec4 c = vec4(0.0);
        mat3 I = mat3(1.0);
        mat3 head = rotY(B.x) * rotX(B.y);
        vec3 hp = vec3(0.0, 24.0 + bob, 0.0);
        part(o, d, hp, head, vec3(-4.0, 0.0, -4.0), vec3(4.0, 8.0, 4.0), 0.0, vec2(0.0, 0.0), layer, false, best, n, c);
        part(o, d, hp, head, vec3(-4.0, 0.0, -4.0), vec3(4.0, 8.0, 4.0), 0.5, vec2(32.0, 0.0), layer, true, best, n, c);
        part(o, d, vec3(0.0, 24.0 + bob * 0.5, 0.0), I, vec3(-4.0, -12.0, -2.0), vec3(4.0, 0.0, 2.0), 0.0, vec2(16.0, 16.0), layer, false, best, n, c);
        part(o, d, vec3(0.0, 24.0 + bob * 0.5, 0.0), I, vec3(-4.0, -12.0, -2.0), vec3(4.0, 0.0, 2.0), 0.25, vec2(16.0, 32.0), layer, true, best, n, c);
        float aw = slim ? 3.0 : 4.0, ay = slim ? 21.5 : 22.0;
        mat3 ra = rotZ(-C.w) * rotX(B.z), la = rotZ(C.w) * rotX(-B.z);
        vec3 rp = vec3(-5.0, ay + bob * 0.6, 0.0), lpv = vec3(5.0, ay + bob * 0.6, 0.0);
        part(o, d, rp, ra, vec3(-aw + 1.0, -10.0, -2.0), vec3(1.0, 2.0, 2.0), 0.0, vec2(40.0, 16.0), layer, false, best, n, c);
        part(o, d, rp, ra, vec3(-aw + 1.0, -10.0, -2.0), vec3(1.0, 2.0, 2.0), 0.25, vec2(40.0, 32.0), layer, true, best, n, c);
        part(o, d, lpv, la, vec3(-1.0, -10.0, -2.0), vec3(aw - 1.0, 2.0, 2.0), 0.0, vec2(32.0, 48.0), layer, false, best, n, c);
        part(o, d, lpv, la, vec3(-1.0, -10.0, -2.0), vec3(aw - 1.0, 2.0, 2.0), 0.25, vec2(48.0, 48.0), layer, true, best, n, c);
        part(o, d, vec3(-1.9, 12.0, 0.0), I, vec3(-2.0, -12.0, -2.0), vec3(2.0, 0.0, 2.0), 0.0, vec2(0.0, 16.0), layer, false, best, n, c);
        part(o, d, vec3(-1.9, 12.0, 0.0), I, vec3(-2.0, -12.0, -2.0), vec3(2.0, 0.0, 2.0), 0.25, vec2(0.0, 32.0), layer, true, best, n, c);
        part(o, d, vec3(1.9, 12.0, 0.0), I, vec3(-2.0, -12.0, -2.0), vec3(2.0, 0.0, 2.0), 0.0, vec2(16.0, 48.0), layer, false, best, n, c);
        part(o, d, vec3(1.9, 12.0, 0.0), I, vec3(-2.0, -12.0, -2.0), vec3(2.0, 0.0, 2.0), 0.25, vec2(0.0, 48.0), layer, true, best, n, c);
        if (best < tHit) { tHit = best; nW = normalize(Ry * n); col = c; idx = i; }
    }
    return idx >= 0;
}

float skyCurve(float x) { return x * x * (0.35 + 0.65 * x); }
float blockCurve(float x) { return pow(x, 2.7); }

vec3 tintSrgb(int tint) {
    bool snow = uSnowWorld > 0.5;
    if (tint == TINT_GRASS) return snow ? vec3(0.50, 0.71, 0.59) : vec3(0.569, 0.741, 0.349);
    if (tint == TINT_FOLIAGE) return snow ? vec3(0.38, 0.63, 0.48) : vec3(0.467, 0.671, 0.184);
    if (tint == TINT_SPRUCE) return vec3(0.380, 0.600, 0.380);
    if (tint == TINT_WATER) return vec3(0.247, 0.463, 0.894);
    if (tint == TINT_LILY) return vec3(0.125, 0.502, 0.188);
    return vec3(1.0);
}

vec3 tintCol(int tint) { return toLin(tintSrgb(tint)); }

void smoothLight(ivec3 cell, vec3 n, vec3 lp, out float bl, out float sl, out float ao, out float open) {
    ivec3 F = cell + ivec3(n);
    ivec3 t1, t2; float fu, fv;
    if (abs(n.x) > 0.5) { t1 = ivec3(0, 1, 0); t2 = ivec3(0, 0, 1); fu = lp.y; fv = lp.z; }
    else if (abs(n.y) > 0.5) { t1 = ivec3(1, 0, 0); t2 = ivec3(0, 0, 1); fu = lp.x; fv = lp.z; }
    else { t1 = ivec3(1, 0, 0); t2 = ivec3(0, 1, 0); fu = lp.x; fv = lp.y; }
    float occ[9]; vec4 li[9];
    for (int j = 0; j < 3; j++) for (int i = 0; i < 3; i++) {
        ivec3 q = F + t1 * (i - 1) + t2 * (j - 1);
        occ[j * 3 + i] = opaqueId(blockAt(q).x) ? 1.0 : 0.0;
        li[j * 3 + i] = lightRaw(q);
    }
    vec4 center = li[4];
    open = center.a;
    vec3 acc = vec3(0.0);
    for (int k = 0; k < 4; k++) {
        int sa = (k & 1) == 0 ? -1 : 1, sb = (k & 2) == 0 ? -1 : 1;
        int i1 = 4 + sa, i2 = 4 + sb * 3, ic = 4 + sa + sb * 3;
        float s1 = occ[i1], s2 = occ[i2], cc = occ[ic];
        float lev = (s1 + s2 > 1.5) ? 0.0 : 3.0 - (s1 + s2 + cc);
        vec2 sum = center.rg; float cnt = 1.0;
        if (s1 < 0.5) { sum += li[i1].rg; cnt += 1.0; }
        if (s2 < 0.5) { sum += li[i2].rg; cnt += 1.0; }
        if (cc < 0.5 && s1 + s2 < 1.5) { sum += li[ic].rg; cnt += 1.0; }
        float wu = sa < 0 ? 1.0 - fu : fu, wv = sb < 0 ? 1.0 - fv : fv;
        acc += vec3(sum / cnt, lev / 3.0) * wu * wv;
    }
    bl = acc.x * 15.0; sl = acc.y * 15.0; ao = acc.z;
}

void flatLight(ivec3 cell, vec3 P, vec3 n, out float bl, out float sl, out float open) {
    vec4 L = lightRaw(cell);
    vec4 S = texture(uLight, (P + n * 0.3) / VOLF);
    bl = max(L.r, S.r) * 15.0;
    sl = max(L.g, S.g) * 15.0;
    open = L.a;
}

float faceShade(vec3 n) {
    if (n.y > 0.5) return 1.0;
    if (n.y < -0.5) return 0.55;
    return abs(n.z) > 0.5 ? 0.85 : 0.7;
}

float ign(vec2 p) { return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715)))); }

bool isGround(int id) {
    return id == B_PATH || id == B_GRASS || id == B_GRAVEL || id == B_COARSE || id == B_COBBLE || id == B_STONE
        || id == B_SAND || id == B_DIRT || id == B_FARMLAND || id == B_PLANKS || id == B_ANDESITE || id == B_MOSSY_COBBLE;
}

vec2 ripples(vec2 p, float t) {
    vec2 g = vec2(0.0);
    for (int l = 0; l < 2; l++) {
        vec2 q = p * (l == 0 ? 1.9 : 2.7) + float(l) * 7.31;
        vec2 cell = floor(q), f = fract(q);
        vec2 rnd = hash22(cell + float(l) * 13.0);
        float ph = fract(t * (0.9 + 0.3 * rnd.y) + rnd.x);
        vec2 dv = f - (0.25 + rnd * 0.5);
        float r = length(dv) + 1e-4;
        float x = (r - ph * 0.45) * 26.0;
        float wave = sin(x) * exp(-x * x * 0.08);
        g += dv / r * wave * (1.0 - ph) * (1.0 - ph) * 0.5;
    }
    return g;
}

float shadowRay(vec3 p, vec3 dir) {
    Hit h;
    if (trace(p, dir, 90.0, MODE_SHADOW, uQuality >= 2 ? 96 : 64, h)) return 0.0;
    if (uQuality >= 2) {
        float tp; vec3 pn; vec4 pc; int pi;
        if (tracePlayers(p, dir, 40.0, tp, pn, pc, pi)) return 0.0;
    }
    return 1.0;
}

vec3 sunJitter(vec3 L, float r) {
    float a = ign(gl_FragCoord.xy) * 6.2831853, rr = sqrt(fract(ign(gl_FragCoord.yx + 17.0) + 0.5));
    vec3 t1 = normalize(cross(L, vec3(0.0, 0.0, 1.0)));
    vec3 t2 = cross(L, t1);
    return normalize(L + (t1 * cos(a) + t2 * sin(a)) * rr * r);
}

float squareMask(vec3 rd, vec3 dir, float size, out vec2 q) {
    vec3 t1 = vec3(0.0, 0.0, 1.0);
    t1 = normalize(t1 - dir * dot(dir, t1));
    vec3 t2 = cross(dir, t1);
    float fw = dot(rd, dir);
    q = vec2(dot(rd, t1), dot(rd, t2)) / max(fw, 1e-4) / size;
    return fw <= 0.0 ? 99.0 : max(abs(q.x), abs(q.y));
}

bool cloudAt(vec2 cell) {
    float n = vnoise(cell * 0.23 + 3.0) * 0.7 + hash12(cell) * 0.3;
    return n > 0.56;
}

vec4 clouds(vec3 ro, vec3 rd, Env e) {
    const float CY = 112.0, CH = 4.0, CS = 12.0;
    if (rd.y <= 0.01 || uOvercast > 0.85) return vec4(0.0);
    float tA = (CY - ro.y) / rd.y, tB = (CY + CH - ro.y) / rd.y;
    if (tA > 1400.0) return vec4(0.0);
    vec2 off = vec2(uTime * 0.6, 0.0);
    vec2 q = (ro.xz + rd.xz * tA + off) / CS;
    vec2 cell = floor(q);
    float shade = 0.0, tHit = 0.0;
    if (cloudAt(cell)) { shade = 0.72; tHit = tA; }
    else {
        vec2 d = rd.xz / CS;
        vec2 dn = d + vec2(equal(d, vec2(0.0))) * 1e-7;
        vec2 stp = sign(dn), invd = 1.0 / dn;
        vec2 tm = ((cell + max(stp, 0.0)) - q) * invd;
        for (int i = 0; i < 6; i++) {
            float tt = min(tm.x, tm.y);
            if (tA + tt > tB) break;
            bool xAxis = tm.x < tm.y;
            if (xAxis) { cell.x += stp.x; tm.x += abs(invd.x); } else { cell.y += stp.y; tm.y += abs(invd.y); }
            if (cloudAt(cell)) { shade = xAxis ? 0.82 : 0.9; tHit = tA + tt; break; }
        }
    }
    if (shade == 0.0) return vec4(0.0);
    vec3 lit = mix(e.horizon * 1.3 + vec3(0.02), vec3(1.0, 0.98, 0.96) * 1.05, e.day);
    float twi = exp(-pow((e.sunDir.y - 0.04) / 0.14, 2.0));
    lit = mix(lit, vec3(1.0, 0.62, 0.42), twi * 0.45);
    float a = 0.82 * exp(-tHit * 0.0011) * (1.0 - uOvercast);
    return vec4(lit * shade, a);
}

vec3 sky(vec3 ro, vec3 rd, Env e) {
    vec3 c = skyColor(e, rd);
    vec2 q;
    float ms = squareMask(rd, e.sunDir, 0.085, q);
    if (ms < 1.0) {
        float core = 1.0 - smoothstep(0.5, 0.56, ms);
        vec3 sc = mix(vec3(1.0, 0.85, 0.45), vec3(1.0, 0.98, 0.9), core);
        c = mix(c, sc * (core * 14.0 + 3.0) * (1.0 - 0.95 * uOvercast), smoothstep(-0.02, 0.02, e.sunDir.y + 0.1) * (1.0 - 0.9 * uOvercast));
    }
    float mm = squareMask(rd, e.moonDir, 0.06, q);
    if (mm < 1.0 && e.moonDir.y > -0.1) {
        ivec2 px = ivec2(floor((q * 0.5 + 0.5) * 8.0));
        float crater = hash12(vec2(px) + 3.0);
        vec3 mc = vec3(0.86, 0.88, 0.92) * (crater < 0.25 ? 0.72 : 1.0);
        c = mix(c, mc * 1.6, (1.0 - uOvercast) * smoothstep(-0.1, 0.05, e.moonDir.y));
    }
    if (e.stars > 0.01 && rd.y > 0.0) {
        vec3 a = abs(rd);
        vec2 uv = a.x > a.y && a.x > a.z ? rd.yz / a.x : a.y > a.z ? rd.xz / a.y : rd.xy / a.z;
        vec2 g = uv * 70.0;
        vec2 cell = floor(g);
        float hsh = hash12(cell + (a.x > a.y && a.x > a.z ? 11.0 : a.y > a.z ? 23.0 : 37.0));
        if (hsh < 0.045) {
            vec2 sp = 0.3 + hash22(cell) * 0.4;
            vec2 f = abs(fract(g) - sp);
            if (max(f.x, f.y) < 0.09) c += vec3(0.9, 0.92, 1.0) * (0.4 + hsh * 14.0) * e.stars * smoothstep(0.0, 0.15, rd.y);
        }
    }
    float az = atan(rd.z, rd.x);
    float far = 0.035 + 0.06 * vnoise(vec2(az * 3.0, 0.5)) + 0.025 * vnoise(vec2(az * 9.0, 2.5));
    if (rd.y < far) c = mix(c, e.fogCol * 0.78, 0.75 * smoothstep(far, far - 0.01, rd.y));
    vec4 cl = clouds(ro, rd, e);
    c = mix(c, cl.rgb, cl.a);
    return c;
}

vec3 shadeSimple(Hit h, vec3 ro, vec3 rd, Env e) {
    vec3 P = ro + rd * h.t;
    vec3 n = h.n;
    vec4 tx = texLod(h.layer, h.uv, 1.0);
    vec3 alb = toLin(tx.rgb) * tintCol(tintOf(h.layer));
    if (h.layer == T_GRASS_SIDE) { vec4 ov = texLod(T_GRASS_OVERLAY, h.uv, 1.0); alb = mix(alb, toLin(ov.rgb) * tintCol(TINT_GRASS), ov.a); }
    float bl, sl, open;
    ivec3 lc = (shapeOf(h.id) == S_FULL || shapeOf(h.id) == S_CUTOUT) ? h.cell + ivec3(n) : h.cell;
    flatLight(lc, P, n, bl, sl, open);
    vec3 amb = e.ambient * skyCurve(sl / 15.0) + e.lampCol * blockCurve(bl / 15.0) * 1.7;
    vec3 col = alb * amb * (h.plant ? 0.9 : faceShade(n));
    col += alb * e.sunCol * max(dot(h.plant ? vec3(0.0, 1.0, 0.0) : n, e.lightDir), 0.0) * smoothstep(9.0, 14.0, sl);
    if (h.id == B_LANTERN || h.id == B_TORCH) col += alb * vec3(1.0, 0.78, 0.5) * smoothstep(0.45, 0.8, luma(tx.rgb)) * 4.5;
    return col;
}

float fogAmount(vec3 ro, vec3 P, float t, Env e) {
    float hgt = 0.5 * (ro.y + P.y);
    float hf = exp(-max(hgt - 22.0, 0.0) * (0.025 + 0.05 * uFog));
    return 1.0 - exp(-t * e.fogDensity * hf);
}

vec3 fogColor(vec3 rd, Env e) {
    float sd = max(dot(rd, e.sunDir), 0.0);
    vec3 glow = mix(vec3(1.0, 0.5, 0.22), vec3(1.0, 0.85, 0.65), smoothstep(0.0, 0.4, e.sunDir.y));
    return e.fogCol + glow * pow(sd, 6.0) * 0.45 * smoothstep(-0.2, 0.05, e.sunDir.y) * (1.0 - 0.7 * uOvercast);
}

void main() {
    vec2 ndc = gl_FragCoord.xy / uRes * 2.0 - 1.0;
    float aspect = uRes.x / uRes.y;
    vec3 rd = normalize(uCamFwd + ndc.x * aspect * uTanHalf * uCamRight + ndc.y * uTanHalf * uCamUp);
    vec3 ro = uCamPos;
    Env e = makeEnv();
    float pixAngle = 2.0 * uTanHalf / uRes.y;
    int steps = uQuality >= 2 ? 300 : 200;

    Hit h;
    bool hit = trace(ro, rd, 600.0, MODE_PRIMARY, steps, h);
    float pt; vec3 pn; vec4 pc; int pidx;
    bool ph = tracePlayers(ro, rd, hit ? h.t : 600.0, pt, pn, pc, pidx);

    vec3 color = vec3(0.0), sunRad = vec3(0.0);
    float shadow = 1.0, depth = 1000.0;
    bool sunVisible = luma(e.sunCol) > 0.012;
    vec3 P = ro;

    if (ph) {
        P = ro + rd * pt;
        vec3 n = pn;
        vec3 alb = toLin(pc.rgb);
        vec4 L = texture(uLight, (P + n * 0.35) / VOLF);
        float bl = L.r * 15.0, sl = L.g * 15.0;
        float ent = clamp(0.4 + 0.6 * (max(dot(n, normalize(vec3(0.2, 1.0, -0.7))), 0.0) + max(dot(n, normalize(vec3(-0.2, 1.0, 0.7))), 0.0)), 0.0, 1.0);
        vec3 amb = e.ambient * skyCurve(sl / 15.0) + e.lampCol * blockCurve(bl / 15.0) * 1.7 + vec3(0.006);
        color = alb * amb * ent;
        if (sunVisible) {
            sunRad = alb * e.sunCol * max(dot(n, e.lightDir), 0.0);
            shadow = uQuality == 0 ? smoothstep(10.0, 14.0, sl) : shadowRay(P + n * 0.004, sunJitter(e.lightDir, uQuality >= 2 ? 0.035 : 0.0));
        }
        float hov = uPlayers[pidx * 3 + 2].z;
        if (hov > 0.001) {
            float rim = pow(1.0 - max(dot(n, -rd), 0.0), 2.0);
            color = color * (1.0 + 0.10 * hov) + toLin(uAccent) * (rim * 0.55 + 0.015) * hov;
        }
        depth = pt;
    } else if (hit) {
        P = ro + rd * h.t;
        vec3 n = h.n;
        vec3 lp = clamp(P - vec3(h.cell), 0.0, 1.0);
        float cosv = max(abs(dot(n, rd)), 0.25);
        float lod = clamp(log2(max(h.t * pixAngle * 16.0 / cosv, 1.0)), 0.0, 4.0);
        vec4 tx = texLod(h.layer, h.uv, lod);
        vec3 alb = toLin(tx.rgb) * tintCol(tintOf(h.layer));
        if (h.layer == T_GRASS_SIDE) {
            vec4 ov = texLod(T_GRASS_OVERLAY, h.uv, lod);
            alb = mix(alb, toLin(ov.rgb) * tintCol(TINT_GRASS), ov.a);
        }
        int s = shapeOf(h.id);
        float bl, sl, ao = 1.0, open;
        bool fullFace = s == S_FULL || s == S_CUTOUT;
        if (fullFace) smoothLight(h.cell, n, lp, bl, sl, ao, open);
        else {
            flatLight(h.cell, P, n, bl, sl, open);
            if ((h.id == B_PATH || h.id == B_FARMLAND || h.id == B_SNOW_LAYER) && n.y > 0.5) {
                float b2, s2, o2; smoothLight(h.cell - ivec3(0, 1, 0), n, lp, b2, s2, ao, o2);
                bl = max(bl, b2); sl = max(sl, s2);
            }
        }
        ao = mix(0.42, 1.0, ao * ao * (3.0 - 2.0 * ao));
        if (h.plant) ao = mix(0.75, 1.0, lp.y);

        float ring = 0.0;
        if (n.y > 0.5) {
            for (int i = 0; i < 16; i++) {
                if (i >= uPlayerCount) break;
                vec4 A = uPlayers[i * 3];
                if (abs(P.y - A.y) > 0.3) continue;
                float d = length(P.xz - A.xz);
                ao *= 1.0 - 0.42 * exp(-d * d / 0.10);
                float hv = uPlayers[i * 3 + 2].z;
                ring += hv * smoothstep(0.07, 0.0, abs(d - 0.62)) + hv * 0.12 * exp(-d * d / 0.25);
            }
        }

        bool water = h.kind == 2;
        float wet = uSnowWorld > 0.5 ? 0.0 : uRain * open * (n.y > 0.5 ? 1.0 : 0.45);
        float puddle = 0.0;
        vec3 nr = n;
        if (wet > 0.0 && n.y > 0.5 && isGround(h.id) && !h.plant) {
            float m = vnoise(P.xz * 0.21 + 3.1) * 0.65 + vnoise(P.xz * 0.6 + 9.0) * 0.35;
            puddle = smoothstep(0.50, 0.58, m) * wet;
            if (h.id == B_PATH || h.id == B_GRAVEL || h.id == B_COARSE) puddle = max(puddle, smoothstep(0.42, 0.5, m) * wet);
            vec2 rp = ripples(P.xz, uTime) * uRain;
            nr = normalize(vec3(rp.x * 0.35, 1.0, rp.y * 0.35));
        }
        if (water) {
            vec2 w = vec2(sin(P.x * 1.7 + uTime * 1.3 + P.z * 0.6), cos(P.z * 1.9 - uTime * 1.1)) * 0.025;
            if (h.layer == T_WATER) {
                w += ripples(P.xz, uTime) * uRain * 0.35;
                h.uv = fract(h.uv + vec2(0.0, uTime * 0.02));
                tx = texLod(h.layer, h.uv, lod);
            }
            nr = normalize(vec3(w.x, 1.0, w.y));
            if (n.y < 0.5) nr = n;
        }
        alb *= mix(1.0, 0.58, wet * (1.0 - puddle * 0.3));

        float skyB = skyCurve(sl / 15.0);
        vec3 amb = e.ambient * skyB + e.lampCol * blockCurve(bl / 15.0) * 1.7 + vec3(0.0045, 0.0055, 0.008);
        float fs = h.plant ? 0.9 : faceShade(n);
        color = alb * amb * fs * ao;
        if (h.id == B_LANTERN || h.id == B_TORCH) {
            float em = smoothstep(0.45, 0.8, luma(tx.rgb));
            color += alb * vec3(1.0, 0.78, 0.5) * em * (h.id == B_LANTERN ? 4.5 : 4.0) * (0.96 + 0.04 * sin(uTime * 7.0 + float(h.cell.x)));
        }
        color += toLin(uAccent) * ring * 0.9;

        if (sunVisible && !water) {
            vec3 sn = h.plant ? vec3(0.0, 1.0, 0.0) : n;
            float ndl = max(dot(sn, e.lightDir), 0.0) * (h.plant ? 0.75 : 1.0);
            if (ndl > 0.0 && sl > 0.5) {
                sunRad = alb * e.sunCol * ndl;
                shadow = uQuality == 0 ? smoothstep(10.0, 14.0, sl)
                       : shadowRay(P + n * 0.004 + (h.plant ? -rd * 0.01 : vec3(0.0)), sunJitter(e.lightDir, uQuality >= 2 ? 0.035 : 0.0));
            }
        }

        float refl = 0.0;
        if (water) refl = 1.0; else if (wet > 0.0) refl = max(puddle, wet * 0.35);
        if (refl > 0.01) {
            vec3 rr = reflect(rd, nr);
            if (rr.y < 0.02) rr.y = 0.02;
            rr = normalize(rr);
            float fres = 0.02 + 0.98 * pow(1.0 - max(dot(-rd, nr), 0.0), 5.0);
            vec3 rc;
            Hit h2;
            bool traced = uQuality >= 2 && (water || puddle > 0.05);
            if (traced && trace(P + n * 0.01, rr, 120.0, MODE_REFLECT, uQuality >= 3 ? 160 : 96, h2)) {
                rc = shadeSimple(h2, P + n * 0.01, rr, e);
                vec3 P2 = P + rr * h2.t;
                rc = mix(rc, fogColor(rr, e), fogAmount(P, P2, h2.t, e));
            } else rc = sky(P, rr, e);
            if (traced && uQuality >= 3) {
                float tp; vec3 pn2; vec4 pc2; int pi2;
                if (tracePlayers(P + n * 0.01, rr, traced ? h2.t : 120.0, tp, pn2, pc2, pi2)) {
                    vec4 L2 = texture(uLight, (P + rr * tp) / VOLF);
                    rc = toLin(pc2.rgb) * (e.ambient * skyCurve(L2.g) + e.lampCol * blockCurve(L2.r) * 1.7);
                }
            }
            if (water) {
                vec3 under = vec3(0.0);
                float depthW = 6.0;
                Hit h3;
                vec3 rf = refract(rd, nr, 1.0 / 1.33);
                if (dot(rf, rf) < 0.01) rf = rd;
                if (h.layer == T_WATER && trace(P - n * 0.01, rf, 16.0, MODE_REFRACT, 48, h3)) {
                    under = shadeSimple(h3, P, rf, e);
                    depthW = h3.t;
                }
                vec3 trans = exp(-depthW * vec3(0.55, 0.22, 0.13));
                vec3 waterLit = alb * (amb + vec3(0.002)) * 0.8;
                vec3 body = h.layer == T_ICE ? mix(waterLit * 1.3, under, 0.35) : mix(waterLit, under * trans + waterLit * 0.35, 0.55);
                color = mix(body, rc, fres * (h.layer == T_ICE ? 0.5 : 0.85));
                if (sunVisible) {
                    float sp = pow(max(dot(reflect(rd, nr), e.lightDir), 0.0), 180.0);
                    color += e.sunCol * sp * 2.0 * smoothstep(9.0, 14.0, sl);
                }
            } else {
                float k = fres * refl;
                color = mix(color, rc, clamp(k * (puddle > 0.05 ? 1.0 : 0.6), 0.0, 1.0));
                sunRad *= 1.0 - k * 0.6;
            }
        }
        depth = h.t;
    } else {
        color = sky(ro, rd, e);
        depth = 1000.0;
    }

    if (depth < 999.0) {
        vec3 Pf = ro + rd * depth;
        float f = fogAmount(ro, Pf, depth, e);
        color = mix(color, fogColor(rd, e), f);
        sunRad *= 1.0 - f;
    }
    if (uQuality >= 1) {
        int ns = uQuality >= 3 ? 12 : uQuality >= 2 ? 8 : 5;
        float span = min(depth, 48.0);
        float stp = span / float(ns);
        float j = ign(gl_FragCoord.xy + 3.7);
        float glow = 0.0;
        for (int i = 0; i < 12; i++) {
            if (i >= ns) break;
            vec3 sp = ro + rd * (float(i) + j) * stp;
            float b = texture(uLight, sp / VOLF).r;
            float b2 = b * b; glow += b2 * b2 * b2 * stp;
        }
        float dens = 0.006 + 0.03 * uRain + 0.05 * uFog + 0.02 * uSnow;
        color += e.lampCol * glow * dens * (1.0 - 0.85 * e.day) * 0.5;
    }

    outColor = vec4(max(color, 0.0), depth);
    outSun = vec4(max(sunRad, 0.0), shadow);
}
