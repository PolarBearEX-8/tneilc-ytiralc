#version 330
#extension GL_ARB_separate_shader_objects : require
layout(location = 0) in vec3 vPos; layout(location = 1) in vec3 vNormal; layout(location = 2) in vec2 vUv; layout(location = 3) in vec3 vLocal; layout(location = 0) out vec4 fragColor;
layout(std140) uniform GothicScene {
    mat4 Proj; mat4 View;
    vec4 DirDir[2]; vec4 DirCol[2];
    vec4 PointPos[4]; vec4 PointCol[4];
    vec4 Misc;
    vec4 Fog;
    vec4 Paint[10];
};
layout(std140) uniform GothicPart {
    mat4 Model;
    vec4 Mat;
    vec4 Skin[10];
};
uniform sampler2D Albedo; uniform sampler2D Orm; uniform sampler2D NormalMap; uniform sampler2D Emissive; uniform sampler2D EnvMap;
const float PI = 3.141592653589793;
float h3(vec3 p) { p = fract(p * 0.3183099 + 0.1); p *= 17.0; return fract(p.x * p.y * p.z * (p.x + p.y + p.z)); }
float n3(vec3 x) { vec3 i = floor(x), f = fract(x); f = f * f * (3.0 - 2.0 * f); return mix(mix(mix(h3(i), h3(i + vec3(1, 0, 0)), f.x), mix(h3(i + vec3(0, 1, 0)), h3(i + vec3(1, 1, 0)), f.x), f.y), mix(mix(h3(i + vec3(0, 0, 1)), h3(i + vec3(1, 0, 1)), f.x), mix(h3(i + vec3(0, 1, 1)), h3(i + vec3(1, 1, 1)), f.x), f.y), f.z); }
vec3 toLin(vec3 c) { return mix(c / 12.92, pow((c + 0.055) / 1.055, vec3(2.4)), step(0.04045, c)); }
const float EXPOSURE = 1.5, S = 0.76, DS = 0.15;
vec3 toSrgb(vec3 c) { c = clamp(c, 0.0, 1.0); return mix(c * 12.92, 1.055 * pow(c, vec3(1.0 / 2.4)) - 0.055, step(0.0031308, c)); }
vec3 neutral(vec3 c) { c *= EXPOSURE; float x = min(c.r, min(c.g, c.b)); c -= x < 0.08 ? x - 6.25 * x * x : 0.04; float p = max(c.r, max(c.g, c.b)); if (p < S) return c; float d = 1.0 - S, np = 1.0 - d * d / (p + d - S); c *= np / p; return mix(c, vec3(np), 1.0 - 1.0 / (DS * (p - np) + 1.0)); }
float dith(vec2 p) { return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715)))) - 0.5; }
#ifdef GOTHIC_8BIT
const float FX = 8.0;
#else
const float FX = 1.0;
#endif
float fogAt(float d) { return Fog.w * clamp((d - Misc.z) / max(Misc.w - Misc.z, 0.001), 0.0, 1.0); }
float sat(float x) { return clamp(x, 0.0, 1.0); }
vec3 heat(vec3 c) {
    float m = max(c.r, max(c.g, c.b)); if (Skin[9].x < 0.5 || m < 1e-5) return c;
    float t = c.g / max(c.r, 1e-5); vec3 g = mix(mix(Skin[6].rgb, Skin[7].rgb, smoothstep(0.02, 0.22, t)), Skin[8].rgb, smoothstep(0.35, 0.85, t));
    return mix(c, g * m, smoothstep(0.08, 0.45, (c.r - c.b) / m));
}
vec3 zones(vec3 c, float metal, out float keep) {
    float hi = max(c.r, max(c.g, c.b)), lo = min(c.r, min(c.g, c.b)), s = (hi - lo) / max(hi, 1e-4), y = dot(c, vec3(0.2126, 0.7152, 0.0722));
    float vein = smoothstep(0.78, 0.9, s) * smoothstep(0.008, 0.02, hi), warm = smoothstep(0.2, 0.42, s), hard = smoothstep(0.28, 0.42, metal), steel = smoothstep(0.7, 0.82, metal), edge = smoothstep(0.14, 0.3, y) * hard;
    vec4 o = vec4(Skin[4].rgb * min(2.5, pow(y / 0.003, 0.7)), 1.0), p = mix(Skin[0], Skin[1], warm);
    o = mix(o, vec4(p.rgb * min(3.0, y / 0.0155), p.a), hard); o = mix(o, vec4(Skin[2].rgb * min(2.2, y / 0.105), 1.0), steel); o = mix(o, vec4(Skin[3].rgb * min(1.4, y / 0.36), 1.0), edge); o = mix(o, vec4(Skin[5].rgb * min(1.6, hi / 0.12), 1.0), vein);
    keep = o.a; return o.rgb;
}
vec3 envLayer(vec2 uv, float l) { vec4 t = textureLod(EnvMap, vec2(uv.x, (l + clamp(uv.y, 0.5 / 128.0, 1.0 - 0.5 / 128.0)) / 16.0), 0.0); return t.rgb * t.a * 8.0; }
vec3 envAt(vec3 d, float rough) { vec2 uv = vec2(atan(d.z, d.x) / (2.0 * PI) + 0.5, asin(clamp(d.y, -1.0, 1.0)) / PI + 0.5); float l = sat(rough) * 15.0, a = floor(l); return heat(mix(envLayer(uv, a), envLayer(uv, min(a + 1.0, 15.0)), l - a)); }
vec3 light(vec3 L, vec3 col, vec3 N, vec3 V, vec3 diff, vec3 f0, float rough) {
    float al = rough * rough, a2 = al * al; vec3 H = normalize(L + V); float nl = sat(dot(N, L)), nv = sat(dot(N, V)), nh = sat(dot(N, H)), vh = sat(dot(V, H));
    float fr = exp2((-5.55473 * vh - 6.98316) * vh); vec3 F = f0 * (1.0 - fr) + fr; float g = 0.5 / max(nl * sqrt(a2 + (1.0 - a2) * nv * nv) + nv * sqrt(a2 + (1.0 - a2) * nl * nl), 1e-6), dn = nh * nh * (a2 - 1.0) + 1.0;
    return nl * col * (F * (g * a2 / (PI * dn * dn)) + diff / PI);
}
void main() {
    float dn = 1.0; if (Mat.y > 0.001) { dn = n3(vLocal * 17.0) * 0.55 + n3(vLocal * 43.0) * 0.3 + n3(vLocal * 6.0) * 0.15 - (Mat.y * 1.25 - 0.12); if (dn < 0.0) discard; }
    vec3 base = toLin(texture(Albedo, vUv).rgb), orm = texture(Orm, vUv).rgb, e = toLin(texture(Emissive, vUv).rgb) * 2.1 * Mat.x; float metal = orm.b;
    if (Skin[9].x > 1.5) base = heat(base); else if (Skin[9].x > 0.5) { float keep; base = zones(base, metal, keep); metal *= keep; }
    e = heat(e);
    if (Mat.y > 0.001) { float b = smoothstep(0.13, 0.0, dn); e += heat(vec3(3.2, 0.62, 0.10)) * b * b * 2.2; base *= 1.0 - 0.9 * smoothstep(0.22, 0.05, dn); }
    vec3 Ng = normalize(vNormal), q0 = dFdx(vPos), q1 = dFdy(vPos); vec2 s0 = dFdx(vUv), s1 = dFdy(vUv);
    vec3 q1p = cross(q1, Ng), q0p = cross(Ng, q0), T = q1p * s0.x + q0p * s1.x, B = q1p * s0.y + q0p * s1.y; float det = max(dot(T, T), dot(B, B)), sc = det == 0.0 ? 0.0 : inversesqrt(det);
    vec3 N = normalize(mat3(T * sc, B * sc, Ng) * (texture(NormalMap, vUv).xyz * 2.0 - 1.0)), V = normalize(-vPos), diff = base * (1.0 - metal), f0 = mix(vec3(0.04), base, metal);
    vec3 dxy = max(abs(dFdx(Ng)), abs(dFdy(Ng))); float rough = min(max(orm.g, 0.0525) + max(max(dxy.x, dxy.y), dxy.z), 1.0); vec3 c = vec3(0.0), fire = vec3(0.0);
    for (int i = 0; i < 4; i++) { vec3 l = PointPos[i].xyz - vPos; float d = max(length(l), 1e-4), k = d / PointPos[i].w, w = sat(1.0 - k * k * k * k); fire += light(l / d, PointCol[i].rgb * w * w / max(pow(d, PointCol[i].w), 0.01), N, V, diff, f0, rough); }
    for (int i = 0; i < 2; i++) c += light(DirDir[i].xyz, DirCol[i].rgb, N, V, diff, f0, rough);
    float nv = sat(dot(N, V)); vec4 r = rough * vec4(-1.0, -0.0275, -0.572, 0.022) + vec4(1.0, 0.0425, 1.04, -0.04); float a004 = min(r.x * r.x, exp2(-9.28 * nv)) * r.x + r.y; vec2 fab = vec2(-1.04, 1.04) * a004 + r.zw;
    vec3 ss = f0 * fab.x + fab.y; float ems = 1.0 - (fab.x + fab.y); vec3 fav = f0 + (1.0 - f0) * 0.047619, ms = ss * fav / (1.0 - ems * fav) * ems, tot = ss + ms;
    vec3 rad = envAt(normalize(mix(reflect(-V, N), N, rough * rough)), rough) * 1.15, irr = envAt(N, 1.0) * 1.15; c += rad * ss + ms * irr + diff * (1.0 - max(max(tot.r, tot.g), tot.b)) * irr;
    if (Skin[9].x > 0.5) { float y = dot(c, vec3(0.2126, 0.7152, 0.0722)); if (y > 0.5) c *= (0.5 + 0.56 * (1.0 - exp((0.5 - y) / 0.56))) / y; }
    c = clamp(c * Misc.y + fire + e, vec3(0.0), vec3(30.0)); if (!(c.r + c.g + c.b >= 0.0)) c = vec3(0.0); float fog = fogAt(length(vPos));
#ifdef GOTHIC_GLOW
    fragColor = vec4(c * (1.0 - fog) / FX, 1.0);
#else
    vec3 o = toSrgb(neutral(c)); o = mix(o, vec3(0.75, 0.05, 0.02), 0.45 * Mat.z); fragColor = vec4(mix(o, Fog.rgb, fog) + dith(gl_FragCoord.xy) / 255.0, 1.0);
#endif
}
