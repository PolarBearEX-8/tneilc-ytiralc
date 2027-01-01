#ifdef GL_ES
precision highp float;
precision highp int;
precision highp sampler2D;
precision highp sampler3D;
precision highp sampler2DArray;
#endif

const ivec3 VOL  = ivec3(192, 64, 192);
const vec3  VOLF = vec3(192.0, 64.0, 192.0);
const int   GROUND  = 23;
const int   WATER_Y = 22;
const vec3  CENTER  = vec3(96.0, 24.0, 96.0);

#define B_AIR 0
#define B_GRASS 1
#define B_DIRT 2
#define B_STONE 3
#define B_COBBLE 4
#define B_PLANKS 5
#define B_LOG 6
#define B_LEAVES 7
#define B_GLASS 8
#define B_WATER 9
#define B_PATH 10
#define B_FARMLAND 11
#define B_WHEAT 12
#define B_SHORTGRASS 13
#define B_POPPY 14
#define B_DANDELION 15
#define B_LANTERN 16
#define B_TORCH 17
#define B_FENCE 18
#define B_STONEBRICK 19
#define B_SPRUCE_PLANKS 20
#define B_OAK_STAIRS 21
#define B_SPRUCE_STAIRS 22
#define B_COBBLE_STAIRS 23
#define B_OAK_SLAB 24
#define B_COBBLE_SLAB 25
#define B_HAY 26
#define B_DOOR 27
#define B_SNOW_LAYER 28
#define B_SNOWY_GRASS 29
#define B_ICE 30
#define B_GRAVEL 31
#define B_SPRUCE_LOG 32
#define B_SPRUCE_LEAVES 33
#define B_MOSSY_COBBLE 34
#define B_PANE 35
#define B_PUMPKIN 36
#define B_LILY 37
#define B_CANE 38
#define B_CHAIN 39
#define B_BOOKSHELF 40
#define B_CRAFTING 41
#define B_SAND 42
#define B_COARSE 43
#define B_ANDESITE 44
#define B_CORNFLOWER 45
#define B_SNOW_BLOCK 46
#define B_SPRUCE_SLAB 47

#define T_GRASS_TOP 0
#define T_GRASS_SIDE 1
#define T_GRASS_OVERLAY 2
#define T_DIRT 3
#define T_STONE 4
#define T_COBBLE 5
#define T_PLANKS 6
#define T_LOG 7
#define T_LOG_TOP 8
#define T_LEAVES 9
#define T_GLASS 10
#define T_WATER 11
#define T_PATH_TOP 12
#define T_PATH_SIDE 13
#define T_FARMLAND 14
#define T_WHEAT 15
#define T_SHORTGRASS 16
#define T_POPPY 17
#define T_DANDELION 18
#define T_LANTERN 19
#define T_TORCH 20
#define T_STONEBRICK 21
#define T_SPRUCE_PLANKS 22
#define T_HAY_SIDE 23
#define T_HAY_TOP 24
#define T_DOOR_BOTTOM 25
#define T_DOOR_TOP 26
#define T_SNOW 27
#define T_GRASS_SNOW 28
#define T_ICE 29
#define T_GRAVEL 30
#define T_SPRUCE_LOG 31
#define T_SPRUCE_LOG_TOP 32
#define T_SPRUCE_LEAVES 33
#define T_MOSSY 34
#define T_PANE_TOP 35
#define T_PUMPKIN_SIDE 36
#define T_PUMPKIN_TOP 37
#define T_LILY 38
#define T_CANE 39
#define T_CHAIN 40
#define T_BOOKSHELF 41
#define T_CRAFT_FRONT 42
#define T_CRAFT_SIDE 43
#define T_CRAFT_TOP 44
#define T_SAND 45
#define T_COARSE 46
#define T_ANDESITE 47
#define T_CORNFLOWER 48
#define T_COUNT 49

#define S_AIR 0
#define S_FULL 1
#define S_CUTOUT 2
#define S_WATER 3
#define S_CROSS 4
#define S_CROP 5
#define S_BOXES 6
#define S_ICE 7

#define TINT_NONE 0
#define TINT_GRASS 1
#define TINT_FOLIAGE 2
#define TINT_SPRUCE 3
#define TINT_WATER 4
#define TINT_LILY 5

int shapeOf(int id) {
    if (id == B_AIR) return S_AIR;
    if (id == B_LEAVES || id == B_SPRUCE_LEAVES || id == B_GLASS) return S_CUTOUT;
    if (id == B_WATER) return S_WATER;
    if (id == B_ICE) return S_ICE;
    if (id == B_SHORTGRASS || id == B_POPPY || id == B_DANDELION || id == B_CORNFLOWER || id == B_CANE) return S_CROSS;
    if (id == B_WHEAT) return S_CROP;
    if (id == B_LANTERN || id == B_TORCH || id == B_FENCE || id == B_OAK_STAIRS || id == B_SPRUCE_STAIRS
        || id == B_COBBLE_STAIRS || id == B_OAK_SLAB || id == B_COBBLE_SLAB || id == B_SPRUCE_SLAB || id == B_DOOR
        || id == B_SNOW_LAYER || id == B_PANE || id == B_LILY || id == B_CHAIN || id == B_PATH || id == B_FARMLAND) return S_BOXES;
    return S_FULL;
}

bool opaqueId(int id) {
    int s = shapeOf(id);
    if (s == S_FULL) return true;
    if (id == B_OAK_STAIRS || id == B_SPRUCE_STAIRS || id == B_COBBLE_STAIRS || id == B_PATH || id == B_FARMLAND) return true;
    if (id == B_OAK_SLAB || id == B_COBBLE_SLAB || id == B_SPRUCE_SLAB) return true;
    return false;
}

int emission(int id) {
    if (id == B_LANTERN) return 15;
    if (id == B_TORCH) return 14;
    return 0;
}

float hash12(vec2 p) { vec3 p3 = fract(vec3(p.xyx) * 0.1031); p3 += dot(p3, p3.yzx + 33.33); return fract((p3.x + p3.y) * p3.z); }
float hash13(vec3 p3) { p3 = fract(p3 * 0.1031); p3 += dot(p3, p3.zyx + 31.32); return fract((p3.x + p3.y) * p3.z); }
vec2 hash22(vec2 p) { vec3 p3 = fract(vec3(p.xyx) * vec3(0.1031, 0.1030, 0.0973)); p3 += dot(p3, p3.yzx + 33.33); return fract((p3.xx + p3.yz) * p3.zy); }
float vnoise(vec2 p) {
    vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash12(i), hash12(i + vec2(1, 0)), f.x), mix(hash12(i + vec2(0, 1)), hash12(i + vec2(1, 1)), f.x), f.y);
}
float fbm(vec2 p) { float s = 0.0, a = 0.5; for (int i = 0; i < 4; i++) { s += a * vnoise(p); p = p * 2.03 + 17.1; a *= 0.5; } return s / 0.9375; }

int faceTex(int id, int meta, vec3 n) {
    bool top = n.y > 0.5, bot = n.y < -0.5;
    if (id == B_GRASS) return top ? T_GRASS_TOP : bot ? T_DIRT : T_GRASS_SIDE;
    if (id == B_SNOWY_GRASS) return top ? T_SNOW : bot ? T_DIRT : T_GRASS_SNOW;
    if (id == B_DIRT) return T_DIRT;
    if (id == B_STONE) return T_STONE;
    if (id == B_COBBLE || id == B_COBBLE_STAIRS || id == B_COBBLE_SLAB) return T_COBBLE;
    if (id == B_PLANKS || id == B_OAK_STAIRS || id == B_OAK_SLAB || id == B_FENCE) return T_PLANKS;
    if (id == B_SPRUCE_PLANKS || id == B_SPRUCE_STAIRS || id == B_SPRUCE_SLAB) return T_SPRUCE_PLANKS;
    if (id == B_LOG || id == B_SPRUCE_LOG) {
        bool endFace = meta == 0 ? abs(n.y) > 0.5 : meta == 1 ? abs(n.x) > 0.5 : abs(n.z) > 0.5;
        if (id == B_LOG) return endFace ? T_LOG_TOP : T_LOG;
        return endFace ? T_SPRUCE_LOG_TOP : T_SPRUCE_LOG;
    }
    if (id == B_LEAVES) return T_LEAVES;
    if (id == B_SPRUCE_LEAVES) return T_SPRUCE_LEAVES;
    if (id == B_GLASS || id == B_PANE) return T_GLASS;
    if (id == B_WATER) return T_WATER;
    if (id == B_PATH) return top ? T_PATH_TOP : bot ? T_DIRT : T_PATH_SIDE;
    if (id == B_FARMLAND) return top ? T_FARMLAND : T_DIRT;
    if (id == B_WHEAT) return T_WHEAT;
    if (id == B_SHORTGRASS) return T_SHORTGRASS;
    if (id == B_POPPY) return T_POPPY;
    if (id == B_DANDELION) return T_DANDELION;
    if (id == B_CORNFLOWER) return T_CORNFLOWER;
    if (id == B_LANTERN) return T_LANTERN;
    if (id == B_TORCH) return T_TORCH;
    if (id == B_STONEBRICK) return T_STONEBRICK;
    if (id == B_HAY) return abs(n.y) > 0.5 ? T_HAY_TOP : T_HAY_SIDE;
    if (id == B_DOOR) return (meta & 1) == 1 ? T_DOOR_TOP : T_DOOR_BOTTOM;
    if (id == B_SNOW_LAYER || id == B_SNOW_BLOCK) return T_SNOW;
    if (id == B_ICE) return T_ICE;
    if (id == B_GRAVEL) return T_GRAVEL;
    if (id == B_MOSSY_COBBLE) return T_MOSSY;
    if (id == B_PUMPKIN) return abs(n.y) > 0.5 ? T_PUMPKIN_TOP : T_PUMPKIN_SIDE;
    if (id == B_LILY) return T_LILY;
    if (id == B_CANE) return T_CANE;
    if (id == B_CHAIN) return T_CHAIN;
    if (id == B_BOOKSHELF) return abs(n.y) > 0.5 ? T_PLANKS : T_BOOKSHELF;
    if (id == B_CRAFTING) return top ? T_CRAFT_TOP : bot ? T_PLANKS : (abs(n.z) > 0.5 ? T_CRAFT_FRONT : T_CRAFT_SIDE);
    if (id == B_SAND) return T_SAND;
    if (id == B_COARSE) return T_COARSE;
    if (id == B_ANDESITE) return T_ANDESITE;
    return T_STONE;
}

int tintOf(int layer) {
    if (layer == T_GRASS_TOP || layer == T_GRASS_OVERLAY || layer == T_SHORTGRASS || layer == T_CANE) return TINT_GRASS;
    if (layer == T_LEAVES) return TINT_FOLIAGE;
    if (layer == T_SPRUCE_LEAVES) return TINT_SPRUCE;
    if (layer == T_WATER) return TINT_WATER;
    if (layer == T_LILY) return TINT_LILY;
    return TINT_NONE;
}

uniform vec3  uSunDir;
uniform float uRain;
uniform float uSnow;
uniform float uFog;
uniform float uOvercast;
uniform float uFlash;
uniform float uTime;
uniform float uSnowWorld;

struct Env {
    vec3 sunDir, moonDir;
    vec3 sunCol;
    vec3 lightDir;
    vec3 zenith, horizon, ambient;
    vec3 fogCol;
    float fogDensity;
    float day;
    float stars;
    vec3 lampCol;
};

Env makeEnv() {
    Env e;
    e.sunDir = normalize(uSunDir);
    e.moonDir = -e.sunDir;
    float s = e.sunDir.y;
    float day = smoothstep(-0.14, 0.22, s);
    float twi = exp(-pow((s - 0.04) / 0.22, 2.0));
    e.day = day;
    vec3 zenDay = vec3(0.20, 0.38, 0.85), horDay = vec3(0.62, 0.76, 0.95);
    vec3 zenNight = vec3(0.006, 0.010, 0.028), horNight = vec3(0.018, 0.026, 0.055);
    e.zenith  = mix(zenNight, zenDay, day);
    e.horizon = mix(horNight, horDay, day);
    e.horizon = mix(e.horizon, vec3(1.00, 0.52, 0.26), twi * 0.75);
    e.zenith  = mix(e.zenith, vec3(0.22, 0.25, 0.48), twi * 0.35);
    float oc = uOvercast;
    vec3 grey = vec3(dot(e.horizon, vec3(0.3, 0.5, 0.2)));
    e.zenith  = mix(e.zenith,  mix(grey * 0.85, e.horizon * 0.6, 0.3), oc * 0.85);
    e.horizon = mix(e.horizon, grey * vec3(0.95, 0.98, 1.05), oc * 0.75);
    e.zenith *= 1.0 - 0.45 * oc * day;
    e.horizon *= 1.0 - 0.35 * oc * day;

    float sunUp = smoothstep(-0.04, 0.10, s);
    vec3 sunTint = mix(vec3(1.0, 0.45, 0.17), vec3(1.0, 0.93, 0.82), smoothstep(0.12, 0.7, s));
    vec3 sun = sunTint * 3.2 * sunUp;
    vec3 moon = vec3(0.30, 0.38, 0.55) * 0.26 * smoothstep(-0.02, 0.20, -s);
    e.lightDir = s > -0.03 ? e.sunDir : e.moonDir;
    e.sunCol = (s > -0.03 ? sun : moon) * (1.0 - 0.88 * oc);

    e.ambient = mix(e.zenith, e.horizon, 0.45) * 1.25 + vec3(0.012, 0.014, 0.022);
    e.ambient += vec3(0.6, 0.65, 0.8) * uFlash * 1.4;
    e.fogCol = e.horizon;
    e.fogCol += vec3(0.5, 0.55, 0.7) * uFlash * 0.6;
    e.fogDensity = 0.0016 + 0.0035 * (1.0 - day) + 0.011 * uRain + 0.007 * uSnow + 0.045 * uFog;
    e.stars = (1.0 - day) * (1.0 - oc);
    e.lampCol = vec3(1.0, 0.68, 0.36);
    return e;
}

vec3 skyColor(Env e, vec3 rd) {
    float h = max(rd.y, 0.0);
    vec3 c = mix(e.horizon, e.zenith, pow(h, 0.55));
    if (rd.y < 0.0) c = mix(e.horizon, e.horizon * 0.55, min(1.0, -rd.y * 3.0));
    float sd = max(dot(rd, e.sunDir), 0.0);
    float sunUp = smoothstep(-0.25, 0.05, e.sunDir.y);
    vec3 glowCol = mix(vec3(1.0, 0.45, 0.18), vec3(1.0, 0.85, 0.6), smoothstep(0.0, 0.4, e.sunDir.y));
    c += glowCol * (pow(sd, 6.0) * 0.35 + pow(sd, 48.0) * 0.6) * sunUp * (1.0 - 0.8 * uOvercast);
    return c;
}
