uniform sampler2D uScene;
uniform sampler2D uDepth;
uniform mat4  uInvViewProj;
uniform mat4  uViewProj;
uniform vec3  uCamPos;
uniform vec3  uLightDir;
uniform vec3  uLightCol;
uniform vec2  uTexel;
uniform float uTime;
uniform float uDay;

float hash12(vec2 p) { vec3 p3 = fract(vec3(p.xyx) * 0.1031); p3 += dot(p3, p3.yzx + 33.33); return fract((p3.x + p3.y) * p3.z); }
float hash13(vec3 p3) { p3 = fract(p3 * 0.1031); p3 += dot(p3, p3.zyx + 31.32); return fract((p3.x + p3.y) * p3.z); }
float vnoise3(vec3 x) {
    vec3 i = floor(x), f = fract(x); f = f * f * (3.0 - 2.0 * f);
    float a = hash13(i), b = hash13(i + vec3(1, 0, 0)), c = hash13(i + vec3(0, 1, 0)), d = hash13(i + vec3(1, 1, 0));
    float e = hash13(i + vec3(0, 0, 1)), g = hash13(i + vec3(1, 0, 1)), h = hash13(i + vec3(0, 1, 1)), k = hash13(i + vec3(1, 1, 1));
    return mix(mix(mix(a, b, f.x), mix(c, d, f.x), f.y), mix(mix(e, g, f.x), mix(h, k, f.x), f.y), f.z);
}
float vnoise2(vec2 x) {
    vec2 i = floor(x), f = fract(x); f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash12(i), hash12(i + vec2(1, 0)), f.x), mix(hash12(i + vec2(0, 1)), hash12(i + vec2(1, 1)), f.x), f.y);
}
float luma(vec3 c) { return dot(c, vec3(0.2126, 0.7152, 0.0722)); }
float ign(vec2 p) { return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715)))); }

vec3 posAt(vec2 p, float d) {
    vec4 w = uInvViewProj * vec4(p * 2.0 - 1.0, d * 2.0 - 1.0, 1.0);
    return w.xyz / w.w;
}

vec3 normalAt(vec2 uv, vec3 P, vec3 rd, vec2 texel) {
    vec3 pr = posAt(uv + vec2(texel.x, 0.0), (1.0 - texture(uDepth, uv + vec2(texel.x, 0.0)).r));
    vec3 pl = posAt(uv - vec2(texel.x, 0.0), (1.0 - texture(uDepth, uv - vec2(texel.x, 0.0)).r));
    vec3 pu = posAt(uv + vec2(0.0, texel.y), (1.0 - texture(uDepth, uv + vec2(0.0, texel.y)).r));
    vec3 pd = posAt(uv - vec2(0.0, texel.y), (1.0 - texture(uDepth, uv - vec2(0.0, texel.y)).r));
    vec3 dx = length(pr - P) < length(P - pl) ? pr - P : P - pl;
    vec3 dy = length(pu - P) < length(P - pd) ? pu - P : P - pd;
    vec3 n = normalize(cross(dx, dy));
    if (dot(n, -rd) < 0.0) n = -n;
    return n;
}

uniform highp usampler3D uShadowVol;
uniform vec3  uSvOrigin;
uniform vec3  uSvWrap;
uniform vec3  uSvSize;
uniform int   uSvOn;

uint voxByte(vec3 p) {
    if (uSvOn != 1) return 0u;
    vec3 c = floor(p - uSvOrigin);
    if (any(lessThan(c, vec3(0.0))) || any(greaterThanEqual(c, uSvSize))) return 0u;
    ivec3 bsz = ivec3(uSvSize);
    return texelFetch(uShadowVol, (ivec3(c) + ivec3(uSvWrap)) % bsz, 0).r;
}
float voxSolid(vec3 p) {
    uint m = voxByte(p);
    if (m == 0u || m == 0x69u) return 0.0;
    vec3 h = floor((p - uSvOrigin) * 2.0);
    ivec3 hc = ivec3(h);
    uint bit = 1u << uint((hc.x & 1) | ((hc.y & 1) << 1) | ((hc.z & 1) << 2));
    if (m == 0x96u) return 0.5;
    return (m & bit) != 0u ? 1.0 : 0.0;
}

bool blockFace(vec3 P, vec3 rd, float dist, vec3 n0, out vec3 n) {
    n = n0;
    if (uSvOn != 1) return false;
    float e = 0.03 + dist * 0.0012;
    if (voxSolid(P + rd * e) < 0.75 && voxSolid(P - n0 * e) < 0.75) return false;
    vec3 an = abs(n0);
    if (an.x > an.y && an.x > an.z) n = vec3(sign(n0.x), 0.0, 0.0);
    else if (an.y > an.z)           n = vec3(0.0, sign(n0.y), 0.0);
    else                            n = vec3(0.0, 0.0, sign(n0.z));
    if (voxSolid(P + n * 0.26) > 0.75) {
        vec3 alt = abs(n.x) > 0.5 ? (an.y > an.z ? vec3(0.0, sign(n0.y), 0.0) : vec3(0.0, 0.0, sign(n0.z)))
                 : abs(n.y) > 0.5 ? (an.x > an.z ? vec3(sign(n0.x), 0.0, 0.0) : vec3(0.0, 0.0, sign(n0.z)))
                 :                  (an.x > an.y ? vec3(sign(n0.x), 0.0, 0.0) : vec3(0.0, sign(n0.y), 0.0));
        if (voxSolid(P + alt * 0.26) < 0.75) n = alt;
    }
    return true;
}
