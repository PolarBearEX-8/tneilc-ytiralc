uniform int uLayer;
uniform float uSize;
out vec4 fragColor;

vec3 hx(int r, int g, int b) { return vec3(float(r), float(g), float(b)) / 255.0; }
float ph(ivec2 p, float s) { return hash12(vec2(p) * 1.173 + s * 31.7 + 0.5); }
int wrap(int v) { return (v % 16 + 16) % 16; }

vec3 dirt(ivec2 p) {
    float v = ph(p, 1.0), c = vnoise(vec2(p) * 0.45 + 3.0);
    vec3 col = hx(134, 96, 67);
    if (v < 0.18 + 0.12 * c) col = hx(97, 67, 45);
    else if (v > 0.84) col = hx(155, 113, 80);
    else if (v > 0.62) col = hx(121, 85, 58);
    if (ph(p, 9.0) < 0.035) col = hx(89, 89, 89) * 1.1;
    return col;
}

vec3 stone(ivec2 p) {
    float b = vnoise(vec2(p) * vec2(0.28, 0.55) + 7.0), v = ph(p, 2.0);
    float g = 0.49 + (b - 0.5) * 0.10 + (v - 0.5) * 0.06;
    if (v < 0.07) g -= 0.06;
    return vec3(g);
}

vec3 planks(ivec2 p, vec3 light, vec3 mid, vec3 dark, vec3 line) {
    int board = p.y / 4, r = p.y % 4;
    int seam = board == 0 ? 7 : board == 1 ? 2 : board == 2 ? 11 : 5;
    float g = ph(ivec2(p.x / 3 + board * 7, board), 3.0);
    float v = ph(p, 4.0);
    vec3 col = g < 0.35 ? mid : light;
    if (v < 0.18) col = mix(col, dark, 0.6);
    if (r == 3) col = line;
    if (p.x == seam && r != 3) col = line * 1.05;
    if (r == 0 && v > 0.8) col = light * 1.04;
    return col;
}

vec3 cobble(ivec2 p, out float edgeOut) {
    vec2 s[7] = vec2[](vec2(3.0, 3.5), vec2(10.5, 2.5), vec2(14.0, 9.0), vec2(6.5, 9.5), vec2(1.5, 13.0), vec2(10.0, 14.0), vec2(13.5, 4.5));
    float d1 = 99.0, d2 = 99.0; int best = 0; vec2 toS = vec2(0.0);
    vec2 q = vec2(p) + 0.5;
    for (int i = 0; i < 7; i++) {
        for (int oy = -1; oy <= 1; oy++) for (int ox = -1; ox <= 1; ox++) {
            vec2 d = q - (s[i] + vec2(ox, oy) * 16.0);
            float dd = length(d * vec2(1.0, 1.15));
            if (dd < d1) { d2 = d1; d1 = dd; best = i; toS = d; }
            else if (dd < d2) d2 = dd;
        }
    }
    float edge = d2 - d1;
    edgeOut = edge;
    float tone = 0.50 + 0.10 * hash12(vec2(float(best), 4.0));
    float lit = clamp(-(toS.x + toS.y) * 0.06, -0.12, 0.12);
    float g = tone + lit + (ph(p, 5.0) - 0.5) * 0.06;
    if (edge < 1.1) g = 0.30 + ph(p, 6.0) * 0.05;
    else if (edge < 1.9) g -= 0.07;
    return vec3(g);
}

vec4 leaves(ivec2 p, float seed) {
    float v = ph(p, seed), c = vnoise(vec2(p) * 0.6 + seed);
    if (v < 0.20 + 0.10 * (1.0 - c)) return vec4(vec3(0.42), 0.0);
    float g = 0.36 + 0.34 * ph(p, seed + 1.0) * (0.6 + 0.4 * c);
    return vec4(vec3(g), 1.0);
}

vec4 tex(int L, ivec2 p) {
    int x = p.x, y = p.y;
    float v = ph(p, float(L));
    if (L == T_DIRT) return vec4(dirt(p), 1.0);
    if (L == T_GRASS_TOP) {
        float c = vnoise(vec2(p) * 0.5 + 1.0);
        return vec4(vec3(0.50 + 0.18 * v + 0.1 * c), 1.0);
    }
    if (L == T_GRASS_SIDE || L == T_GRASS_OVERLAY || L == T_GRASS_SNOW) {
        int drip = 3 + (ph(ivec2(x, 0), 7.0) > 0.45 ? 1 : 0) + (ph(ivec2(x, 1), 7.0) > 0.8 ? 1 : 0);
        bool fringe = y < drip;
        if (L == T_GRASS_SNOW) return vec4(fringe ? vec3(0.93 + 0.05 * v, 0.96 + 0.03 * v, 0.97) : dirt(p), 1.0);
        if (L == T_GRASS_OVERLAY) return fringe ? vec4(vec3(0.52 + 0.2 * v), 1.0) : vec4(vec3(0.6), 0.0);
        return vec4(fringe ? hx(105, 145, 70) : dirt(p), 1.0);
    }
    if (L == T_STONE) return vec4(stone(p), 1.0);
    if (L == T_ANDESITE) {
        float b = vnoise(vec2(p) * 0.4 + 2.0);
        return vec4(vec3(0.50 + 0.12 * (b - 0.5) + 0.07 * (v - 0.5)) * vec3(1.0, 1.0, 1.01), 1.0);
    }
    if (L == T_COBBLE || L == T_MOSSY) {
        float e; vec3 c = cobble(p, e);
        if (L == T_MOSSY && vnoise(vec2(p) * 0.35 + 5.0) > 0.52 && ph(p, 3.0) > 0.2) c = mix(hx(80, 110, 45), hx(105, 135, 60), ph(p, 8.0));
        return vec4(c, 1.0);
    }
    if (L == T_PLANKS || L == T_BOOKSHELF || L == T_CRAFT_SIDE || L == T_CRAFT_FRONT || L == T_CRAFT_TOP) {
        vec3 c = planks(p, hx(184, 148, 95), hx(162, 130, 78), hx(140, 110, 66), hx(116, 90, 52));
        if (L == T_BOOKSHELF && ((y >= 1 && y <= 6) || (y >= 9 && y <= 14))) {
            int bx = x / 2 + (y > 8 ? 9 : 0);
            float bk = hash12(vec2(float(bx), 3.0));
            vec3 book = bk < 0.2 ? hx(122, 36, 36) : bk < 0.4 ? hx(45, 72, 122) : bk < 0.6 ? hx(64, 104, 44) : bk < 0.8 ? hx(138, 106, 44) : hx(92, 44, 104);
            int top = (y > 8 ? 9 : 1) + int(hash12(vec2(float(bx), 7.0)) * 2.0);
            if (x == 0 || x == 15) return vec4(hx(116, 90, 52), 1.0);
            if (y < top) return vec4(hx(40, 30, 18), 1.0);
            return vec4(book * (x % 2 == 0 ? 1.0 : 0.82), 1.0);
        }
        if (L == T_CRAFT_TOP) {
            if (x == 0 || x == 15 || y == 0 || y == 15) return vec4(hx(110, 80, 45), 1.0);
            if (x == 5 || x == 10 || y == 5 || y == 10) return vec4(hx(90, 64, 36), 1.0);
        }
        if ((L == T_CRAFT_SIDE || L == T_CRAFT_FRONT) && y <= 2) return vec4(hx(110, 80, 45) * (0.9 + 0.2 * v), 1.0);
        if (L == T_CRAFT_FRONT && y >= 5 && y <= 12 && ((x >= 2 && x <= 4) || (x >= 10 && x <= 13 && y <= 7))) return vec4(hx(95, 95, 95) * (0.8 + 0.4 * v), 1.0);
        if (L == T_CRAFT_SIDE && y >= 5 && y <= 12 && x >= 5 && x <= 9 && (x + y) % 3 == 0) return vec4(hx(80, 60, 34), 1.0);
        return vec4(c, 1.0);
    }
    if (L == T_SPRUCE_PLANKS) return vec4(planks(p, hx(130, 97, 58), hx(115, 85, 49), hx(98, 72, 40), hx(84, 60, 32)), 1.0);
    if (L == T_LOG || L == T_SPRUCE_LOG) {
        bool sp = L == T_SPRUCE_LOG;
        float col = ph(ivec2(x, 0), sp ? 12.0 : 11.0), run = vnoise(vec2(float(x) * 3.1, float(y) * 0.35) + col * 10.0);
        vec3 base = sp ? hx(58, 42, 22) : hx(109, 85, 50);
        vec3 dark = sp ? hx(41, 29, 15) : hx(76, 59, 33);
        vec3 lite = sp ? hx(74, 54, 30) : hx(140, 110, 66);
        vec3 c = run < 0.38 ? dark : run > 0.72 ? lite : base;
        if (v < 0.08) c = dark;
        return vec4(c, 1.0);
    }
    if (L == T_LOG_TOP || L == T_SPRUCE_LOG_TOP) {
        bool sp = L == T_SPRUCE_LOG_TOP;
        float d = max(abs(float(x) - 7.5), abs(float(y) - 7.5)) + (v - 0.5) * 0.6;
        if (d > 6.6) return vec4(sp ? hx(58, 42, 22) : hx(109, 85, 50), 1.0);
        int ring = int(floor(d * 0.9));
        vec3 a = sp ? hx(120, 88, 52) : hx(184, 148, 95), b = sp ? hx(100, 72, 40) : hx(158, 125, 76);
        return vec4((ring % 2 == 0 ? a : b) * (0.95 + 0.08 * v), 1.0);
    }
    if (L == T_LEAVES) return leaves(p, 13.0);
    if (L == T_SPRUCE_LEAVES) return leaves(p, 27.0);
    if (L == T_GLASS || L == T_PANE_TOP) {
        if (L == T_PANE_TOP) return (x == 7 || x == 8) ? vec4(hx(225, 236, 238), 1.0) : vec4(hx(225, 236, 238), 0.0);
        bool border = x == 0 || y == 0 || x == 15 || y == 15;
        if (border) return vec4(hx(219, 240, 245) * ((x + y) % 5 == 0 ? 0.86 : 1.0), 1.0);
        bool streak = (y == 13 - x && x >= 2 && x <= 5) || (y == 15 - x && x >= 4 && x <= 6) || (y == 20 - x && x >= 9 && x <= 11);
        if (streak) return vec4(vec3(1.0), 1.0);
        return vec4(hx(219, 240, 245), 0.0);
    }
    if (L == T_WATER) {
        float w = sin(float(x) * 0.9 + float(y) * 0.45) * 0.5 + 0.5;
        return vec4(vec3(0.62 + 0.14 * w + 0.08 * (v - 0.5)), 0.72);
    }
    if (L == T_ICE) {
        bool crack = (x == y + 3 && x < 12) || (y == 9 && x > 8) || (x == 4 && y > 10);
        return vec4(crack ? hx(220, 235, 255) : mix(hx(122, 163, 245), hx(146, 184, 255), v), 0.7);
    }
    if (L == T_PATH_TOP || L == T_PATH_SIDE) {
        vec3 c = mix(hx(148, 118, 72), hx(160, 132, 84), v);
        if (v < 0.2) c = hx(128, 100, 58);
        if (L == T_PATH_SIDE && y >= 3) return vec4(dirt(p), 1.0);
        return vec4(c, 1.0);
    }
    if (L == T_FARMLAND) {
        vec3 c = mix(hx(82, 52, 26), hx(96, 62, 32), v);
        if (y % 4 == 3) c *= 0.72;
        if (x == 0 || y == 0 || x == 15 || y == 15) c = hx(70, 44, 22);
        return vec4(c, 1.0);
    }
    if (L == T_WHEAT) {
        int col = x % 3;
        bool stalk = col == 1 && y >= 3;
        float hgt = 2.0 + 3.0 * ph(ivec2(x, 0), 4.0);
        bool head = (col == 0 || col == 1) && float(y) < hgt + 4.0 && float(y) >= hgt && ph(p, 2.0) > 0.25;
        if (head) return vec4(mix(hx(196, 160, 60), hx(220, 190, 90), v), 1.0);
        if (stalk && ph(p, 3.0) > 0.12) return vec4(mix(hx(150, 128, 50), hx(170, 148, 64), v), 1.0);
        return vec4(hx(170, 140, 60), 0.0);
    }
    if (L == T_SHORTGRASS) {
        float hgt = 5.0 + 10.0 * ph(ivec2(x, 0), 6.0);
        bool on = float(15 - y) < hgt && ph(p, 3.0) > 0.18 && (x % 2 == 0 || ph(ivec2(x, 3), 1.0) > 0.4);
        return on ? vec4(vec3(0.55 + 0.25 * v), 1.0) : vec4(vec3(0.6), 0.0);
    }
    if (L == T_POPPY || L == T_DANDELION || L == T_CORNFLOWER) {
        vec3 stem = hx(62, 120, 34);
        if ((x == 7 || x == 8) && y >= 7) return vec4(stem * (x == 7 ? 1.0 : 0.82), 1.0);
        if (y == 11 && (x == 5 || x == 6 || x == 9)) return vec4(stem * 1.1, 1.0);
        vec2 d = vec2(float(x) - 7.5, float(y) - 4.5);
        if (length(d) < 2.9) {
            vec3 c = L == T_POPPY ? hx(214, 32, 32) : L == T_DANDELION ? hx(250, 220, 60) : hx(96, 140, 236);
            if (length(d) < 1.0) c = L == T_POPPY ? hx(40, 22, 12) : c * 1.15;
            return vec4(c * (0.85 + 0.25 * v), 1.0);
        }
        return vec4(hx(80, 110, 40), 0.0);
    }
    if (L == T_LANTERN) {
        vec3 iron = hx(60, 60, 72), ironD = hx(42, 42, 52);
        if (x <= 5 && y >= 2 && y <= 8) {
            if (x == 0 || x == 5 || y == 2 || y == 8) return vec4(y == 2 ? iron : ironD, 1.0);
            float hot = 1.0 - length(vec2(float(x) - 2.5, float(y) - 5.0)) / 3.0;
            return vec4(mix(hx(240, 150, 50), hx(255, 236, 160), clamp(hot, 0.0, 1.0)), 1.0);
        }
        if (x <= 5 && y >= 9 && y <= 14) return vec4(iron * (0.85 + 0.3 * v), 1.0);
        if (x >= 1 && x <= 4 && y <= 1) return vec4(ironD, 1.0);
        return vec4(iron, 0.0);
    }
    if (L == T_TORCH) {
        if (x >= 7 && x <= 8) {
            if (y == 6) return vec4(hx(255, 246, 190), 1.0);
            if (y == 7) return vec4(hx(255, 200, 70), 1.0);
            if (y >= 8) return vec4(mix(hx(100, 74, 40), hx(134, 102, 58), x == 7 ? 1.0 : 0.3), 1.0);
        }
        return vec4(hx(120, 90, 50), 0.0);
    }
    if (L == T_STONEBRICK) {
        bool mortar = (y % 8 == 7) || (x == ((y / 8) % 2 == 0 ? 15 : 7));
        vec3 c = stone(p) * (mortar ? 0.72 : 1.05);
        return vec4(c, 1.0);
    }
    if (L == T_HAY_SIDE || L == T_HAY_TOP) {
        float s = ph(ivec2(L == T_HAY_TOP ? x + y : x, 0), 9.0);
        vec3 c = mix(hx(176, 140, 36), hx(214, 178, 58), s * 0.7 + v * 0.3);
        if (L == T_HAY_SIDE && (y == 2 || y == 3 || y == 12 || y == 13)) c = mix(hx(120, 70, 30), hx(150, 92, 38), v);
        return vec4(c, 1.0);
    }
    if (L == T_DOOR_BOTTOM || L == T_DOOR_TOP) {
        vec3 c = mix(hx(150, 116, 66), hx(168, 132, 78), ph(ivec2(x / 4, 0), 2.0)) * (0.92 + 0.12 * v);
        if (x == 0 || x == 15 || (L == T_DOOR_BOTTOM ? y == 15 : y == 0)) c = hx(110, 82, 44);
        if (x % 4 == 3) c *= 0.85;
        if (L == T_DOOR_TOP && y >= 3 && y <= 8 && ((x >= 3 && x <= 6) || (x >= 9 && x <= 12))) return vec4(c, 0.0);
        if (L == T_DOOR_BOTTOM && y == 1 && x >= 11 && x <= 12) c = hx(70, 70, 70);
        return vec4(c, 1.0);
    }
    if (L == T_SNOW) return vec4(mix(hx(232, 244, 246), hx(250, 254, 255), v) * (ph(p, 3.0) < 0.1 ? 0.95 : 1.0), 1.0);
    if (L == T_GRAVEL) {
        float b = vnoise(vec2(p) * 0.7 + 3.0);
        vec3 c = b < 0.35 ? hx(98, 92, 90) : b < 0.6 ? hx(128, 124, 122) : hx(150, 145, 142);
        if (v < 0.15) c = hx(80, 74, 72);
        if (v > 0.92) c = hx(170, 160, 150);
        return vec4(c, 1.0);
    }
    if (L == T_PUMPKIN_SIDE || L == T_PUMPKIN_TOP) {
        vec3 c = mix(hx(206, 120, 22), hx(228, 145, 34), v);
        if (L == T_PUMPKIN_SIDE && (x % 4 == 0)) c = hx(180, 96, 16);
        if (L == T_PUMPKIN_SIDE && (y == 0 || y == 15)) c *= 0.85;
        if (L == T_PUMPKIN_TOP && x >= 7 && x <= 8 && y >= 7 && y <= 8) c = hx(96, 74, 30);
        return vec4(c, 1.0);
    }
    if (L == T_LILY) {
        vec2 d = vec2(float(x) - 7.5, float(y) - 7.5);
        bool notch = d.x > 0.0 && abs(d.y) < 1.2 + d.x * 0.3;
        if (length(d) > 7.3 || notch) return vec4(vec3(0.6), 0.0);
        return vec4(vec3(0.55 + 0.25 * v + (length(d) < 2.0 ? 0.1 : 0.0)), 1.0);
    }
    if (L == T_CANE) {
        int sx = x < 5 ? 2 : x < 10 ? 7 : 12;
        if (x == sx || x == sx + 1) {
            int seg = (y + sx) % 6;
            float g = seg == 0 ? 0.85 : (x == sx ? 0.68 : 0.58);
            return vec4(vec3(g + 0.06 * v), 1.0);
        }
        return vec4(vec3(0.65), 0.0);
    }
    if (L == T_CHAIN) {
        int cx = x < 3 ? 0 : 3;
        int lx = x - cx;
        if (x < 6) {
            int ly = (y + (cx == 3 ? 2 : 0)) % 4;
            bool link = (ly == 0 || ly == 3) ? lx == 1 : (lx == 0 || lx == 2);
            if (link) return vec4(mix(hx(52, 56, 66), hx(92, 100, 116), lx == 1 ? 1.0 : 0.3), 1.0);
        }
        return vec4(hx(60, 64, 74), 0.0);
    }
    if (L == T_SAND) return vec4(mix(hx(214, 204, 156), hx(226, 218, 172), v) * (ph(p, 4.0) < 0.12 ? 0.92 : 1.0), 1.0);
    if (L == T_COARSE) {
        vec3 c = dirt(p);
        if (ph(p, 14.0) < 0.22) c = hx(110, 104, 98) * (0.9 + 0.2 * v);
        return vec4(c, 1.0);
    }
    return vec4(1.0, 0.0, 1.0, 1.0);
}

void main() {
    ivec2 p = ivec2(floor(gl_FragCoord.xy * 16.0 / max(uSize, 16.0)));
    fragColor = tex(uLayer, p);
}
