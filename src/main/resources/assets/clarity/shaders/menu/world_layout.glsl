const int NH = 12;
const ivec4 HA[NH] = ivec4[](
    ivec4( 66,  83, 7, 8), ivec4( 77,  86, 5, 5), ivec4(103,  85, 5, 6), ivec4(113,  83, 7, 8),
    ivec4(125,  86, 5, 5), ivec4( 64, 101, 7, 9), ivec4( 76, 101, 5, 5), ivec4(104, 102, 5, 7),
    ivec4(116, 101, 7, 7), ivec4(101,  66, 7, 7), ivec4( 86,  70, 5, 7), ivec4( 85, 117, 5, 5));
const ivec4 HB[NH] = ivec4[](
    ivec4(4, 0, 1, 1), ivec4(3, 0, 0, 0), ivec4(3, 0, 1, 2), ivec4(4, 0, 1, 1),
    ivec4(3, 0, 0, 0), ivec4(4, 1, 1, 1), ivec4(3, 1, 0, 2), ivec4(3, 1, 1, 0),
    ivec4(4, 1, 0, 1), ivec4(4, 3, 0, 1), ivec4(3, 2, 1, 0), ivec4(3, 2, 0, 2));

const int NF = 3;
const ivec4 FA[NF] = ivec4[](ivec4(102, 116, 7, 10), ivec4(53, 85, 9, 7), ivec4(128, 101, 7, 9));

const int NL = 12;
const ivec2 LP[NL] = ivec2[](
    ivec2(58, 94), ivec2(88, 94), ivec2(111, 94), ivec2(136, 94), ivec2(74, 98), ivec2(123, 98),
    ivec2(94, 60), ivec2(94, 80), ivec2(98, 112), ivec2(98, 132), ivec2(101, 98), ivec2(91, 101));

const vec2 POND = vec2(68.0, 130.0);
const float POND_R = 8.5;

float pondDist(vec2 p) {
    vec2 d = p - POND;
    float a = atan(d.y, d.x);
    float wob = 1.0 + 0.18 * sin(a * 3.0 + 1.3) + 0.10 * sin(a * 5.0 - 0.4);
    return length(d * vec2(1.0, 1.25)) / wob;
}

float terrainHeight(vec2 p) {
    vec2 d = p - CENTER.xz;
    float r = length(d);
    float n1 = fbm(p * 0.019 + vec2(3.7, 1.9));
    float n2 = fbm(p * 0.055 + vec2(11.0, 4.0));
    float rim = smoothstep(46.0, 94.0, r + (n1 - 0.5) * 16.0);
    float hills = rim * (13.0 + 27.0 * n1 + 7.0 * n2);
    float roll = (n2 - 0.5) * 2.6 * smoothstep(40.0, 54.0, r);
    float h = 23.4 + hills + roll;
    float pd = pondDist(p);
    if (pd < POND_R + 3.0) h = min(h, mix(19.2, 23.4, smoothstep(POND_R - 4.0, POND_R + 2.5, pd)));
    return clamp(h, 4.0, 60.0);
}

bool inRect(ivec2 c, ivec4 r) { return c.x >= r.x && c.x < r.x + r.z && c.y >= r.y && c.y < r.y + r.w; }

ivec2 doorCell(int i, out ivec2 outDir) {
    ivec4 A = HA[i]; int side = HB[i].y;
    if (side == 0) { outDir = ivec2(0, 1);  return ivec2(A.x + A.z / 2, A.y + A.w - 1); }
    if (side == 1) { outDir = ivec2(0, -1); return ivec2(A.x + A.z / 2, A.y); }
    if (side == 2) { outDir = ivec2(1, 0);  return ivec2(A.x + A.z - 1, A.y + A.w / 2); }
    outDir = ivec2(-1, 0); return ivec2(A.x, A.y + A.w / 2);
}

#define SURF_GRASS 0
#define SURF_PATH 1
#define SURF_GRAVEL 2
#define SURF_SAND 3
#define SURF_STONE 4
#define SURF_FARMLAND 5
#define SURF_FARMWATER 6
#define SURF_FARMLOG_X 7
#define SURF_FARMLOG_Z 8
#define SURF_WATER 9
#define SURF_COARSE 10
#define SURF_HOUSE 11
#define SURF_COBBLE 12

int roadSurface(ivec2 c) {
    vec2 p = vec2(c) + 0.5;
    float j = hash12(vec2(c) * 1.37 + 5.0);
    float jw = (hash12(vec2(c.x / 3, c.y / 3) + 9.1) - 0.5) * 1.2;
    vec2 d = p - CENTER.xz;
    float plaza = length(d) - 7.6 - jw;
    if (plaza < 0.0) return j < 0.18 ? SURF_GRAVEL : j < 0.24 ? SURF_COARSE : SURF_PATH;
    float ew = abs(p.y - 96.5) - 1.5 - jw * 0.8;
    float ns = abs(p.x - 96.5) - 1.5 - jw * 0.8;
    bool onEW = ew < 0.0 && p.x > 46.0 + jw * 3.0 && p.x < 146.0 + jw * 3.0;
    bool onNS = ns < 0.0 && p.y > 54.0 + jw * 3.0 && p.y < 144.0 + jw * 3.0;
    if (onEW || onNS) return j < 0.08 ? SURF_GRAVEL : j < 0.13 ? SURF_COARSE : SURF_PATH;
    for (int i = 0; i < NH; i++) {
        ivec2 od; ivec2 dc = doorCell(i, od);
        for (int s = 1; s <= 4; s++) {
            if (c == dc + od * s) return SURF_PATH;
        }
    }
    vec2 a = vec2(76.0, 116.0), b = POND + vec2(4.0, -6.0);
    vec2 pa = p - a, ba = b - a;
    float hcl = clamp(dot(pa, ba) / dot(ba, ba), 0.0, 1.0);
    if (length(pa - ba * hcl) < 0.9 + jw * 0.4) return SURF_PATH;
    vec2 a2 = vec2(96.5, 116.0);
    pa = p - a2; ba = a - a2; hcl = clamp(dot(pa, ba) / dot(ba, ba), 0.0, 1.0);
    if (length(pa - ba * hcl) < 0.9 + jw * 0.4) return SURF_PATH;
    return -1;
}

int farmSurface(ivec2 c) {
    for (int i = 0; i < NF; i++) {
        ivec4 f = FA[i];
        ivec4 outer = ivec4(f.x - 1, f.y - 1, f.z + 2, f.w + 2);
        if (!inRect(c, outer)) continue;
        bool border = !inRect(c, f);
        bool longZ = f.w >= f.z;
        if (border) {
            bool onXEdge = c.y == outer.y || c.y == outer.y + outer.w - 1;
            return onXEdge ? SURF_FARMLOG_X : SURF_FARMLOG_Z;
        }
        int mid = longZ ? f.x + f.z / 2 : f.y + f.w / 2;
        if ((longZ ? c.x : c.y) == mid) return SURF_FARMWATER;
        return SURF_FARMLAND;
    }
    return -1;
}

bool inHouseArea(ivec2 c, int pad) {
    for (int i = 0; i < NH; i++) {
        ivec4 A = HA[i];
        if (c.x >= A.x - pad && c.x < A.x + A.z + pad && c.y >= A.y - pad && c.y < A.y + A.w + pad) return true;
    }
    return false;
}
