out vec4 fragColor;

void main() {
    ivec2 c = ivec2(gl_FragCoord.xy);
    vec2 p = vec2(c) + 0.5;
    int h = int(floor(terrainHeight(p)));
    int surf = SURF_GRASS;
    int flags = 0;
    float r = length(p - CENTER.xz);

    int road = roadSurface(c);
    int farm = farmSurface(c);
    bool house = inHouseArea(c, 0);
    if (r < 44.0 && h >= GROUND - 1 && h <= GROUND + 1 && pondDist(p) > POND_R + 1.0) h = GROUND;
    if (house) { surf = SURF_HOUSE; h = GROUND; flags = 3; }
    else if (farm >= 0) { surf = farm; h = GROUND; flags = 3; }
    else if (road >= 0 && h <= GROUND + 2) { surf = road; h = GROUND; flags = 3; }
    else {
        float hx = terrainHeight(p + vec2(1.0, 0.0)), hz = terrainHeight(p + vec2(0.0, 1.0));
        float hx2 = terrainHeight(p - vec2(1.0, 0.0)), hz2 = terrainHeight(p - vec2(0.0, 1.0));
        float slope = max(max(abs(hx - hx2), abs(hz - hz2)) * 0.5, 0.0);
        float pd = pondDist(p);
        if (h <= WATER_Y) { surf = SURF_WATER; flags = 1; }
        else if (pd < POND_R + 1.6 && h <= GROUND) { surf = hash12(p) < 0.35 ? SURF_GRAVEL : SURF_SAND; flags = 1; }
        else if (slope > 2.2 || h > 53) surf = hash12(p * 1.7) < 0.15 ? SURF_GRAVEL : SURF_STONE;
        else if (slope > 1.6 && hash12(p * 2.3) < 0.4) surf = SURF_COARSE;
        if (inHouseArea(c, 2)) flags |= 1;
        if (r < 30.0) flags |= 1;
    }
    fragColor = vec4(float(h) / 255.0, float(surf) / 255.0, float(flags) / 255.0, 1.0);
}
