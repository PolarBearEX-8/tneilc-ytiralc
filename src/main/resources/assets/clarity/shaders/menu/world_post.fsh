uniform sampler3D uGen;
uniform int uSlice;
layout(location = 0) out vec4 outBlock;
layout(location = 1) out vec4 outLight;

ivec2 genAt(ivec3 c) {
    if (any(lessThan(c, ivec3(0))) || any(greaterThanEqual(c, VOL))) return ivec2(0);
    return ivec2(texelFetch(uGen, c, 0).rg * 255.0 + 0.5);
}

bool blocksSky(int id) { return id != B_AIR && id != B_GLASS && id != B_PANE && id != B_CHAIN; }

void main() {
    ivec3 p = ivec3(int(gl_FragCoord.x), int(gl_FragCoord.y), uSlice);
    ivec2 b = genAt(p);
    int id = b.x, meta = b.y;

    bool open = true;
    for (int y = p.y + 1; y < VOL.y; y++) {
        if (blocksSky(genAt(ivec3(p.x, y, p.z)).x)) { open = false; break; }
    }
    if (uSnowWorld > 0.5 && id == B_AIR && open && p.y > 0) {
        int below = genAt(p - ivec3(0, 1, 0)).x;
        int s = shapeOf(below);
        if ((s == S_FULL && below != B_ICE && below != B_LANTERN) || below == B_LEAVES || below == B_SPRUCE_LEAVES) {
            id = B_SNOW_LAYER; meta = 0;
        }
    }
    float sky = (open && !opaqueId(id)) ? 1.0 : 0.0;
    float dist = id == B_AIR ? 12.0 : 0.0;
    outBlock = vec4(float(id) / 255.0, float(meta) / 255.0, 0.0, 1.0);
    outLight = vec4(float(emission(id)) / 15.0, sky, dist / 255.0, open ? 1.0 : 0.0);
}
