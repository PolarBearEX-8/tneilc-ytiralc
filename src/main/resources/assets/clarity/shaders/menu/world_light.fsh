uniform sampler3D uBlocks;
uniform sampler3D uPrev;
uniform int uSlice;
out vec4 fragColor;

const float MAXD = 12.0;

vec4 prevAt(ivec3 c) {
    if (c.y >= VOL.y) return vec4(0.0, 1.0, MAXD / 255.0, 1.0);
    if (any(lessThan(c, ivec3(0))) || any(greaterThanEqual(c, VOL))) return vec4(0.0, 0.0, MAXD / 255.0, 0.0);
    return texelFetch(uPrev, c, 0);
}

void main() {
    ivec3 p = ivec3(int(gl_FragCoord.x), int(gl_FragCoord.y), uSlice);
    int id = int(texelFetch(uBlocks, p, 0).r * 255.0 + 0.5);
    vec4 me = texelFetch(uPrev, p, 0);
    if (opaqueId(id)) { fragColor = vec4(0.0, 0.0, 0.0, me.a); return; }

    float bl = me.r * 15.0, sl = me.g * 15.0;
    float d = id == B_AIR ? me.b * 255.0 : 0.0;
    float loss = (id == B_LEAVES || id == B_SPRUCE_LEAVES || id == B_WATER || id == B_ICE) ? 2.0 : 1.0;
    for (int dz = -1; dz <= 1; dz++) for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) {
        int m = abs(dx) + abs(dy) + abs(dz);
        if (m == 0) continue;
        vec4 n = prevAt(p + ivec3(dx, dy, dz));
        if (id == B_AIR) d = min(d, n.b * 255.0 + 1.0);
        if (m == 1) {
            bl = max(bl, n.r * 15.0 - loss);
            sl = max(sl, n.g * 15.0 - loss);
        }
    }
    d = min(d, MAXD);
    fragColor = vec4(max(bl, 0.0) / 15.0, max(sl, 0.0) / 15.0, d / 255.0, me.a);
}
