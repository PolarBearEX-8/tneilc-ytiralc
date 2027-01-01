uniform sampler2D uHeight;
uniform int uSlice;
out vec4 fragColor;

ivec3 column(ivec2 c) {
    c = clamp(c, ivec2(0), VOL.xz - 1);
    vec4 v = texelFetch(uHeight, c, 0);
    return ivec3(v.rgb * 255.0 + 0.5);
}

const int NT = 6;
const ivec3 TREES[NT] = ivec3[](ivec3(84, 108, 0), ivec3(111, 111, 0), ivec3(82, 79, 0), ivec3(122, 78, 1),
                                ivec3(60, 112, 0), ivec3(133, 116, 0));

int treePart(ivec3 p, ivec2 tp, int h, bool spruce, int trunkH, float seed) {
    int base = h + 1, top = base + trunkH - 1;
    int lx = p.x - tp.x, lz = p.z - tp.y, ly = p.y;
    if (lx == 0 && lz == 0 && ly >= base && ly <= top) return 1;
    int ax = abs(lx), az = abs(lz);
    if (!spruce) {
        int dy = ly - top;
        if (dy < -2 || dy > 1) return 0;
        int rad = dy >= 0 ? 1 : 2;
        if (ax > rad || az > rad) return 0;
        if (ax == rad && az == rad) {
            if (dy == 1) return 0;
            if (hash13(vec3(p) + seed) < 0.5) return 0;
        }
        return 2;
    }
    int dTop = top + 1 - ly;
    if (dTop < 0 || dTop > trunkH - 2) return 0;
    int rad = dTop == 0 ? 0 : dTop == 1 ? 1 : ((dTop & 1) == 0 ? 2 : 1) + (dTop > 5 ? 1 : 0);
    if (ax > rad || az > rad) return 0;
    if (rad > 0 && ax == rad && az == rad) return 0;
    return 2;
}

int trees(ivec3 p, out int meta) {
    meta = 0;
    int found = 0;
    bool spruceLeaf = false;
    const int CELL = 6;
    ivec2 cc = p.xz / CELL;
    for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) {
        ivec2 cell = cc + ivec2(dx, dz);
        vec2 hc = vec2(cell);
        ivec2 tp = cell * CELL + 1 + ivec2(floor(hash22(hc + 3.3) * 4.0));
        if (tp.x < 3 || tp.y < 3 || tp.x > VOL.x - 4 || tp.y > VOL.z - 4) continue;
        ivec3 col = column(tp);
        if ((col.z & 1) != 0 || (col.y != SURF_GRASS && col.y != SURF_COARSE)) continue;
        float r = length(vec2(tp) - CENTER.xz);
        float dens = smoothstep(30.0, 54.0, r) * 0.66;
        float hr = hash12(hc * 1.31 + 7.7);
        if (hr > dens) continue;
        bool spruce = col.x > 31 || hash12(hc + 21.0) < 0.25;
        int th = spruce ? 6 + int(hash12(hc + 5.1) * 4.0) : 4 + int(hash12(hc + 2.9) * 3.0);
        int part = treePart(p, tp, col.x, spruce, th, hr * 91.0);
        if (part == 1) { meta = 0; return spruce ? B_SPRUCE_LOG : B_LOG; }
        if (part == 2) { found = 2; spruceLeaf = spruce; }
    }
    for (int i = 0; i < NT; i++) {
        ivec2 tp = TREES[i].xy;
        if (abs(p.x - tp.x) > 3 || abs(p.z - tp.y) > 3) continue;
        bool spruce = TREES[i].z == 1;
        int th = spruce ? 8 : 5 + (i & 1);
        int part = treePart(p, tp, GROUND, spruce, th, float(i) * 13.0);
        if (part == 1) { meta = 0; return spruce ? B_SPRUCE_LOG : B_LOG; }
        if (part == 2) { found = 2; spruceLeaf = spruce; }
    }
    if (found == 2) return spruceLeaf ? B_SPRUCE_LEAVES : B_LEAVES;
    return -1;
}

int house(int i, ivec3 p, out int meta) {
    meta = 0;
    ivec4 A = HA[i]; ivec4 B = HB[i];
    int w = A.z, l = A.w, wallH = B.x, door = B.y, ridge = B.z, style = B.w;
    int lx = p.x - A.x, lz = p.z - A.y, ly = p.y - GROUND;
    int W = ridge == 1 ? w : l, L = ridge == 1 ? l : w;
    if (lx < -1 || lx > w || lz < -1 || lz > l || ly < 0 || ly > wallH + W / 2 + 2) return -1;
    int across = ridge == 1 ? lx : lz, along = ridge == 1 ? lz : lx;
    bool inFoot = lx >= 0 && lx < w && lz >= 0 && lz < l;
    bool edgeX = lx == 0 || lx == w - 1, edgeZ = lz == 0 || lz == l - 1;
    bool perim = inFoot && (edgeX || edgeZ), corner = edgeX && edgeZ;
    int planks = style == 2 ? B_SPRUCE_PLANKS : B_PLANKS;
    int logId = style == 2 ? B_SPRUCE_LOG : B_LOG;
    ivec2 od; ivec2 dc = doorCell(i, od);
    bool lit = hash12(vec2(float(i), 3.0)) > 0.12;

    ivec2 side = ivec2(od.y, -od.x);
    ivec2 post = dc + od + side * 2;
    if (p.x == post.x && p.z == post.y) {
        if (ly == 1) return B_FENCE;
        if (ly == 2) return B_LANTERN;
        return -1;
    }
    if (!inFoot && ly <= wallH) return -1;

    if (ly == 0) return perim ? B_COBBLE : planks;
    if (ly <= wallH) {
        if (corner) return logId;
        if (perim) {
            bool front = p.x == dc.x && p.y >= 0 && p.z == dc.y;
            if (front && ly <= 2) { meta = (ly == 2 ? 1 : 0) | (door << 1); return B_DOOR; }
            if (ly == 1) return style == 1 ? B_COBBLE : planks;
            if (ly == wallH) { meta = edgeZ ? 1 : 2; return logId; }
            int pos = edgeZ ? lx : lz;
            int len = edgeZ ? w : l;
            bool nearDoor = abs((edgeZ ? p.x - dc.x : p.z - dc.y)) <= 0 && (edgeZ ? p.z == dc.y : p.x == dc.x);
            if ((pos & 1) == 1 && pos > 0 && pos < len - 1 && !nearDoor && ly <= wallH - 1) {
                meta = edgeZ ? 0 : 1;
                return B_PANE;
            }
            return planks;
        }
        int cx = w / 2, cz = l / 2;
        if (lit && ly == wallH && lx == cx && lz == cz) { meta = 1; return B_LANTERN; }
        if (ly == 1 && lx == 1 && lz == 1 && !(dc.x == A.x + 1 && dc.y == A.y + 1)) return B_CRAFTING;
        if (style == 1 && ly <= 2) {
            bool back = door == 0 ? lz == 1 : door == 1 ? lz == l - 2 : door == 2 ? lx == 1 : lx == w - 2;
            bool mid = door <= 1 ? (lx >= 2 && lx <= w - 3) : (lz >= 2 && lz <= l - 3);
            if (back && mid) return B_BOOKSHELF;
        }
        return B_AIR;
    }
    int k = ly - wallH - 1;
    if (along < -1 || along > L) return -1;
    int roofStairs = style == 2 ? B_SPRUCE_STAIRS : (style == 1 ? B_SPRUCE_STAIRS : B_OAK_STAIRS);
    int roofSlab = style == 0 ? B_OAK_SLAB : B_SPRUCE_SLAB;
    if (k - 1 == W - k && across == k - 1) return roofSlab;
    if (k - 1 > W - k) return -1;
    if (across == k - 1) { meta = ridge == 1 ? 0 : 2; return roofStairs; }
    if (across == W - k) { meta = ridge == 1 ? 1 : 3; return roofStairs; }
    if (inFoot && (along == 0 || along == L - 1) && across >= k && across <= W - 1 - k) {
        if (W >= 7 && k == 1 && across == W / 2) { meta = ridge == 1 ? 0 : 1; return B_PANE; }
        return planks;
    }
    if (inFoot && across > k - 1 && across < W - k) {
        int cx = w / 2, cz = l / 2;
        if (lit && lx == cx && lz == cz) return B_CHAIN;
        return B_AIR;
    }
    return -1;
}

int well(ivec3 p, out int meta) {
    meta = 0;
    int lx = p.x - 94, lz = p.z - 94, ly = p.y - GROUND;
    if (lx < 0 || lx > 3 || lz < 0 || lz > 3 || ly < -4 || ly > 4) return -1;
    bool inner = lx >= 1 && lx <= 2 && lz >= 1 && lz <= 2;
    bool corner = (lx == 0 || lx == 3) && (lz == 0 || lz == 3);
    if (ly <= 0) return inner ? (ly == -4 ? B_COBBLE : B_WATER) : B_COBBLE;
    if (ly == 1) return inner ? B_AIR : B_COBBLE;
    if (ly == 2 || ly == 3) {
        if (corner) return B_FENCE;
        if (ly == 3 && lx == 2 && lz == 2) { meta = 1; return B_LANTERN; }
        return B_AIR;
    }
    return B_COBBLE_SLAB;
}

int decor(ivec3 p, out int meta) {
    meta = 0;
    int ly = p.y - GROUND;
    for (int i = 0; i < NL; i++) {
        if (p.x != LP[i].x || p.z != LP[i].y) continue;
        if (ly >= 1 && ly <= 3) return B_FENCE;
        if (ly == 4) return B_LANTERN;
    }
    if (ly == 1) {
        if ((p.x == 110 && p.z == 114) || (p.x == 111 && p.z == 114) || (p.x == 63 && p.z == 99) || (p.x == 137 && p.z == 103)) return B_HAY;
        if ((p.x == 100 && p.z == 121) || (p.x == 52 && p.z == 95) || (p.x == 127 && p.z == 112) || (p.x == 63 && p.z == 92)) return B_PUMPKIN;
    }
    if (ly == 2 && p.x == 110 && p.z == 114) return B_HAY;
    return -1;
}

int terrain(ivec3 p, ivec3 col, out int meta) {
    meta = 0;
    int h = col.x, surf = col.y, flags = col.z;
    bool snow = uSnowWorld > 0.5;
    float n = hash13(vec3(p) * 0.913);
    if (p.y <= h) {
        if (p.y == h) {
            if (surf == SURF_GRASS) return snow ? B_SNOWY_GRASS : B_GRASS;
            if (surf == SURF_PATH) return B_PATH;
            if (surf == SURF_GRAVEL) return B_GRAVEL;
            if (surf == SURF_SAND) return B_SAND;
            if (surf == SURF_STONE) return n < 0.12 ? B_ANDESITE : B_STONE;
            if (surf == SURF_COARSE) return B_COARSE;
            if (surf == SURF_FARMLAND) return B_FARMLAND;
            if (surf == SURF_FARMWATER) return snow ? B_ICE : B_WATER;
            if (surf == SURF_FARMLOG_X) { meta = 1; return B_LOG; }
            if (surf == SURF_FARMLOG_Z) { meta = 2; return B_LOG; }
            if (surf == SURF_WATER) return n < 0.5 ? B_SAND : (n < 0.75 ? B_GRAVEL : B_DIRT);
            if (surf == SURF_COBBLE) return B_COBBLE;
            return B_COBBLE;
        }
        int depth = h - p.y;
        if (surf == SURF_STONE) return n < 0.1 ? B_ANDESITE : B_STONE;
        if (surf == SURF_SAND || surf == SURF_WATER) return depth < 3 ? B_SAND : B_STONE;
        if (depth < 3 + int(n * 2.0)) return B_DIRT;
        return n < 0.08 ? B_ANDESITE : (n < 0.12 ? B_GRAVEL : B_STONE);
    }
    if (surf == SURF_WATER && p.y <= WATER_Y) return (snow && p.y == WATER_Y) ? B_ICE : B_WATER;
    if (p.y == h + 1) {
        vec2 q = vec2(p.xz);
        float r = hash12(q * 0.77 + 13.0);
        if (surf == SURF_FARMLAND && !snow) { meta = 7; return B_WHEAT; }
        if (surf == SURF_WATER && p.y == WATER_Y + 1 && !snow && r < 0.07) return B_LILY;
        if ((flags & 2) == 0 && surf == SURF_GRASS && !snow) {
            float clump = vnoise(q * 0.13 + 4.0);
            if (r < 0.26 * smoothstep(0.35, 0.75, clump) + 0.015 + 0.06 * smoothstep(40.0, 60.0, length(q - CENTER.xz))) return B_SHORTGRASS;
            float f = hash12(q * 1.91 + 2.0);
            if (f < 0.022) return f < 0.009 ? B_POPPY : f < 0.016 ? B_DANDELION : B_CORNFLOWER;
        }
    }
    if ((surf == SURF_SAND || surf == SURF_GRAVEL) && p.y > h && p.y <= h + 3 && h == GROUND) {
        vec2 q = vec2(p.xz);
        float r = hash12(q * 2.31 + 1.0);
        int tall = 1 + int(hash12(q + 8.0) * 3.0);
        if (r < 0.28 && p.y <= h + tall && !snow && pondDist(q + 0.5) < POND_R + 0.2) return B_CANE;
    }
    return -1;
}

void main() {
    ivec3 p = ivec3(int(gl_FragCoord.x), int(gl_FragCoord.y), uSlice);
    int meta = 0, id = B_AIR;
    if (p.y >= VOL.y - 1) { fragColor = vec4(0.0); return; }
    ivec3 col = column(p.xz);
    int r = -1;
    for (int i = 0; i < NH && r < 0; i++) r = house(i, p, meta);
    if (r < 0) r = well(p, meta);
    if (r < 0) r = decor(p, meta);
    if (r < 0) r = terrain(p, col, meta);
    if (r < 0 && p.y > col.x) r = trees(p, meta);
    id = r < 0 ? B_AIR : r;
    fragColor = vec4(float(id) / 255.0, float(meta) / 255.0, 0.0, 1.0);
}
